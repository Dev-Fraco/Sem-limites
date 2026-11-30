# Personagem: SemLimites_Operador (Ara 3D Gen)

Versões em `assets/characters/sem-limites-operador/`:

| Arquivo | Uso | Triângulos | Texturas | Tamanho |
|---|---|---|---|---|
| `v2/high_2048.glb` | Referência e edição | 178.226 | 2048 px | 12,7 MB |
| `v2/medium_1024.glb` | **Versão principal para Android** | 58.286 | 1024 px | 7,2 MB |
| `v2/low_512.glb` | Aparelhos limitados | 48.874 | 512 px | 6,0 MB |
| `v1-original/SemLimites_Operador.glb` | Versão anterior, com óculos (preservada) | 178.226 | 2048 px | 13,7 MB |

Todas as versões têm o mesmo rig: 66 ossos Mixamo, 40 ossos de dedos, `WeaponR`, pose T.

## Otimização (sem alterar a aparência)

1. **Remoção de vértices não usados** (`tools/character/compact_glb.py`): a malha exportada tinha 3,5 milhões de vértices, dos quais só ~97 mil eram referenciados pelos triângulos. A geometria foi verificada triângulo a triângulo (`verify_geometry.py`): **idêntica** nas três versões.
2. **Texturas reduzidas** (`tools/character/optimize_glb.py`): imagens maiores que o limite foram redimensionadas com LANCZOS, mantendo PNG (normal e máscara) e JPEG (cor).
3. **Animações fora do GLB**: a versão de base é exportada com `--no-animations`. Os clipes ficam em arquivos próprios, como no exportador.

O GLB do exportador com animações embutidas tinha 31 MB; sem elas, o modelo cai para 7 MB.

## Análise visual (Chromium, `tools/character/preview/render.js`)

- **Óculos removidos.** Olhos visíveis em todas as versões.
- **Cabelo, barba e colete tático preservados.** Colete com bolsos e textura, cinto, calça de carga, botas de combate e luvas.
- **Antes e depois da otimização**: a versão Medium (1024 px) mantém a leitura do colete e do rosto. A Low (512 px) perde nitidez no braço, mas continua boa de longe. Comparação em `scratchpad` (não versionada).
- **Proporções**: altura do corpo **1,92 m**, sem contar o rifle (o `HeadTop_End` do rig está em 1,9197 m e o ponto mais alto da malha em 1,921 m). Quadril em 1,058 m, cerca de 55% da altura. Proporção humana normal.
- **Musculatura**: testei musculatura 0,9 e peso 0,6. O corpo ficou mais atlético, mas as bolsas de quadril do colete descolaram do corpo. **Mantive musculatura 0,65 e peso 0,5** por causa do encaixe do equipamento. Registrado como trade-off.

## Lacunas de aparência

- Rosto ainda não personalizado com a identidade do SEM LIMITES (usa o preset base).
- A versão Low não atinge o alvo de 5 a 10 mil triângulos: o próprio exportador gera 48 mil para `detail low`. Para um Low real seria preciso decimação de malha, que ainda não foi feita.

## Licença

Ver `docs/licencas.md` e `docs/licencas-animacoes.md`. Resumo: a base do personagem é CC0 (MakeHuman). Os clipes com origem CMU documentada podem ser usados; os demais 250 clipes **não** entraram no repositório nem no jogo.

## Integração no libGDX (pendente)

Não integrado ao jogo ainda. A escolha é `gdx-gltf` 2.3.0 (tag verificada no GitHub; publicada pelo JitPack como `com.github.mgsx-dev.gdx-gltf:gltf:2.3.0`, depende só de libGDX). A resolução acontece no GitHub Actions, porque o JitPack não é acessível desta sessão.
