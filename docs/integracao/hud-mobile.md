# HUD mobile: 16 controles funcionais

Branch `feat/hud-mobile-buttons`, a partir de `feat/camera-third-person-controls` (54ca7a0).

Os 16 PNGs do pacote enviado estão em `assets/runtime/hud/` (nomes originais, conferidos por md5). Cada um é um
recurso próprio, carregado como textura independente (sem atlas, sem texto sobre o botão). Cada controle está ligado
ao sistema real do jogo, ou está desativado com o motivo declarado. Nada aparece como funcional sem fazer a ação.

## 1. Assets

- 16 arquivos PNG RGBA, 512 × 512, bordas com alfa zero (transparência externa preservada). A face central é
  semitransparente, como o LEIA-ME do pacote descreve.
- Excluídos pelo próprio pacote: TROCAR ARMA e MAPA. O botão TROCA RÁPIDA (`09_troca_rapida.png`) é o controle
  de alternar entre a arma atual e a anterior, e está incluído.
- Carregados com mipmap e filtro linear (texturas de potência de dois, 512 px).

## 2. Layout responsivo

`HudLayout` (core): posição em círculos a partir da altura da tela (`u = altura / 720`, limitado entre 0,8 e 1,6),
ancorada às bordas. O trio de coleta fica na base, entre o correr e a troca rápida, quando a tela é larga o
bastante; em telas estreitas sobe para o centro.

Verificado em nove resoluções (teste `nenhumDoisControlesSeSobrepoem` e captura real):

| Tela | Captura |
|---|---|
| 1280 × 720 | `hud-00-tudo.png` |
| 2340 × 1080 (celular largo) | `resp2-2340/hud-00-tudo.png` |
| 1024 × 768 (4:3) | `resp-1024x768/hud-00-tudo.png` |
| 960 × 540 (pequena) | `resp-960x540/hud-00-tudo.png` |

Em 1024 × 768 e 960 × 540 o trio de coleta fica no centro, sobre o personagem (limitação, seção 7).

## 3. Os 16 controles

Estado: **funcional** = ação real verificada no roteiro; **desativado** = visível, sem efeito, com a dependência.

| # | Controle | Estado | Ação real | Evidência (roteiro `H..`) |
|---|---|---|---|---|
| 01 | Joystick | funcional | movimento relativo à câmera, intensidade pela distância do centro, sinais corretos | H21: analógico cheio para frente → WALK |
| 02 | Correr | funcional | segurar: corrida (RUN) só em pé e sem mirar | H27 (com mirar: WALK), H28 (soltou mirar: RUN) |
| 03 | Pular | funcional | pulo real; não vale agachado, deitado, no ar ou durante a cura | H39: JUMP |
| 04 | Agachar | funcional (estado) | alterna agachado: velocidade × 0,5 e altura dos olhos 1,0 m | H32: `postura=CROUCH` |
| 05 | Deitar | funcional (estado + pose) | alterna deitado: pose de bruços (raiz girada), sem movimento, olhos a 0,45 m | H33: `postura=PRONE`; captura `hud-08b-deitado-lado.png` |
| 06 | Atirar | funcional | segurar: tiro automático pela cadência; sem munição ou curando, não atira | H22–H28: pente 30 → 0, parou no zero |
| 07 | Mirar | funcional | segurar: campo de visão 67° → 45°; bloqueia correr | H25–H26: `fov=47.5` → `45.00`; H29: volta a 67 |
| 08 | Recarregar | funcional | recarga real (2 s), munição da reserva; não recarrega com pente cheio | H35–H36: pente 0 → 30, reserva 210 → 180 |
| 09 | Troca rápida | **desativado** | sem efeito | H37: nada muda |
| 10 | Parede de proteção | funcional | parede axis-aligned à frente do corpo, com colisão real; limite de 4 na sala e de 2 no inventário | H14: `paredes_na_sala=1`; `hud-03-parede.png` |
| 11 | Granada | funcional | segurar para carregar (1,2 s), soltar para arremessar na direção da câmera; física, colisão, fusível de 2,5 s e dano em área com linha de visão | H16–H20: granadas 3 → 2; `GRANADA explosao … dano_bot=91.10` |
| 12 | Kit médico | funcional | cura 50 em 4 s, consome o kit ao começar; não inicia com vida cheia, sem kit ou recarregando | H07–H09: vida 60 → 62 → 87 → 100; H10: kits 2 (sem efeito) |
| 13 | Mochila | funcional (painel) | abre o painel com armas, munição, kits, granadas, paredes; USAR KIT e FECHAR | H11–H13; `hud-02-mochila.png` |
| 14 | Pegar caixa | funcional | leva tudo que coube no inventário; o que não coube fica na caixa | H02: kits 0 → 2, granadas 0 → 1, munição 120 → 180 |
| 15 | Pegar arma | **desativado** | sem arma no alcance (não há segunda arma no projeto) | H38: nada muda |
| 16 | Pegar munição | funcional | leva só a munição (limite de reserva 240) | H04: reserva 180 → 210, kits intactos |

Analógico e câmera: arrastar na metade direita (fora dos controles) gira a câmera; um dedo solto só libera o próprio
papel. Ver seção 4.

## 4. Multitoque

`HudInput` (core) dá a cada dedo um único papel: analógico, câmera, um controle ou VOLTAR. Um controle ocupado ignora
o segundo dedo. Um controle TAP vale uma vez por pressão. Painel aberto solta os controles e desvia os toques.

Testes unitários (`HudInputTest`, 11 casos), incluindo o cenário pedido: analógico (dedo 1), atirar (dedo 2),
correr (dedo 3), mirar (dedo 4), câmera (dedo 5). Soltar o dedo 2 libera só o tiro; soltar o dedo 1 zera o
analógico e mantém a câmera.

Roteiro de toques (`-Dsmoke.hud=true`), pelo mesmo `HudInput` do jogo, com coordenadas de tela: analógico cheio para
frente (dedo 11) + atirar (dedo 12) + câmera (dedo 15) + mirar (dedo 13) + correr (dedo 14). O pente cai de 30
para 0 enquanto a câmera gira, o FOV fecha para 45 com mirar, correr fica bloqueado enquanto mira e ativa ao soltar.

## 5. Estados visuais

NORMAL; PRESSED (dedo sobre o controle ou estado ativo: escala 0,93 e tom mais escuro); DISABLED (sem item ou ação
não permitida, 40% de opacidade); BUSY (recarga, cura, carga da granada: pulso de transparência). O PNG não é
distorcido: só escala e transparência mudam.

Capturas de estado: `hud-05-atirar.png` (PRESSED), `hud-10-granada-carregando.png` (BUSY), `hud-02-mochila.png`
(painel), `hud-07-agachado.png`, `hud-08-deitado.png`, `hud-09-final.png`.

## 6. Testes

- Core: 148 de 148 (100 dos trabalhos anteriores, da base e da câmera, e 48 novos: layout em 9 resoluções,
  roteador de multitoque, cura, inventário, granada, paredes, loot, postura, mira).
- Roteiro do HUD: 43 registros, 0 exceções, nos tamanhos 1280 × 720, 2340 × 1080, 1024 × 768 e 960 × 540.
- Regressão: roteiro de câmera (60 passos, 0 exceções) e smoke original da sala (4 acertos, como no baseline).

## 7. Limitações e dependências (declaradas, não escondidas)

1. **Troca rápida e pegar arma estão desativados.** O projeto tem um único modelo de fuzil. Criar uma segunda arma
   com o mesmo modelo seria um segundo sistema falso; a especificação proíbe. Dependência: um segundo modelo de arma
   e o `WeaponSpec` correspondente.
2. **Agachar não tem animação.** Não há clipe de agachar com origem documentada (`AnimationClips`). O estado é real
   (velocidade e altura da câmera), mas o modelo fica em pé. Não há colisão de altura: o agachado não estreita a
   passagem.
3. **Deitar não tem animação de rastejo.** A pose de bruços é procedural (raiz girada), e o personagem não anda
   deitado. A cápsula de colisão continua no chão; o corpo deitado tem 1,6 m à frente e pode atravessar objetos
   visualmente.
4. **Mira sem óptica.** O projeto não tem mira óptica. Mirar fecha o campo de visão e bloqueia correr; a mira de
   disparo continua sendo o centro da câmera. AimAssist e AimTuning não foram alterados.
5. **Arma automática, sem modos.** O rifle dispara enquanto o dedo estiver pressionado (cadência de 0,1 s). Não há
   seletor de modo de disparo.
6. **Recarga sem cancelamento.** Não há cancelamento seguro no sistema atual; o botão fica BUSY até terminar.
7. **Granada sem animação de lançamento.** A física e o dano são reais; o arremesso não tem animação de braço.
8. **Mochila só usa kit.** Granadas e paredes são usadas pelos próprios botões. Não há descarte nem troca de slots.
9. **Coleta de caixa vazia.** A caixa esvaziada continua com colisão (a visual some).
10. **Trio de coleta no centro em telas estreitas.** Em 1024 × 768 e 960 × 540 a linha de coleta sobe ao centro e
    fica sobre o personagem, por falta de espaço na base.
11. **Não testado em aparelho.** O roteiro roda no desktop com os toques pelo roteador do jogo. Não há dispositivo
    físico neste ambiente; a resposta no toque real precisa ser conferida em aparelho.
12. **Iluminação das peças de cenário.** As paredes, coberturas e caixas usam material PBR com metallic zero e uma
    luz de preenchimento. Antes, apareciam pretas (problema que já existia no baseline).

## 8. Arquivos principais

- `core/…/hud/`: `ButtonId`, `HudLayout`, `HudInput` (roteador de toque).
- `core/…/player/`: `Inventory`, `PlayerVitals` (cura), `Posture`.
- `core/…/combat/Grenade`, `core/…/world/DeployedWalls`, `core/…/loot/LootBox`, `core/…/camera/AimZoom`.
- `game/…/hud/MobileHud`: desenho dos PNGs e estados visuais.
- `game/…/screens/CharacterTrainingScreen`: integração das ações.
- `character/…/CharacterRig`: pose de bruços (`setLying`), desligada por padrão.
- `desktop/…/DesktopLauncher`: roteiros `smoke.hud`, `smoke.camera`, `smoke.width/height`.
