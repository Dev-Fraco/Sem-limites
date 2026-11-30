# Pega do fuzil (RIFLE_LOW_READY): diagnóstico, correções e validação

Este documento registra a causa técnica de cada problema observado nas capturas do treinamento, a correção aplicada e
as medições que sustentam o resultado. Os números são de execuções reais do libGDX (desktop, Xvfb com Mesa) e da
medição de skinning feita fora do libGDX (`tools/character/skin_deform_check.py`), com os pesos do GLB.

## 1. Problemas observados e causas

### 1.1 Braço esquerdo atravessando o corpo

**Causa:** o polo do cotovelo (`LEFT_POLE` antigo = `(0,3; -1; -0,5)`) empurrava o cotovelo para baixo e para trás.
Com a mão dianteira na frente do peito, o cotovelo caía em `x = 0,17 m` (dentro do tronco, cuja meia-largura é 0,19 m).

**Correção:** polos escolhidos por geometria, um por lado:

- esquerdo `(1,0; -0,5; -0,2)`: cotovelo em `x ≈ 0,22`, fora do tronco com margem;
- direito `(-0,3; -0,9; -0,4)`: cotovelo em `x ≈ -0,30`, levemente atrás do tronco.

A checagem "cotovelos e ossos do braço fora do tronco" (elipse do tronco centrada no `Spine2`) passa:
menor valor = 1,83 no cotovelo; 1,05 no segmento do braço direito durante o strafe (fora, na borda).

### 1.2 Mãos dilatadas

Investigado com medição, não por suposição:

| Verificação | Resultado |
|---|---|
| Escala local/global dos ossos | desvio máximo `3·10⁻⁶` (preservada) |
| Escala herdada dos antebraços | nenhuma (todas as escalas = 1) |
| Skinning do bind (reprodução da malha) | erro máximo `0,000000 m` (a medição é fiel) |
| Alongamento de arestas da mão (mediana) | `1,000` em todas as poses |
| Arestas da mão com alongamento > 1,25 | 222 de 77.672 (0,29%), quase todas no punho |
| Comprimento punho → ponta do dedo médio | bind `0,224 m`; pose `0,153 m` (D) e `0,164 m` (E) |

A mão **não dilata**: ela encurta quando os dedos se curvam. O comprimento de 0,224 m do modelo é maior que o de uma
mão humana adulta típica (cerca de 0,17–0,19 m). Essa proporção é do modelo Ara e não foi alterada.

**Limitação real (punho):** a rotação do punho para alinhar a empunhadura estica algumas arestas do punho (máximo
×2,35, em 222 arestas). Corrigir exigiria mudar os pesos de skinning do modelo, o que altera o personagem.

### 1.3 Pegada e posição do fuzil

- O fuzil existe no GLB (3 malhas presas 100% ao osso `WeaponR`, 376 vértices). Ele estava escondido porque o
  antebraço ia para a frente e a arma ia junto.
- **Pega ancorada ao ombro direito** (`RightArm`), não ao tronco (`Spine2`). Com o tronco no `Spine2`, o salto
  comprimia o torso em ~25 cm; a distância ombro–empunhadura caía para 0,10 m, abaixo do limite de dobra do cotovelo
  (0,12 m). Ancorada ao ombro, a distância é fixa.
- **Inclinação do cano: ~23° para baixo.** Não é mais: o alcance do braço esquerdo limita. Com a dianteira a 0,20 m da
  empunhadura, a mão esquerda já chega a 0,48 m dos 0,56 m do braço. Uma inclinação maior exigiria o braço esquerdo
  esticado ou uma pega mais baixa, inalcançável sem o cotovelo cruzar o corpo.

### 1.4 Dedos

A pegada é procedural (`CharacterRig.applyFingers`), sobre a pose de repouso dos dedos do próprio GLB (40 ossos de
dedo). O eixo e o sentido de curvatura **não são fixos**: `probeFingers` testa X e Z, nos dois sentidos, e escolhe o
que aproxima a ponta da palma. Curvatura em `HoldPose` por dedo (direita: indicador 45° no gatilho, demais 75–80°;
esquerda: 60–70°, envolvendo o guarda-mão).

Medido: ponta do indicador até a palma, direita `0,106 → 0,041 m`; esquerda `0,106 → 0,024 m`.

**Limitação:** o modelo não tem geometria de gatilho nem de empunhadura separada; o contato dos dedos é aproximado
pela curvatura, não por colisão.

### 1.5 Mensagem "ERROR" na interface

A palavra vem do HUD: `ERROU` (CharacterTrainingScreen, `lastInfo = "ERROU"`) é o texto mostrado quando o tiro não
acerta nada. Não é erro de técnico. O único `Gdx.app.error` do projeto é o do fallback da sala de cápsula, e ele não
disparou em nenhuma execução (conferido nos logs do CI). As linhas `ALSA lib ... [error.core]` são do driver de áudio
do runner, sem efeito no jogo. Nada foi escondido.

### 1.6 Causas técnicas do libGDX descobertas durante a correção

Estas são as causas reais dos saltos e das deformações transitórias. Nenhuma foi "resolvida escondendo" o sintoma.

1. **Matriz local de osso animado.** O `AnimationController` marca o nó como animado, e
   `Node.calculateLocalTransform()` então ignora `translation/rotation/scale` e usa a `localTransform` em cache. Gravar
   só a TRS não tem efeito nesses ossos: o IK e a mistura de transição eram ignorados nos clipes.
   **Correção:** a pose é gravada na TRS *e* na `localTransform`, e lida a partir da `localTransform`.
2. **Peso da mistura no primeiro quadro.** O peso era calculado depois de descontar o `dt`, então o primeiro quadro já
   aplicava 27% da transição (um degrau visível). Agora o peso é calculado antes.
3. **Dupla mistura.** O controlador fazia sua própria transição entre clipes e lia a pose que eu gravava. A transição
   agora é feita só pela mistura do `CharacterRig` (`BLEND_S`).
4. **Matriz não ortonormal e quaternion de norma ≠ 1.** A matriz local que o controlador entrega para ossos animados
   chegou a ter escala espúria de até ~5% (não uniforme). O `slerp` do libGDX, para ângulos pequenos, também não
   renormaliza. A rotação é renormalizada na extração e após a mistura, e a escala vem da TRS do nó (nenhum clipe
   aprovado anima escala).
5. **Torção herdada do clipe.** O solver define a direção do osso, mas o giro em torno dele vinha do clipe, e saltava
   ao trocar de animação. A torção do braço superior, do antebraço e da mão agora é fixada por uma referência
   (o polo, e o "para cima" da própria arma para a mão).
6. **Ordem de atualização da mão.** `alignRoll` lia a orientação global antes de ela ser recalculada, o que deixava a
   mão dependente do quadro anterior (salto de 15°). Corrigido com `calculateTransforms()` entre as duas operações.

## 2. Métricas finais (execução real, 39 checagens)

| Critério | Medida | Limite | Situação |
|---|---|---|---|
| Erro do punho até o alvo (todos os clipes e transições) | pior `0,0001 m` (0,1 mm) | ≤ 1 cm | ok |
| Ângulo interno do cotovelo | `54,1°` a `133,4°` | `25°` a `170°` | ok |
| Cotovelo fora do tronco (elipse) | menor valor `1,83` | ≥ 1 | ok |
| Braço superior e antebraço fora do tronco | menor valor `1,05` | ≥ 1 | ok (na borda, strafe) |
| Inversão de lado do cotovelo | `0` quadros de 528 | 0 | ok |
| Variação do cotovelo por quadro | máx. `2,1°` | < 10° | ok |
| Variação de rotação dos ossos do braço por quadro | máx. `5,5°` | < 10° | ok |
| Escala dos ossos (desvio do bind) | máx. `3·10⁻⁶` | < 10⁻³ | ok |
| Dedos se curvam sobre a arma | ponta-palma ↓ 6,5 cm (D) e 8,2 cm (E) | ≥ 1 cm | ok |
| Pés fixados e caminhada (checagens estáticas) | 31 de 31 | — | ok |

Transições cobertas pela sequência: repouso → andar → correr → repouso → pular → strafe esquerda → strafe direita.

## 3. Deformação de malha (medida fora do libGDX)

`tools/character/skin_deform_check.py` aplica a skinning do GLB com as matrizes globais exportadas pelo rig
(`CharacterRig.dumpGlobals`). Referência: repouso dos braços **sem** a pega.

| Região | Sem a pega (repouso) | Com a pega (repouso) | Com a pega (clipes) |
|---|---|---|---|
| Braço (p95 do alongamento) | 1,24 | 1,27 | 1,26–1,29 |
| Tronco (p95) | 1,15 | 1,33 | 1,31–1,33 |
| Antebraço (p95) | 1,06 | 1,22 | 1,21–1,22 |
| Mão (mediana) | 1,000 | 1,000 | 1,000 |

**Limitação real (ombro e tronco):** o alongamento de 1,2–1,3 (p95) no ombro e no pescoço já existe sem a pega. Aparece
quando o braço sai da pose em T do bind, pelos pesos de skinning do próprio modelo. A pega aumenta um pouco o tronco
(1,15 → 1,33). Corrigir exigiria editar os pesos do modelo, o que altera o personagem; por isso fica documentado.

## 4. Capturas reais (libGDX, câmera do jogo e câmeras de validação)

Arquivos gerados pelo job `personagem` e publicados no artifact `personagem-capturas`:

- `01-parado-costas`, `02-parado-frente`, `03-parado-esquerda`, `04-parado-direita`, `05-parado-45`
- `06-andando-45`, `07-correndo-costas`, `08-strafe-esquerda-frente`, `09-strafe-direita-frente`, `10-pulo-direita`
- `11-maos-close-frente` (close nas duas mãos)

Os dados por clipe estão em `pega-metricas/relatorio-deformacao.txt` (artifact `pega-metricas`).

## 5. Pendências reais

1. **Inclinação do cano** limitada a ~23° pelo alcance do braço esquerdo. Para ir além, é preciso redesenhar a arma
   (fuzil mais curto ou dianteira mais próxima do corpo) ou aceitar outra pega.
2. **Deformação de ombro e tronco** pelos pesos do modelo (seção 3). Solução: editar os pesos do GLB em ferramenta de
   modelagem, com nova licença e versão do personagem.
3. **Punho:** 0,29% das arestas da mão esticam até ×2,35 com a rotação do punho. Mesma causa da seção 2.
4. **Proporção da mão:** 0,224 m contra ~0,17–0,19 m humanos. É do modelo Ara; não foi alterada.
5. **Dedos:** curvatura procedural, sem colisão com geometria de gatilho ou empunhadura.
6. **Mira:** o jogo ainda não tem mira com a arma, então não há captura de mirar.
7. **Bot:** segura o fuzil, mas nenhuma captura mostra a arma do bot no momento do impacto.
8. **Aparelho:** nada disto foi testado em celular; o desempenho no Android não foi medido.
9. **Câmera:** fora desta etapa, conforme pedido. Pendências registradas para a próxima etapa: girar a câmera à direita
   move a câmera para a esquerda, mover para cima faz a câmera descer, girar a câmera com o personagem parado não deve
   girar o corpo, e ao correr o personagem deve acompanhar a câmera.
