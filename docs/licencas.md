# Licenças dos recursos e dependências

| Item | Uso | Licença | Observação |
|---|---|---|---|
| libGDX 1.13.1 (gdx, backends lwjgl3 e android) | Engine | Apache 2.0 | Dependência do jogo |
| Android Gradle Plugin 8.5.2 | Build do APK | Apache 2.0 | Só no build |
| JUnit 5.10.2 | Testes | EPL 2.0 | Só testes |
| Quaternius Universal Animation Library (Standard) | Não usada no personagem atual (arquivos mantidos em `assets/third_party/`) | CC0 1.0 | Ver `assets/third_party/quaternius-ual/PROCEDENCIA.md` |
| ara3d 0.22.0 (CLI) | Ferramenta de geração | MIT | Código. Não cobre automaticamente os dados gerados (ver linhas abaixo) |
| Ara: personagem base (MakeHuman) | Malha, esqueleto e texturas base do personagem | CC0 1.0 (MakeHuman, Data Collection AB, Joel Palmius, Jonas Hauquier) | Uso comercial livre, sem atribuição obrigatória (texto em `assets/characters/sem-limites-operador/LICENSE.txt`) |
| Ara: animações Walk, Slouch walk, Run, Strafe, Jump, Low punch, Cry, cadeira | Clipes de locomoção e reação | Base CMU Graphics Lab Motion Capture | Uso em produtos comerciais permitido; **não revender o dado de movimento sozinho** |
| Ara: demais clipes (rifle, tiro, recarga, combate, veículos, esportes) | Clipes de combate e outros | **Não documentado** na licença do exportador | **Bloqueia distribuição comercial** até confirmar a origem com o autor do ara3d. Não estão no repositório. Tabela completa em `docs/licencas-animacoes.md` |
| three.js 0.160.0 | Pré-visualização (ferramenta, não vai para o jogo) | MIT | Baixado pelo npm via `setup_vendor.sh`, não commitado |
| Khronos glTF-Sample-Models: CesiumMan, RiggedFigure | Só testes do inspetor (não vai para o jogo) | CC-BY 4.0 (Cesium) | Não usados no jogo |
| Vinish.dev soldiers | Personagem candidato | Não verificado (site bloqueado) | Não usado |
| Código da mira `AimAssist.java`, `AimTuning.java` | Mira autorizada | Fornecido pelo dono do projeto | Único sistema de mira; só a linha `package` foi alterada |
