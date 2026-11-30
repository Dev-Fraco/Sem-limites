# Quaternius – Universal Animation Library (versão Standard, FREE)

- **Autor:** Quaternius (https://quaternius.com, https://quaternius.itch.io/universal-animation-library)
- **Licença:** CC0 1.0 Universal (domínio público; uso comercial e modificação permitidos, sem atribuição obrigatória). Texto em `LICENSE-CC0.txt`.
- **Cópia usada:** repositório público `J-Ponzo/gltf-universal-animation-library`, commit `e24c23c` (README diz que é a versão de 2025-06-10 do itch.io, em GLTF).
- **Arquivos:** `AnimationLibrary_Godot_Standard.gltf` + `.bin` (46 animações e um mannequin skinned de 1,80 m, 53 ossos, 30 ossos de dedos, 13,7 mil triângulos).

## Uso neste projeto

Fonte de **animações** (retargeting). O mannequin embutido **não é o personagem do jogo**: não tem rosto, cabelo, roupa nem texturas, e foi reprovado na análise visual. Ver `docs/personagem.md`.

Mapa de ossos para retargeting: `tools/character/retarget/bone_map.py` (`DEF-*` → `mixamorig:*`).
