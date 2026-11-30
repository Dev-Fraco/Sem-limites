# Personagem: estado da avaliação

## Decisão pendente

Nenhum personagem definitivo foi aprovado. O bot de treino continua sendo a cápsula temporária.

## Candidatos avaliados

| Candidato | Acesso | Resultado |
|---|---|---|
| Vinish.dev – pacote de 12 soldados (https://vinish.dev/free-3d-models/soldiers) | **Bloqueado**: o proxy recusa o domínio (HTTP 403). Nada baixado. | Pendente. Precisa dos arquivos enviados manualmente (ver "Importação"). |
| Akuyzer – Rigged Characters Sampler (itch.io) | `ENOTFOUND` | Não avaliado. |
| theunseenvulga – Diesel e Tony (itch.io) | `ENOTFOUND` | Não avaliado. |
| Quaternius – mannequin da Universal Animation Library (CC0) | Acessível (GitHub) | **Reprovado como personagem.** Rig e animações bons: 1,80 m, 53 ossos, 30 dedos, 46 animações, pose de caminhada natural. Mas: sem rosto, sem cabelo, sem roupa, **sem textura** (0 texturas), cores lisas. Vale como fonte de animações, não como personagem. |
| Khronos CesiumMan e RiggedFigure (CC-BY 4.0) | Acessível (GitHub) | **Reprovados**: 1,14 m e 0,33 m, sem dedos, nomes de ossos COLLADA. Usados só para testar o inspetor. |

## Importação (quando os arquivos chegarem)

1. Colocar o pacote em `assets/incoming/vinish/` (ou enviar pela conversa).
2. `python3 tools/character/glb_inspect.py <arquivo.glb> --json relatorio.json` (ou `.gltf`). Precisa passar: humanoide completo, 10 dedos, no máximo 4 influências por vértice, pesos somando 1, altura ~1,8 m.
3. `tools/character/preview/setup_vendor.sh` uma vez, depois `node tools/character/preview/render.js <modelo> <saida.png> front` (e `close-head`, `side`). A análise visual é obrigatória: o inspetor não julga aparência.
4. Só depois de aprovado: registrar procedência e licença em `assets/third_party/<nome>/PROCEDENCIA.md` com o texto da licença.

Critérios de aprovação visual: rosto, cabelo, roupa tática com materiais diferentes, texturas (PBR ou difusas, até 2048 px), proporção humana, sem cabeça exagerada.
