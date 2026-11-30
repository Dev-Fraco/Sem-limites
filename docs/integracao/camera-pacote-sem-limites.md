# Câmera de ombro (pacote SEM LIMITES Camera) — integração

Integrado no treino com personagem (`CharacterTrainingScreen`). Código do pacote em
`core/src/main/java/com/semlimites/camera/` (cópia do ZIP, com as alterações listadas abaixo).

## O que entrou
- `ThirdPersonCameraController`, `CameraTuning`, `CameraAimProfile`, `CameraCollisionResolver`,
  `NoCameraCollisionResolver`, `AabbCameraCollisionResolver`, `CameraMath`, `CameraTouchInputProcessor` (do pacote).
- `ShoulderCameraRig` (ponte): traduz a convenção de eixos, perfis de mira, colisão com `Colliders`, recuo por tiro.
- A câmera antiga (`ThirdPersonRig`, `CameraCollision`) continua no repositório, sem uso na tela. Rollback: ver abaixo.

## Convenção de eixos
O pacote usa frente = −Z (yaw 0). O jogo usa frente = +Z (yaw 0). Conversão na ponte:
`yawJogo = 180 − yawPacote` (vale para frente e direita). Pitch tem o mesmo sinal nos dois (positivo = para baixo).
O corpo, o movimento (`GroundMovement`) e a mira (`AimCoordinator`) continuam no referencial do jogo.

## Perfis de mira
| Mira do jogo (`Sight`) | Perfil da câmera |
|---|---|
| sem ampliação | GENERAL |
| ponto vermelho, holográfica | RED_DOT |
| mira 2x | SCOPE_2X |
| mira 4x | SCOPE_4X |
| sniper | SNIPER |

O perfil só vale com MIRAR ligada; sem mira, GENERAL.

## Alterações em relação ao pacote (deliberadas)
1. **Olhar na direção de visão** (`ThirdPersonCameraController.update`): o pacote usava `lookAt(pivô + 8 m)`, o que
   desalinhava o centro da tela e a mira em ~2° (os tiros erravam; o roteiro de combate caiu de 10 para 0 acertos).
   Agora `camera.direction = viewDirection`. Corrigido: 10 acertos de novo.
2. **`setLook(yaw, pitch)` e `getArmLength()`** (acréscimos): aplicar a orientação corrigida pela mira e ler o braço
   após a colisão.
3. **Sem `CameraTouchInputProcessor`**: o arrasto continua vindo do `HudInput`, que já respeita os botões e já aceita
   arrastar com o botão ATIRAR (pedido anterior). Usar o processador do pacote duplicaria o arrasto e tiraria essa função.
4. **Sensibilidade**: a tela de Ajustes é a única fonte. O `AimController` converte o arrasto em graus (com sensibilidade
   por modo, X/Y ao atirar e suavização), e a ponte aplica o resultado. As sensibilidades do `CameraTuning`
   (`*Sensitivity`, `*DegreesPerPixel`) **não são usadas**.
5. **Recuo**: o coice da câmera vem do recuo do rifle por tiro (`RecoilSpec.verticalDeg/horizontalDeg`, deriva
   alternada). O recuo do corpo (`player.setRecoil`) não mudou. O `setKick` antigo foi removido (sem recuo duplo).
6. **Corpo**: a rotação do personagem continua no `GroundMovement`. Arrastar a tela e mirar sozinho **não** giram o
   corpo; só o analógico e o ato de atirar giram (atirando, o corpo vira para a mira).

## Parâmetros em uso (padrão do pacote)
| Parâmetro | Valor |
|---|---|
| Pivô (altura sobre os pés) | 2,80 m (também ao mirar e atirar) |
| Ombro (offset direito) | +0,42 m (mirando: 0,24 m, escalonado por mira) |
| Distância | 2,20 m (mirando: 1,80 m; 2x 1,67; 4x 1,58; sniper 1,52) |
| Distância mínima | 0,48 m |
| Pitch inicial / limites | 8° / −32° a +48° |
| FOV | 67° normal, 70° correndo; 58° ponto vermelho; 47° 2x; 36° 4x; 29° sniper |
| Suavização (giro / seguir / perfil / colisão / recuo) | 20 / 15 / 12 / 5 / 13 |
| Colisão | margem 0,25 m + raio 0,16 m |
| Balanço | 0,012 m caminhando, 0,022 m correndo (só na geral) |

Recuo por tiro (rifle): 1,6° para cima e 0,5° de deriva, alternando de lado.

## Validação feita
- `:core:test`: 241 testes, 0 falhas (inclui `ShoulderCameraRigTest` e `CameraMathTest` do pacote).
- Roteiro de câmera (desktop, Xvfb): sem exceções. Arrastar para cima olha para cima (pitch −28, no limite);
  para baixo, olha para baixo (pitch 44). Parado, a câmera gira sem girar o corpo.
- Roteiro de combate (desktop, Xvfb): sem exceções, 10 acertos (igual à linha de base).
- Capturas: parado (ombro à direita, personagem levemente à esquerda do centro) e mira 2x (retículo no alvo).

## Não validado
- **Android físico** (multitoque, desempenho): não testado.
- **Colisão em cantos, portas e tetos**: só paredes e um teste unitário. No roteiro, a câmera passa por cima de uma
  parede de 3 m quando o pitch está em +44° (geometria correta, sem obstrução; não é falha).
- **Pose ao agachar e deitar**: o pivô usa só a altura padrão (`targetHeight`), não a altura de cada postura.
- **APK**: não gerado com esta integração (sem commit autorizado).

## Rollback
Nada foi commitado. Para voltar à câmera antiga, restaure estes arquivos a partir do último commit:
- `game/src/main/java/com/semlimites/screens/CharacterTrainingScreen.java`
- `core/src/main/java/com/semlimites/camera/ThirdPersonCameraController.java` (e os demais do pacote, se quiser removê-los)
- `core/src/main/java/com/semlimites/camera/ShoulderCameraRig.java` (novo; pode apagar)
- testes: `core/src/test/java/com/semlimites/camera/ShoulderCameraRigTest.java` e `CameraMathTest.java` (novos)
- `desktop/src/main/java/com/semlimites/desktop/DesktopLauncher.java` (rótulos do roteiro)
