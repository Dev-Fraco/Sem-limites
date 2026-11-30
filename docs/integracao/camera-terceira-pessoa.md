# Câmera em terceira pessoa: controles, corpo e toque

Branch `feat/camera-third-person-controls`, a partir de `a309a5a` (`feat/rifle-ik-acabamento`).

Esta etapa cobre só a câmera, a orientação do corpo controlada pela câmera, o botão CORRER e os controles de toque.
Não mexe em mira (AimAssist/AimTuning), dano, hitboxes, pesos de skinning, modelo, IK e HoldPose.

## 1. Diagnóstico da câmera anterior

Verificado no código e reproduzido no roteiro de fumaça (`-Dsmoke.camera=true`).

| Defeito | Causa | Evidência |
|---|---|---|
| Arrastar para a direita girava a visão para a esquerda | `touchDragged` somava `+dx` ao yaw; com yaw 0 a câmera olha para +Z, e a direita é −X | roteiro: `camera_yaw` subia ao arrastar para a direita |
| Arrastar para cima fazia a câmera descer | pitch diminuía (`-dy`); pitch positivo é olhar para baixo | roteiro: pitch negativo punha a câmera abaixo do chão |
| Joystick para a direita levava o personagem para a esquerda da tela | `ThirdPersonRig.rightFlat` devolvia +X em yaw 0; o ombro direito do modelo está em x = −0,209 m | teste de projeção (ver 6.1) |
| O personagem sempre acompanhava a câmera | `player.setPlacement(..., rig.yawDeg())` a cada quadro | parado, girar a câmera girava o corpo |
| Não havia botão de correr | a corrida era o analógico no máximo (`mag >= 0.9`) | HUD: VOLTAR, RECARREGAR, FOGO, PULAR |
| Câmera abaixo do chão | pitch mínimo −40° com pivô a 1,5 m e distância de 3,2 m: y = 1,5 − 3,2·sen 40° ≈ −0,56 m | capturas pretas (vista de baixo do piso) |
| Câmera atravessava a parede | distância mínima de 0,6 m, maior que a folga até a parede quando o personagem está encostado | teste `paredeColadaNaCabecaNuncaFicaDoOutroLado` |
| Andar para trás tocava o clipe de andar para frente | `LocomotionMachine` não tinha marcha à ré | leitura do código |
| Fallback de cápsula com o mesmo sinal invertido | mesma convenção de arrasto | leitura do código |

Verificação do libGDX: `AnimationController` aceita velocidade negativa (`AnimationDesc.update`, com `speed < 0`, faz
o loop reverso). Por isso a marcha à ré usa o clipe `walk` com velocidade negativa, sem animação nova.

## 2. Arquitetura

Separação pedida: cada responsabilidade está em um lugar.

| Responsabilidade | Onde | Observação |
|---|---|---|
| Yaw e pitch da câmera | `core/camera/ThirdPersonRig` | sinais revisados; `rightFlat` = `forwardFlat × up` |
| Orientação do corpo | `core/camera/BodyFacing` (novo) | só gira com CORRER; caminho mais curto; 360°/s; aproximação exponencial |
| Arrasto pelo toque | `core/input/LookDrag` (novo) | um único ponteiro; sinais definidos e testados |
| Colisão da câmera | `core/camera/CameraCollision` | mínimo de 0,15 m (antes 0,6 m) |
| Locomoção | `core/anim/LocomotionMachine` | marcha à ré com `walk` em velocidade negativa |
| Tela, botões e ponteiros | `game/screens/CharacterTrainingScreen` | botão CORRER novo; ponteiros por `LookDrag` |

Convenção de sinais (coordenadas de tela com Y para cima):

| Gesto | Resultado | Teste |
|---|---|---|
| Arrastar para a direita | a visão gira para a direita (yaw diminui) | `LookDragTest`, `arrastarParaDireitaFazAVisaoIrParaADireita` |
| Arrastar para a esquerda | a visão gira para a esquerda | roteiro, passo 02 |
| Arrastar para cima | a câmera sobe e olha para baixo (pitch aumenta) | `LookDragTest`, roteiro passo 16 (toque real) |
| Arrastar para baixo | a câmera desce, até −10° | roteiro, passo 04 |

Para o eixo vertical, a especificação pede que a câmera suba ao arrastar para cima ("quando movo para cima, ela se
move para baixo" era o defeito). Se a intenção fosse olhar para cima, a troca é o sinal de `pitchDeltaDeg` em
`LookDrag.drag`.

## 3. Comportamento

**Parado (sem CORRER).** A câmera gira livremente, em 360°. O corpo não gira (`corpo_yaw` fica em 0,00 durante os
passos 01 a 06). O analógico anda em relação à câmera; o clipe escolhido é o do movimento relativo ao corpo (por
exemplo, `STRAFE_LEFT` quando a câmera está virada e o personagem anda para o lado dele).

**Com CORRER.** O corpo segue o yaw da câmera pelo caminho mais curto, a no máximo 360°/s, com aproximação suave. Ao
soltar o botão o corpo para onde está. Passo 07: a câmera gira 45°, o corpo persegue (66,9° contra 72,0°). Passo 08:
o corpo alinha (45,00° contra 45,00°). Passo 09: a corrida (`RUN`) acontece na direção da câmera.

**Soltar CORRER.** Passo 11: a câmera gira 117° e o corpo para em 108,07°. Passo 12: a câmera gira mais 90° e o corpo
continua em 108,07°.

**Pulo com corrida.** Passo 10: `JUMP` com CORRER ligado; pousa e volta a `IDLE_REST`/`WALK`.

## 4. Botão CORRER e controles de toque

- O botão CORRER fica no HUD, acima de PULAR e à esquerda de RECARREGAR (120×60 px, canto inferior direito). Não
  houve outro reposicionamento. É um botão de segurar.
- A corrida depende do botão, não do analógico no máximo. Com o botão solto, o analógico no máximo só anda.
- Handlers: o botão CORRER, FOGO, PULAR e RECARREGAR são testados antes da área de câmera. Cada ponteiro tem um
  papel: analógico (metade esquerda), câmera (metade direita, fora dos botões), botões. Um ponteiro não troca de papel.
- Roteiro de toques (passo 14), pelos handlers reais (`touchDown/Dragged/Up` com ponteiros 1 a 4):
  - dedo 1 no analógico, dedo 2 arrasta a câmera;
  - dedo 3 toca FOGO no meio do arrasto e solta: a câmera continua;
  - dedo 4 na esquerda com o analógico ativo: o analógico não muda de papel;
  - dedo 1 solta: o analógico zera, a câmera continua com o dedo 2;
  - dedo 2 solta: a câmera para.
- Passo 15: dedo 5 segura CORRER e dedo 6 arrasta a câmera. O corpo segue, e para quando o dedo 5 solta.
- Passo 16: arrasto vertical de 100 px pelos handlers reais: pitch de −10° para 8°.

## 5. Colisão e posicionamento

Preservado: raio do pivô até a câmera, aproximação imediata e retorno suave (`RETURN_RATE = 3`).

Corrigido: a distância mínima era 0,6 m, então a câmera atravessava a parede quando o personagem estava encostado.
Agora o piso é 0,15 m (atrás da cabeça). Com a parede a 0,35 m do pivô, a câmera fica a ~0,2 m da parede e não
cruza (teste `paredeColadaNaCabecaNuncaFicaDoOutroLado`).

Corrigido: o pitch mínimo era −40°, o que punha a câmera abaixo do chão. Agora é −10° (a câmera fica a ~0,46 m do
chão na distância máxima de 6 m; teste `cameraNuncaFicaAbaixoDoChaoNaDistanciaMaxima`).

Roteiro de parede (passo 13): jogador em z = −24, câmera atrás, anda de costas até o limite da arena. A distância da
câmera cai de 3,20 para 1,53 m e para antes da parede: `1,75 / cos(10°) − 0,25 = 1,53`, o que confere com o raio
inclinado.

## 6. Testes

### 6.1 Automatizados (core, 100 de 100)

- `ThirdPersonRigTest`: direita da câmera à direita da tela em 5 yaws (com a matriz de visão de `setToLookAt`,
  porque a projeção do libGDX é nativa e não roda em teste unitário); `rightFlat × up`; arrasto para a direita; arrasto
  para cima; câmera acima do chão.
- `BodyFacingTest` (8): menor caminho; sem CORRER não gira; com CORRER segue sem passar do alvo; limite de 360°/s; cruza
  0°/360° pelo menor caminho; mesmo lado sem inverter; soltar congela.
- `LookDragTest` (6): sinais; segundo dedo não assume a câmera; soltar outro dedo não interrompe; soltar o dedo da
  câmera libera; deltas aplicados uma vez.
- `CameraCollisionTest` (+1): parede colada não cruza.
- `LocomotionMachineTest` (+1): marcha à ré usa `walk` com velocidade −1.

### 6.2 Roteiro de câmera no desktop (Xvfb)

Números do último run (`camera-smoke`, 60 passos, 0 exceções). Erro das mãos: 0,0000 m em todos os passos.

| Passo | O que foi feito | Resultado |
|---|---|---|
| 01 | parado, arrasto 90° para a direita | câmera 0 → 270 (−90°); corpo 0 |
| 02 | parado, arrasto 180° para a esquerda | câmera 270 → 90 (+180°); corpo 0 |
| 03 | parado, arrasto para cima | pitch 0 → 36° (câmera sobe) |
| 04 | parado, arrasto para baixo | pitch no limite −10° |
| 05 | analógico para a direita da câmera (yaw 90°) | `WALK`, x/z mudam para o lado direito da câmera |
| 06 | sem CORRER, analógico para a frente | `STRAFE_LEFT` (o corpo está de lado); corpo 0 |
| 07 | CORRER + arrasto 45° | corpo 0 → 66,9° (câmera 72,0°) |
| 08 | CORRER, câmera parada | corpo alinha em 45,00° |
| 09 | CORRER + analógico para a frente | `RUN` |
| 10 | pulo durante a corrida | `JUMP`, pousa |
| 11 | arrasto com CORRER; solta CORRER | corpo para em 108,07° |
| 12 | sem CORRER, arrasto 90° | corpo 108,07° (não segue) |
| 13 | parede ao fundo | câmera 3,20 → 1,53 m, sem cruzar |
| 14 | toques simultâneos | câmera continua (338 → 274°) enquanto FOGO é tocado; analógico responde só ao dedo 1 |
| 15 | CORRER pelo dedo 5, câmera pelo dedo 6 | corpo acompanha (108° → 215°); soltar CORRER para o corpo |
| 16 | toque vertical real, 100 px | pitch −10° → 8° |

Smoke original (roteiro de treino, com CORRER pressionado no passo de corrida): 4 acertos, como no baseline
`a309a5a`.

### 6.3 Capturas (`camera-smoke/`, no artefato `camera-evidencia`)

`cam-00-inicio`, `cam-01-parado-direita`, `cam-03-parado-cima`, `cam-07-correr-girando`, `cam-09-correndo`,
`cam-13-parede`, `cam-14-multitoque`, `cam-16-toque-cima`. Revisadas: 01, 07, 09, 13 e 14. Nas 01, 13 e 14 o fuzil
aparece nas mãos; nas 07 e 09 (câmera atrás do personagem) ele fica encoberto pelo corpo, então não dá para ver a
pega por essas imagens. O erro da pega (6.2) é a medida quantitativa.

## 7. Regressões verificadas

- Animações: `IDLE_REST`, `WALK`, `RUN`, `STRAFE_LEFT`, `STRAFE_RIGHT` e `JUMP` aparecem no roteiro, com transições.
- Fuzil: erro da mão direita e da esquerda 0,0000 m em todos os passos (`holdReport`).
- Mira: `AimAssist`, `AimTuning` e o disparo não foram alterados. O tiro continua saindo do centro da câmera.
- Fallback de cápsula continua presente. Usa o mesmo `ThirdPersonRig`, então a correção de sinal vale também para ele.

## 8. Limitações e pendências (não resolvidas nesta etapa)

1. **Não testado em aparelho.** Os toques foram exercitados pelos handlers reais no desktop, com ponteiros explícitos,
   mas não em tela sensível. Nenhum dispositivo físico está disponível neste ambiente.
2. **Mira desalinhada sem CORRER.** O corpo fica parado e a câmera gira livremente, então o cano aponta para a direção
   do corpo, não para a mira. O tiro sai do centro da câmera. Isso é a consequência direta do comportamento pedido
   ("personagem não acompanha"). Precisa de decisão na etapa de mira.
3. **Personagem encostado na parede.** A câmera fica a ~0,15 m atrás do pivô (perto da cabeça) e o personagem não é
   escondido nem transparente. Não há regra de "câmera sobre o ombro" nem de transparência.
4. **Colisão por um raio só.** Quinas e obstáculos finos em ângulos rasantes podem deixar a câmera passar. Não foi
   testado de forma exaustiva; o roteiro cobre uma parede plana e a arena.
5. **Aproximação imediata da câmera.** Quando um obstáculo entra no caminho, a câmera encurta no mesmo quadro (sem
   atravessar). Pode haver um salto visual; a retomada é suave.
6. **Andar de lado ou de costas sem CORRER.** O corpo não gira com o movimento, então o clipe é de strafe ou de marcha
   à ré. Coerente com o movimento que aparece, mas pode parecer estranho ao jogador. Decisão de design.
7. **Faixa preta no horizonte e paredes escuras.** Pré-existente (aparece no baseline `a309a5a`): faces das paredes e
   coberturas aparecem muito escuras de alguns ângulos. Não é desta etapa.
8. **Pitch mínimo mudou de −40° para −10°.** Não dá mais para olhar bem para baixo do chão, porque a câmera ficaria
   abaixo dele. Mudança deliberada.
9. **Botão CORRER é novo.** A especificação cita um botão de correr existente, mas ele não existia em nenhum branch.
   Foi criado, e a corrida por analógico no máximo deixou de existir.
