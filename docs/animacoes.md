# Animações

Fonte atual: Ara 3D Gen (CLI `ara3d`), exportadas em `assets/characters/sem-limites-operador/clips/` (um GLB por clipe, só esqueleto + animação). Mapeamento de estados em `AnimationClips.java`.

## Cobertura por necessidade

| Necessidade | Clipe no Ara | Situação |
|---|---|---|
| Parado | `idle` | OK |
| Andar | `walk` | OK |
| Correr | `run` | OK |
| Agachar (parado) | `crouch` | OK |
| Agachar andando | `rifle_crouch_walk` (armado) | **Lacuna** desarmado |
| Pular / no ar / aterrissar | `jump_start`, `jump_air`, `jump_land` | OK |
| Queda | `fall` (uma vez) | Parcial: sem loop de queda |
| Reação a acerto | `hit_front`, `hit_back`, `hit_left`, `hit_right` | OK |
| Deitar | `lie_down` (uma vez) | **Lacuna**: sem deitado em loop |
| Rifle parado (low ready) | `rifle_idle` | OK, cano mais alto que o pedido |
| Mirar | `rifle_aim` | OK |
| Tiro único / automático | `rifle_fire`, `rifle_fire_auto` | OK |
| Recarga | `rifle_reload` | OK |
| Andar mirando / para trás / strafe | `rifle_walk`, `rifle_walk_back`, `rifle_strafe_left/right` | OK |
| Correr / sprint armado | `rifle_run`, `rifle_sprint` | OK |
| Agachado mirando | `rifle_crouch_aim` | OK |
| Trocar / sacar arma | — | **Lacuna** |

Fonte anterior (Quaternius, CC0) foi descartada: o personagem novo usa só clipes do Ara. Ver `docs/licencas.md` para a procedência de cada conjunto.
