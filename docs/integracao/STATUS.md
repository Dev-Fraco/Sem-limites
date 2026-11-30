# Integração do personagem ao jogo: estado

## O que está no jogo (sala de treinamento)

- **Jogador:** o personagem humanoide real (Medium, 1024 px), na posição inicial (-2, -4). Controlado pelo analógico.
  Gira com a câmera. Colide com paredes e coberturas (o círculo de 0,35 m desliza pelas faces). Anda, corre
  (analógico no máximo), pula e faz strafe. Pés fixados ao chão em todos os estados, exceto no pulo.
- **Bot:** segunda instância do mesmo modelo, parado em pose de repouso, a 20 m. Invencível (vida infinita). Cada
  acerto mostra a região e o dano. Hitboxes por osso (cápsulas): cabeça, pescoço, tronco, braços e pernas.
- **Cenário e munição:** como antes (paredes, coberturas, 30/120, recarga). Tiro para na parede.
- **Fallback:** `-Dsemlimites.fallback=capsule` abre a sala antiga com a cápsula (TrainingScreen, no núcleo). Se o
  personagem não carregar, o jogo cai automaticamente nessa sala.

## Estados de animação (somente clipes aprovados)

| Estado | Clipe | Origem |
|---|---|---|
| IDLE_REST | pose estática de repouso (sem clipe): braços soltos, cotovelos levemente flexionados, calculada do esqueleto | procedural |
| WALK | walk | CMU documentado |
| RUN | run | CMU documentado |
| JUMP | jump (impulso, ar e aterrissagem) | CMU documentado |
| STRAFE_LEFT / STRAFE_RIGHT | strafe_left / strafe_right | CMU documentado |

Medidas no roteiro (software GL, Xvfb): altura máxima dos pés no pulo **0,43 m**; strafe a 1,6 m/s (velocidade
nominal do clipe); parado após soltar o analógico (estado IDLE_REST imediato).

## Diagnóstico dos materiais (36 no GLTF, 33 no libGDX)

- Causa: três pares de materiais com o **mesmo nome** (`Cargo pants`, `Tactical vest`, `Gunmetal`). O gdx-gltf usa o
  nome como id, e o libGDX guarda por id: a segunda cópia era descartada.
- Os pares são idênticos (mesmos fatores e texturas), então a aparência não mudou. Mesmo assim, era um erro.
- Correção: `tools/character/unique_material_names.py` renomeia só as repetições (`Cargo pants.001`). Aplicado em
  High, Medium e Low. Resultado: **libGDX 36 = GLTF 36** (verificado no check).

## Hitboxes

- Uma cápsula por segmento de osso (`SkeletonLayout`). Posições reais do rig (pose T, rig.json).
- O tronco termina em 80% do osso do peito, para não cobrir o pescoço. Pescoço e cabeça começam mais alto.
- Região pelo osso, não pela altura: testes para cabeça (1,85 m), pescoço (1,72 m), tronco (1,49 m, não é cabeça),
  braços, pernas e parede no caminho (`SkeletonLayoutTest`).

## Mira

- `AimAssist` e `AimTuning` não foram alterados. A ligação está em `AimAssistLink` (mesmo pacote, para acessar a
  classe package-private), **desligada** (`enabled = false`). Nada chama o sistema de mira ainda.

## Pendente (não feito)

- **Rifle em low ready por IK**: implementado (IK de dois ossos nos dois braços, pega ancorada ao ombro, dedos
  procedurais). Limites e medições em `docs/integracao/pega-fuzil.md`. Pendências reais: inclinação do cano ~23° pelo
  alcance do braço esquerdo; deformação de ombro e tronco pelos pesos do modelo.
- **Câmera**: problemas de controle registrados para a próxima etapa (não alterados nesta etapa).
- **Idle com animação**: não há clipe aprovado de parado. Por isso o estado usa pose estática.
- **Reação a impacto**: o clipe `hit` tem origem não documentada. O bot mostra só o feedback de dano (texto).
- **Android**: APK ainda não testado num aparelho. O CI compila; o desempenho no celular não foi medido.
- **Desempenho**: medidas só com software GL (llvmpipe). Não representam o celular.
- **Descarte da GPU**: o modelo e os clipes são descartados ao sair do jogo (`CharacterAssets.dispose`). As
  cenas de sala e as instâncias não têm descarte individual testado.
