# SEM LIMITES – BATTLE ROYALE

Jogo Android em libGDX (Java). Este diretório é o projeto inteiro e foi pensado para virar um repositório próprio.

## Estado atual (honesto)

Jogável no computador (desktop/Xvfb): lobby (TREINAMENTO funciona), sala de treinamento com colisão de
paredes, câmera que não atravessa paredes, hitboxes por região, bot que nunca morre e placar de acertos.
**O personagem definitivo ainda NÃO foi aprovado.** O bot e os obstáculos são geometria temporária.

| Área | Situação |
|---|---|
| Personagem | **Gerado com Ara 3D Gen** (`assets/characters/sem-limites-operador/v2/`): humano completo, 66 ossos Mixamo, dedos, `WeaponR`, roupas táticas, sem óculos. Versões High, Medium (1024 px, principal para Android) e Low. Clipes só com origem CMU documentada (walk, run, jump, strafe, etc.). Análise visual e trade-offs em `docs/personagem.md`. |
| Importação | Pronta: `tools/character/glb_inspect.py` (estrutura) e `tools/character/preview/` (análise visual, com Chromium). Testada com GLB sintético e com os GLB do Khronos. |
| Animações | Clipes do Ara: parado, andar, correr, agachar, pular, reação, e rifle (mirar, tiro, recarga, andar mirando, strafe, correr, sprint). **Lacunas**: deitado em loop, agachar andando desarmado, troca de arma. Ver `docs/animacoes.md`. |
| Integração libGDX | **Pendente.** O libGDX precisa de `gdx-gltf` (JitPack), que não é acessível nesta sessão. Contrato de dados (ossos, clipes) testado em Java. O bot ainda é a cápsula temporária. |
| Hitboxes | Regiões por volume (cabeça, tronco, braços, pernas), decididas pelo raio. Layout ainda temporário; a cabeça começa em 1,52 m. Ver `core/.../combat/HitboxSet.java`. |
| Câmera | Prevenção de clipping: raio do pivô até a câmera, folga de 0,25 m, aproximação imediata e retorno suave. Testada com paredes em várias distâncias. |
| Movimento | Círculo contra caixas (desliza na parede, sem atravessar em passos grandes). Testado. |
| Tiros | Parede antes do alvo impede o acerto. Testado. |
| Mira (decisão 4) | `AimAssist` e `AimTuning` idênticos ao arquivo autorizado (só a linha `package`). **Não ligados** ao jogo. Nenhuma segunda mira. |
| Android e APK (decisão 3/7) | Workflow na raiz (`.github/workflows/android-apk.yml`) usa o SDK do runner. Ver seção "APK" abaixo. |
| Lobby | Só TREINAMENTO funciona; demais botões aparecem como "em breve". |
| Entrada mobile | Joystick e botões FOGO/RECARREGAR funcionam com mouse no desktop. **Toque no Android não testado.** |

## Como rodar

```
./gradlew :core:test                       # testes (mira, bot, arma, câmera, joystick, animação)
./gradlew :desktop:run                     # abre o jogo no computador
```

Teste de fumaça (sem interação, fecha sozinho e grava captura):

```
JAVA_OPTS="-Dsmoke.seconds=5 -Dsmoke.shot=/caminho/lobby.png -Dsmoke.screen=lobby" \
  ./gradlew :desktop:installDist && desktop/build/install/desktop/bin/desktop
JAVA_OPTS="-Dsmoke.seconds=5 -Dsmoke.screen=training" desktop/build/install/desktop/bin/desktop
```

No modo `training`, o jogo dá 4 tiros automáticos e imprime o placar (`SMOKE tiro N: acertos=...`).

## APK

Execução #5 da CI (commit `e46dbc6`): **sucesso**, com o artefato `sem-limites-debug-apk`. O artefato não pôde ser baixado daqui (o host de armazenamento do GitHub é bloqueado pelo proxy desta sessão); baixe em https://github.com/Dev-Fraco/Sem-limites/actions/runs/46342278591.

O APK sai do GitHub Actions (`.github/workflows/android-apk.yml`), no artefato `sem-limites-debug-apk`.
O primeiro run falhou ao instalar o SDK (a action `setup-android` tentava `sdkmanager tools`); a correção
usa o SDK do runner. O módulo Android ainda não foi compilado com sucesso.

## Verificações feitas

- `:core:test`: 45 testes JUnit (incluindo a suíte de 38 checagens da mira, o contrato do rig e os clipes). Todos passam.
- `python3 -m unittest discover -s tools/character/tests`: inspetor, mapa de ossos e fixture. Todos passam.
- Desktop sob Xvfb: lobby e sala de treinamento abrem, desenham e fecham com código 0.
- Tiro automático na sala: 4 de 4 acertos registrados como TORSO (ponto de mira a 1,5 m, sem cabeça por engano); bot continua vivo.
- Clique real (AWT Robot no Xvfb): lobby → TREINAMENTO → sala → VOLTAR → lobby; as capturas bateram byte a byte com as do lobby e da sala.

Achado: o ponto de mira central cai a 1,5 m de altura, e a cápsula temporária conta isso como **cabeça** (×2).
Com o personagem real, as regiões de dano serão recalculadas pelo esqueleto.

## Decisões de projeto

- O código do jogo antigo não foi usado. Exceção: `AimAssist.java` e `AimTuning.java`, idênticos aos enviados, exceto pela linha `package`.
- `AimAssistTests.java` foi adaptado: o Grupo 10 (que dependia de `AimController`, do jogo antigo) foi removido, e `main` virou `runAll()` para o JUnit.
- Acesso: o proxy bloqueia sites de assets (vinish.dev, itch.io, sketchfab, mixamo). O GitHub e o npm funcionam.
- Fonte padrão do libGDX: só ASCII. Por isso os rótulos estão sem acentos (ex.: INVENTARIO, CONFIGURACOES). Trocar por FreeType quando houver fonte aprovada.

## Dependências

| Dependência | Versão | Uso | Licença |
|---|---|---|---|
| gdx, gdx-backend-lwjgl3, gdx-backend-android | 1.13.1 | Engine | Apache 2.0 |
| junit-jupiter | 5.10.2 | Testes | EPL 2.0 |
| Android Gradle Plugin | 8.5.2 | Build Android | Apache 2.0 |

## O que falta (ordem sugerida)

1. **Personagem:** enviar os arquivos do pacote Vinish (ou liberar `vinish.dev`), ou indicar outro personagem com rosto, cabelo, roupa e textura. A análise visual decide.
2. Retargeting das animações para o personagem aprovado e ligação da máquina de estados aos clipes.
3. Animações que faltam: deitar, queda, fuzil (mira, tiro, recarga, troca).
4. Hitboxes por osso, no personagem real.
5. Ligar a mira fornecida (`AimAssist`) à câmera e aos alvos.
6. Verificar o APK no GitHub Actions e instalar num aparelho ou emulador (toque Android).
