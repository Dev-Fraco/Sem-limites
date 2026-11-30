# Animações

Fonte: Ara 3D Gen. Só os clipes com origem CMU documentada no LICENSE.txt do exportador estão no repositório (`assets/characters/sem-limites-operador/clips/`). A lista completa, com status de cada um dos 261 clipes, está em `docs/licencas-animacoes.md`.

## Usadas pelo jogo hoje (procedência CMU)

| Estado do jogo | Clipe | Status |
|---|---|---|
| Andar | `walk` | OK |
| Correr | `run` | OK |
| Pular | `jump` (inclui aterrissagem) | OK |
| Strafe | `strafe_left`, `strafe_right` | Disponível, ainda não ligado ao estado |
| Caminhada lenta | `walk_slouch` | Disponível |

## Lacunas (sem clipe com origem documentada)

- **Parado (idle)**: nenhum clipe documentado. O personagem fica sem animação parada até haver uma fonte.
- **Agachado**, **agachado andando**: sem clipe documentado.
- **Queda**, **aterrissagem separada**, **reação a acerto**: sem clipe documentado.
- **Deitado**: sem clipe documentado.
- **Todo o rifle** (low ready, mirar, tiro, recarga, andar mirando, strafe armado, sprint): **origem não documentada**. Não entram no repositório nem no jogo. Ver a pergunta ao autor em `docs/pergunta-autor-ara.md`.

## Consequência para os testes

Os testes de rifle, de recarga e da máquina de estados completa dependem de clipes que hoje estão bloqueados. Eles não podem ser validados com a licença atual.

## Outras opções

- Criar uma animação própria a partir do rig, por cinemática inversa, sem usar nenhum clipe de origem desconhecida. É trabalho novo e autoral, mas precisa ser feito e validado.
- Esperar a resposta do autor do Ara sobre a origem dos clipes.
