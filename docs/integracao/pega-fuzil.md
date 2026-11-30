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
- **Inclinação do cano (etapa de acabamento): ~46° para baixo**, com a empunhadura na altura do peito
  (`(-0,14; 1,34; 0,17)` no modelo) e a dianteira a 0,25 m dela. Antes era ~23°. Ver seção 7.1 para a busca
  numérica e o trade-off de altura.

### 1.4 Dedos

A pegada é procedural (`CharacterRig.applyFingers`), sobre a pose de repouso dos dedos do próprio GLB (40 ossos de
dedo). O eixo e o sentido de curvatura **não são fixos**: `probeFingers` testa X e Z, nos dois sentidos, e escolhe o
que aproxima a ponta da palma. Curvatura em `HoldPose` por dedo (direita: indicador 45° no gatilho, demais 75–80°;
esquerda: 60–70°, envolvendo o guarda-mão).

Medido: ponta do indicador até a palma, direita `0,106 → 0,041 m`; esquerda `0,106 → 0,024 m`.

**Acabamento:** a mão esquerda estava com o punho (osso da mão) sobre o guarda-mão, e a palma a ~9,5 cm dele. Por
isso nenhum dedo tocava a arma, por mais que a curvatura aumentasse. Agora o punho fica 0,095 m abaixo da dianteira,
com os dedos para o topo da arma, e a palma envolve o guarda-mão. Distância ponta–superfície do fuzil (triângulos,
`tools/character/contato_dedos.py`), pose de repouso:

| Dedo | Direita | Esquerda |
|---|---|---|
| Indicador | 1,2 cm (no gatilho) | 1,6 cm |
| Médio | 2,6 cm | 1,1 cm |
| Anelar | 2,1 cm | 1,1 cm |
| Mindinho | 1,7 cm | 1,4 cm |
| Polegar | 0,2 cm | 3,1 cm |

**Limitações:** o modelo não tem geometria de gatilho nem de guarda-mão separada, então o contato é medido contra a
superfície do fuzil, não por colisão. A curvatura usa 120° no médio, anelar e mindinho direitos: perto do limite
de flexão de um dedo humano (PIP ~110–120°). Com 95°, o médio ficava a 3,4 cm.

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

## 2. Métricas finais (execução #15, commit `98507f5`, job `personagem`, 39 checagens)

Números lidos do log do CI (run 46409924104). A execução da etapa anterior (#14) está em comparação na seção 7.

| Critério | Medida (CI #15) | Limite | Situação |
|---|---|---|---|
| Erro do punho até o alvo (todos os clipes e transições) | pior `0,0002 m` (0,2 mm) em 528 quadros | ≤ 1 cm | ok |
| Ângulo interno do cotovelo | `47,3°` a `99,2°` | `25°` a `170°` | ok |
| Cotovelo fora do tronco (elipse) | menor valor `3,32` | ≥ 1 | ok |
| Braço superior e antebraço fora do tronco | menor valor `1,05` (strafe esquerda, quadro 29, braço direito) | ≥ 1 | ok (na borda) |
| Inversão de lado do cotovelo | `0` de 528 quadros | 0 | ok |
| Variação do cotovelo por quadro | máx. `1,72°` | < 10° | ok |
| Variação de rotação dos ossos do braço por quadro | máx. `5,54°` | < 10° | ok |
| Escala dos ossos (desvio do bind) | máx. `0,000004` | < 10⁻³ | ok |
| Dedos se curvam sobre a arma | ver seção 7.2 | ≥ 1 cm | ok (ver nota) |
| Clipes compatíveis com os 66 ossos | 11 de 11 | — | ok |
| Caminhada move o pé esquerdo | `0,230 m` | > 0,05 m | ok |

Transições cobertas: repouso → andar → correr → repouso → pular → strafe esquerda → strafe direita.

## 3. Deformação de malha (medida fora do libGDX)

`tools/character/skin_deform_check.py` aplica a skinning do GLB com as matrizes globais exportadas pelo rig
(`CharacterRig.dumpGlobals`). Referência: repouso dos braços **sem** a pega.

| Região | Sem a pega (repouso) | Com a pega (repouso) | Com a pega (clipes) |
|---|---|---|---|
| Braço (p95 do alongamento) | 1,24 | 1,27 | 1,26–1,29 |
| Tronco (p95) | 1,15 | 1,33 | 1,31–1,33 |
| Antebraço (p95) | 1,06 | 1,22 | 1,21–1,22 |
| Mão (mediana) | 1,000 | 1,000 | 1,000 |

**Ajuste de pesos (etapa de acabamento), em `v3-ombro/`:** a parte do ombro, pescoço, peito e tronco que esticava
foi suavizada com `tools/character/ajuste_pesos_ombro.py`. Só os pesos (`JOINTS_0`/`WEIGHTS_0`) de ~7.500 vértices
dessas regiões mudaram. Mãos e pernas ficaram de fora. O `v2` original permanece intacto.

Média sobre as poses, original (v2) → ajustado (v3):

| Região | Mediana (v2 → v3) | p95 (v2 → v3) |
|---|---|---|
| Braço | 0,963 → 0,924 | 1,24 → 1,11 |
| Antebraço | 1,000 → 0,992 | 1,25 → 1,15 |
| Tronco | 1,000 → 1,000 | 1,32 → 1,19 |
| Mão | 1,000 → 1,000 | 1,46 → 1,46 |

**Execução #15 (CI, com o modelo v3), lida do log do job `personagem`:**

| Pose | Braço (mediana / p95) | Tronco (mediana / p95) | Antebraço (mediana / p95) | Mão (mediana / p95) |
|---|---|---|---|---|
| Repouso com a pega | 0,924 / 1,113 | 1,000 / 1,193 | 0,992 / 1,153 | 1,000 / 1,456 |
| Repouso sem a pega | 0,970 / 1,090 | 1,000 / 1,151 | 1,000 / 1,075 | 1,000 / 1,000 |

Sem a pega, o v3 tem p95 de braço e tronco ~1,09–1,15. Com a pega, sobe para 1,11–1,19: a pega ainda aumenta um pouco
o alongamento, e a mão (p95 1,456) só tem alongamento com a curvatura dos dedos.

Arestas acima de 1,25 (todas as poses): 4,63% → 2,20%. Pior aresta: ×3,09 → ×2,96. O pior caso restante está na base
do pescoço, no ombro direito, na pose sem a pega (~129 arestas acima de ×2), e não foi corrigido para não comprimir
mais o braço.

**Custo honesto:** a mediana do braço cai ~3% (compressão média leve). Mais suavização reduziria mais o alongamento,
mas comprimia os braços (mediana 0,85 com suavização forte), o que é perda de volume. Não foi aceito.

## 4. Capturas reais (libGDX, câmera do jogo e câmeras de validação)

Arquivos gerados pelo job `personagem` e publicados no artifact `personagem-capturas`:

- `01-parado-costas`, `02-parado-frente`, `03-parado-esquerda`, `04-parado-direita`, `05-parado-45`
- `06-andando-45`, `07-correndo-costas`, `08-strafe-esquerda-frente`, `09-strafe-direita-frente`, `10-pulo-direita`
- `11-maos-close-frente` (close nas duas mãos)

Os dados por clipe estão em `pega-metricas/relatorio-deformacao.txt` (artifact `pega-metricas`).

## 5. Pendências reais (após a etapa de acabamento)

1. **Proporção da mão:** 0,224 m (punho à ponta do dedo médio, na malha) contra ~0,17–0,19 m de uma mão humana adulta
   típica. Está no modelo Ara e não foi alterada, porque a regra é não mudar a proporção. Com a curvatura, a mão
   encurta para 0,153–0,164 m. Solução: modelo com mão de outra proporção (outro personagem ou nova exportação).
2. **Punho:** 0,29% das arestas da mão esticam até ×2,35 na rotação do punho. Corrigir exige ajustar os pesos do punho,
   o que não foi feito nesta etapa, porque o alvo era ombro e tronco.
3. **Ombro e tronco:** ajustados (seção 3), mas o p95 do braço (1,11) e do tronco (1,19) continua acima de 1,0. Parte
   desse alongamento é inerente aos pesos do modelo quando o braço sai do T do bind, e existe sem a pega. Visualmente,
   o antes e o depois do close no ombro são muito parecidos (`comparacao_ombro_antes_depois.png`), porque o alongamento
   residual fica sob a manga e o colete.
4. **Inclinação do cano:** ~46° (era ~23°). Acima disso, o alcance do braço esquerdo não fecha com a dianteira na frente
   do peito (seção 7.1).
5. **Dedos:** curvatura procedural, medida contra a superfície do fuzil. Sem geometria de gatilho no modelo.
6. **Mira:** o jogo ainda não tem mira com a arma.
7. **Bot:** segura o fuzil, mas nenhuma captura mostra a arma do bot no momento do impacto.
8. **Aparelho:** nada disto foi testado em celular; o desempenho no Android não foi medido.
9. **Câmera:** fora desta etapa, conforme pedido. Pendências para a próxima etapa: girar a câmera à direita move a
   câmera para a esquerda, mover para cima faz a câmera descer, girar a câmera com o personagem parado não deve girar
   o corpo, e ao correr o personagem deve acompanhar a câmera.

## 7. Etapa de acabamento

### 7.1 Inclinação do cano: por que ~46° é o limite prático

A busca numérica (amostragem aleatória de posições da empunhadura, direção do cano e distância da dianteira) testou
os seguintes critérios: o cano e as mãos fora do volume do tronco (elipse de 0,19 × 0,13 m), cotovelos entre 45° e
170°, distância ombro–mão dentro do alcance (0,56 m), e a dianteira à frente do peito.

- A inclinação depende da altura da empunhadura. Com a empunhadura na altura da cintura, a busca só encontrou cerca de
  23° com a dianteira a 0,20 m: abaixo disso, a mão esquerda precisa de um braço quase esticado para alcançar a
  dianteira. Foi essa a geometria da etapa anterior.
- Com a empunhadura no peito (y ≈ 1,34), a inclinação máxima viável encontrada foi ~46°, com o cotovelo esquerdo a
  104–124° e o direito a 56–65°.
- Empunhadura mais externa (x ≈ -0,22): o cotovelo esquerdo sobe para ~124°, e o alcance fica mais justo. Por isso a
  empunhadura foi mantida em x ≈ -0,14.

Trade-off: 46° exige a arma mais alta, e a coronha fica perto do ombro direito. É a postura de *low ready alto*
(port/ready), não de cano apontando ao chão. Um low ready mais baixo (cano a 20–30°) continua possível, mas exige outra
empunhadura. Quem decide é o desenho do jogo.

### 7.2 Dedos

- Verificado: a curvatura procedural já existia (`applyFingers`, eixo e sentido descobertos em `probeFingers`).
- Corrigido: a mão esquerda estava com o punho sobre o guarda-mão (ver seção 1.4). Agora os dedos envolvem a arma.
- Medido: contato de todos os dedos principais dentro de 3,1 cm; médio, anelar e mindinho da esquerda dentro de 1,4 cm.
- Nota de auditoria: no log da execução #15, a linha de detalhe da checagem do indicador **esquerdo** repete os valores
  do direito (`0,041 m` e `0,106 m`). Está em investigação (ver relatório de acompanhamento) e não altera o resultado
  do contato medido em `contato_dedos.py`.

### 7.3 Capturas (libGDX, câmera do jogo e de validação)

Arquivos publicados no artifact `personagem-capturas`:

- `01` costas, `02` frente, `03` lado esquerdo, `04` lado direito, `05` 45° (parado)
- `06` andando 45°, `07` correndo de costas, `08` strafe esquerda, `09` strafe direita, `10` pulo
- `11` close nas duas mãos, `12` close no ombro direito (antes e depois em `comparacao_ombro_antes_depois.png`)
