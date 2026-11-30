# Combate: corrida, câmera, mira, disparos e postura de ombro

Branch `feat/combat-aim-shooting-camera`, a partir de `feat/hud-mobile-buttons` (78b91c0, CI #18 verde).

## 1. Causa do CORRER que não funcionava

Não era o botão nem o toque (o HUD mostrava PRESSED e o roteador estava correto). Três causas no movimento:

1. `LocomotionMachine` só entrava em RUN com velocidade >= 3,2 m/s. A velocidade é 4,2 × intensidade do analógico,
   então com o analógico abaixo de ~76% o personagem andava com CORRER preso.
2. Componente lateral do analógico cancelava a corrida (`lateralIntent`).
3. A corrida exigia movimento para frente em relação ao corpo; com o corpo fora de alinhamento com a câmera, o
   movimento virava lateral e a corrida caía para WALK.

Correção: `GroundMovement` (core). A corrida vale com CORRER pressionado + movimento real + em pé + sem mirar/atirar.
Analógico parcial corre a 4,2 × intensidade. Parado com CORRER, não corre no mesmo lugar.

Verificado no jogo (`-Dsmoke.combat`): C14–C16 RUN com analógico cheio e parcial; C17 soltou → IDLE.

## 2. Movimento com giro (sem strafe nem marcha à ré)

- Direção desejada = yaw da câmera + ângulo do analógico (esquerda −90°, direita +90°, trás 180°).
- O corpo gira pelo menor caminho (360°/s padrão, ajustável). Translação só para a frente do corpo.
- Alinhamento: 1 até 30° de erro, cai a 0 em 90° (gira no lugar, sem clipe). Diagonal não acelera.
- Mirando: corpo voltado para a câmera, só anda para frente (70% da velocidade). Lateral e trás não andam.
- `LocomotionMachine` recebe só velocidade para frente e a flag de corrida. Não seleciona STRAFE_LEFT,
  STRAFE_RIGHT nem clipe ao contrário. Os arquivos de clipe continuam no projeto (não são usados).
- Verificado (C18–C25): esquerda gira −90 e anda (x cresce); trás gira 180 e anda para frente (z decresce).

## 3. Câmera em terceira pessoa

- Ombro direito: origem do raio = pivô + eixo direito da CÂMERA × 0,30 m (`aimOrigin`). Antes usava o eixo do corpo, e a
  câmera orbitava o personagem ao ele girar para o analógico. Agora só o giro da câmera move a origem (teste
  `origemDaCameraSoMudaComOGiroDaCamera`).
- Pitch de −30° (olhar para cima) a 80° (olhar para baixo). Antes: −10° a 60°.
- Altura mínima da lente 0,35 m: a distância é reduzida ao olhar para cima (`floorLimitM`). Testado em toda a faixa.
- Varredura de 360° sem inversão de eixos (teste `varredura360EmYawNaoInverteOsEixos`).
- Roteiro de câmera (60 passos) sem exceção.
- Vertical: arrastar para cima olha para cima (pitch diminui); para baixo, olha para baixo (pitch aumenta). Antes estava
  invertido (teste `arrastarParaCimaOlhaParaCima`).
- Botão ATIRAR também é superfície de mira: segurando, arrastar move a mira (como no sistema enviado). Quem é dono do
  arrasto é o primeiro dedo que começa a olhar (`HudInput`, teste `segurarAtirarEArrastarMoveAMira`).

### 3.1 Pulo e corrida
- Pulo sem clipe e sem animação de preparação: salto procedural de 0,6 s e 0,5 m (`LocomotionMachine.hopHeightM`).
  Começa no quadro do pedido. Antes, o clipe `jump` travava o personagem por 2,8 s.
- CORRER sem analógico: corre na direção da câmera, já no primeiro quadro (o corpo gira para ela). Com o analógico,
  corre na direção dele, como antes.
- CORRER e MIRAR são de um toque com trava: um toque liga, outro desliga. Mirar continua aberta ao andar e ao atirar.
  Atirar ou mirar cancela a corrida (a trava de correr é desligada).
- Atirando ou com a mira aberta, o corpo gira rápido (900°/s) para a direção da câmera, então a arma sai da mira mesmo
  quando o personagem estava de costas ou de lado.
- Recarga automática: ao gastar o último tiro do pente, a recarga começa sozinha (se houver reserva).

## 4. Mira

### 4.1 ADS e campo de visão
- MIRAR: postura de ombro sobe (blend 0 → 1, 6/s), FOV vai ao da mira em uso, o corpo fica voltado para a câmera.
- Soltar: blend desce suavemente (verificado: 1,00 → 0,03), FOV volta a 67°. Sem teletransporte de câmera no ADS.

### 4.2 Tipos de mira (`Sight`)
| Tipo | FOV ao mirar | Ampliação | Retícula |
|---|---|---|---|
| sem ampliação (ferro, em uso) | 60° | 1× | cruz |
| ponto vermelho | 60° | 1× | ponto |
| holográfica | 58° | 1× | anel + ponto |
| 2× | 34° | 2× | cruz com marcas |
| 4× | 17° | 4× | cruz com marcas |
| sniper | 9° | 8× | luneta (círculo e faixas escuras) |

Só a mira de ferro é encontrada no jogo (não há acessórios de mira no treino). As outras estão implementadas e
testadas (`SightTest`) e aparecem nas capturas `combate-06/07/08`.

### 4.3 Sensibilidade (`Sensitivity`, `AimController`)
Fonte única: `Sensitivity`, com os valores do sistema de mira enviado (AimSettings v11). Escala em graus por quadro:
`BASE` 4 rad por altura de tela × 100%, normalizada pela altura (um mesmo gesto dá o mesmo ângulo em qualquer tela).
- Fora do tiro: vale a geral (1,0).
- Mirando: vale também a categoria da mira (ponto vermelho 0,8; 2× 0,6; 4× 0,35; sniper 0,3). A geral não entra duas vezes.
- Atirando: a geral não vale; só X e Y (padrão 1,0 e 1,0).
- Fixos: horizontal 1,0, vertical 0,85, suavização 0,35 (o arrasto chega distribuído em alguns quadros).
- Por categoria de arma: PISTOLA, REVOLVER, SUBMETRALHADORA, FUZIL, ESPINGARDA, PRECISAO (esta com 0,8).
- Abertura por arma (9 armas): guardada e mostrada na tela; ainda sem efeito (o envio não diz o que ela muda).
- Os ajustes ficam salvos no aparelho (`AimSettingsStore`). Tela: **Configurações** no lobby, item "Mira e sensibilidade".

### 4.4 Assistência (AimAssist existente, sem alterações)
O AimAssist já existia no core e não era chamado pelo jogo. `AimCoordinator` escolhe, a cada quadro, se ele age:
- **PADRÃO**: ativo ao apertar o tiro (aquisição), com preferência pelo torso.
- **PRECISO AO MIRAR**: desligado com mira óptica aberta; fora dela, igual ao PADRÃO.
- **CONTROLE TOTAL**: sem assistência.
Parâmetros de `AimTuning` não foram alterados. Convenção de yaw/pitch confirmada: o assist usa o mesmo sinal do rig.

Medido (roteiro de combate, erro de 4° à direita, 10 m do bot):
- PADRÃO: acertos 9 → 11 (assistência puxou a mira para o torso).
- CONTROLE TOTAL: acertos 11 → 11 (sem correção).

Ponto a declarar: o snap da aquisição (AimTuning.snapHabilitado = true) é do sistema existente. Ele move a mira para o
alvo no aperto do tiro. Não é teletransporte de câmera do ADS, mas é um salto da mira.

## 5. Postura de combate (coronha no ombro)

- Medidas da malha do fuzil (coordenadas locais do socket WeaponR): coronha (0,055; −0,185; −0,278), ponta do cano
  (−0,049; 0,478; 0,334). Comprimento 0,906 m. Cano sai 0,582 m da empunhadura.
- Socket virtual **Muzzle** = ponta do cano (`HoldPose.MUZZLE_SOCKET_LOCAL`), usado como origem visual dos tiros.
- Pega calculada a cada quadro: a coronha vai para o ombro direito (`RightArm` + ajuste), a empunhadura sai da
  coronha, a guarda dianteira fica a 0,18 m no ombro. IK de dois ossos resolve os braços; polo do cotovelo direito
  muda para baixo e para fora.
- Erro de pega medido: mão direita 0,0000 m em todos os quadros; **mão esquerda ~0,07 m** (pendência).
- Cabeça alinhada à arma: **não implementado** (pendência).
- Inspeção (`-Dsmoke.pose`, câmera livre, sem efeito no jogo): costas, frente, lado direito e três quartos.

## 6. Recuo

`RecoilSpec` por arma (vertical, horizontal, recuo da empunhadura, retorno, oscilação, teto). Rifle de treino:
1,6° vertical, 0,5° deriva, 0,02 m de recuo, retorno 7/s, oscilação 0,25°, teto 6°.
`RecoilState`: acumula por tiro, relaxa exponencialmente, independe do FPS (testado com 60 e 120 quadros/s),
oscilação determinística (sem sorteio). O cano sobe e a arma recua no IK; a câmera recebe o mesmo coice, então a
mira sobe junto e o tiro segue a mira.
Medido no roteiro: pitch 1,60° no primeiro tiro, acumula na rajada (teto 6°), volta a 0 após soltar.

## 7. Disparo: origem no cano, traçador, impacto e dano

- Origem visual: socket Muzzle. Clarão na boca (50–60 ms), traçador até o ponto de mira (90 ms), impacto no alvo
  (sangue no corpo, poeira no chão, faísca na parede, 0,32 s).
- O tiro continua decidido pela mira (centro da câmera) pelo sistema de disparo existente (`ShotResolver`,
  `TrainingBot.hit`). Os efeitos não causam dano.
- Obstrução: se uma parede está entre a boca e o ponto de mira, o tiro para na parede e não atinge o alvo
  (`ShotResolver.muzzleBlocked`, testado: parede entre, parede depois, boca dentro de parede).
- Cadência e munição: `WeaponState` (inalterado). Cada tiro gera seu clarão e seu recuo.
- Verificado: 8 tiros de uma rajada → 8 acertos no bot; captura `combate-02-tiro-clarao.png` mostra o clarão na
  ponta do cano e o traçador até o bot ("TORSO −25").

## 8. Regras de prioridade (`ActionRules`)

Morto e curando não agem. Painel aberto não age. MIRAR e ATIRAR cancelam CORRER. Mirar e atirar juntos são
permitidos. PULAR só no chão, em pé, sem cura, sem repetir no ar. Testado em `ActionRulesTest`.

## 9. Testes

- Core: 228 de 228 (inclui GroundMovement, LocomotionMachine, câmera, recuo, muzzle, mira, sensibilidade, regras,
  controlador de arrasto, bots da arena e alvos da arena).
- Roteiros no jogo (libGDX, Xvfb): combate (33 passos), HUD (44 registros), câmera (60 passos), pose (4 vistas),
  smoke original (4 acertos, igual ao baseline). Zero exceções em todos.
- Multitoque: coberto por `HudInputTest` (11 casos) e pelo roteiro de HUD.
- Android real: **não testado** (sem dispositivo).

## 10. Limitações e pendências

1. Garena: não foi possível ler as páginas de referência (DNS não resolve nesta sessão). Tipos de mira e categorias
   vêm do pedido, não da fonte pública.
2. Cabeça não se alinha à arma (só o corpo e os braços).
3. Mão esquerda na postura de ombro com ~7 cm de erro (alcance do braço).
4. Luneta: a câmera fica a 3,2 m atrás do personagem; ao mirar com 8× o corpo ocupa boa parte da luneta. Falta
   recuar a câmera no ADS.
5. Snap da aquisição do AimAssist é o existente (AimTuning, não alterado).
6. Dados (dano, cadência, pente, alcance) das 9 armas ainda não entregues: `WeaponCatalog` traz só nomes e categoria.
   O rifle de treino é a única arma com dados e modelo.
7. Só a mira de ferro está disponível no treino com personagem. A arena tem todas as miras.
8. Luneta: a arena usa `Sight.SNIPER` (8×, o valor já existente). O envio dizia 6×; confirmar qual vale.
9. Em ADS a câmera não se aproxima do ombro nem troca de lado (o ombro direito é mantido).
10. Não testado em aparelho Android.

### 10.1 Arena de mira e ajustes (integração do sistema enviado)
- `AimArenaScreen` (lobby > ARENA DE MIRA): 3 alvos em cápsula (PARADO, ANDANDO, CORRENDO), 200 de vida, somem ao
  morrer e voltam em 2,5 s. Modos PADRAO / PRECISO AO MIRAR / CONTROLE TOTAL, miras, recuo, FOGO, MIRAR, RECARREGAR,
  ZERAR. Sem personagem visível (a câmera fica na altura da cabeça).
- `AimSettingsScreen` (lobby > CONFIGURACOES): barras de 0 a 200, duas colunas, RESTAURAR PADROES, salva ao voltar.
- Dispersão: zero. Todo tiro sai da mira, como pedido. O recuo continua (`RecoilState`).
- Não portado: o `HitDetection` do envio (a `ShotResolver` já faz o mesmo, com a checagem do cano), o `ShootingSystem`
  do envio (tinha dispersão, retirada) e os testes com dependências que não foram enviadas (`World`, `Enemies`,
  `DamageSystem`, `CombatFx`, `WeaponConfig`).
- Pendente de dados: o luneta.png não existe; a luneta é procedural (`hud/Scope`).

## 11. Rodada: munição, ímã, dano, corrida, pulo, agachar, configurações

- **Munição infinita (treino):** `WeaponState.setInfinite`. O pente e a reserva não mudam; a cadência continua valendo.
- **Dano na tela:** só o número, sem o nome da região. Amarelo no corpo, vermelho na cabeça (`Popup.head`).
- **Ímã (aquisição e correção):** o alvo é o osso `Spine` (abdômen). Antes era `Spine1` (peito). A correção continua
  só ao atirar e usa o mesmo `AimAssist` (sem alteração de parâmetros).
- **Corrida com a arma:** ao correr, o cano sobe e a empunhadura vai para a cintura, à frente do corpo; a mão direita
  segura a empunhadura e a esquerda, o guarda-mão. Transição suave (`CharacterRig.setRunBlend`). **Aproximação:** a
  posição do cotovelo usa o polo já existente; confirmar no aparelho.
- **Pulo:** altura de 1,0 m (antes 0,5 m). Sem clipe; as duas coxas inclinam para trás durante o salto e voltam ao
  normal ao pousar (`CharacterRig.setLegPose`). Rotação aplicada na matriz local dos ossos (a TRS não basta).
- **Agachar:** procedural, sem clipe de agachar: coxas para a frente e joelhos dobrados, pés no chão. Confirmar no aparelho.
- **Configurações** (lobby > CONFIGURACOES): submenu com **Editar HUD** e **Editar sensibilidade**.
- **Editar sensibilidade:** Sensibilidade de movimento, Sem mira, 2x, 4x, 8x (sniper), Sensi X e Sensi Y. Sensi X e Y
  só valem ao atirar (horizontal e vertical; quanto maior, mais sensível). Ponto vermelho e holográfica usam "Sem mira".
  Abertura por arma saiu da tela.
- **Editar HUD:** arrasta qualquer controle (inclusive o analógico); tamanho de 0,5× a 1,8×; opacidade de 15% a 100%.
  Salva no aparelho (`HudCustomStore`); a tela de treino usa o mesmo layout (`HudLayout.of(w, h, custom)`).
- **Testes:** core 247 sem falhas. Roteiros de combate (10 acertos) e de câmera, sem exceções. Roteiro de animação
  (`-Dsmoke.anim=true`): corrida, pulo e agachar capturados em vista de trás e de lado.
- **Não validado no aparelho:** arrastar controles no editor (toque real), a pose de corrida e o agachar.
