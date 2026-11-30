package com.semlimites.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.semlimites.SemLimitesGame;
import com.semlimites.hud.ButtonId;
import com.semlimites.screens.CharacterTrainingScreen;

/**
 * Execução no computador. Sem propriedades: abre o jogo normalmente.
 *
 * Teste de fumaça (roteiro automático, para validação com Xvfb): {@code -Dsmoke.seconds=N -Dsmoke.dir=<pasta>}.
 * Entra direto na sala de treinamento e executa: parado, caminhada, corrida, pulo, strafe, tiros no bot.
 * Grava capturas em PNG (dentro do libGDX) e imprime o estado a cada passo ({@code SMOKE ...}).
 *
 * Roteiro de câmera: {@code -Dsmoke.camera=true}. Arrasta a câmera pelo mesmo caminho do toque, com e sem o botão
 * CORRER, anda com o analógico, pula, e encosta a câmera em uma parede. Imprime {@code CAMERA ...} a cada passo.
 */
public final class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("SEM LIMITES - BATTLE ROYALE");
        // tamanho da janela para o teste de responsividade do HUD (padrão 1280x720)
        int winW = Integer.getInteger("smoke.width", 1280), winH = Integer.getInteger("smoke.height", 720);
        config.setWindowedMode(winW, winH);
        config.useVsync(true);
        config.setForegroundFPS(60);

        String smoke = System.getProperty("smoke.seconds");
        final float smokeSeconds = smoke == null ? -1f : Float.parseFloat(smoke);
        final String dir = System.getProperty("smoke.dir", "smoke");
        new java.io.File(dir).mkdirs();

        SemLimitesGame game = new SemLimitesGame() {
            private float t;
            private int step;

            @Override
            public void create() {
                super.create();
                if (smokeSeconds > 0f) showTraining();
            }

            @Override
            public void render() {
                super.render();
                if (smokeSeconds <= 0f) return;
                Screen s = getScreen();
                if (!(s instanceof CharacterTrainingScreen)) return;
                CharacterTrainingScreen tr = (CharacterTrainingScreen) s;
                t += Gdx.graphics.getDeltaTime();
                if (poseScript) runPoseScript(tr);
                else if (animScript) runAnimScript(tr);
                else if (combatScript) runCombatScript(tr);
                else if (hudScript) runHudScript(tr); else if (cameraScript) runCameraScript(tr); else runScript(tr);
                if (poseScript ? poseDone : animScript ? animDone : (hudScript || combatScript) ? hudDone : cameraScript ? camDone : t >= smokeSeconds) Gdx.app.exit();
            }

            private final boolean cameraScript = "true".equals(System.getProperty("smoke.camera"));
            private final boolean hudScript = "true".equals(System.getProperty("smoke.hud"));
            private final boolean poseScript = "true".equals(System.getProperty("smoke.pose"));
            private final boolean combatScript = "true".equals(System.getProperty("smoke.combat"));
            private boolean poseDone;
            /** Roteiro de animação: corre (captura), pula (captura), agacha (captura). */
            private final boolean animScript = "true".equals(System.getProperty("smoke.anim"));
            private boolean animDone, animBuilt;
            private final java.util.ArrayDeque<Object[]> animActs = new java.util.ArrayDeque<>();
            private double animDue = -1;

            private void animAct(float delay, Runnable r) {
                animActs.add(new Object[]{delay, r});
            }

            private void runAnimScript(CharacterTrainingScreen tr) {
                if (!animBuilt) {
                    animBuilt = true;
                    String d = dir;
                    animAct(0.5f, () -> tr.smokeJoystick(0f, 0f));
                    animAct(0.3f, () -> { tr.smokeJoystick(0f, 1f); tr.smokePress(com.semlimites.hud.ButtonId.RUN); });
                    animAct(2.0f, () -> { tr.capture(d + "/anim-1-correr.png"); System.out.println("ANIM correr " + tr.status()); });
                    animAct(0.2f, () -> { tr.smokePress(com.semlimites.hud.ButtonId.RUN); tr.smokeJoystick(0f, 0f); });
                    animAct(1.5f, () -> { });
                    // vista de lado (perfil direito do personagem, que está em x = -2, z = 5,7)
                    animAct(0.3f, () -> tr.smokeViewFrom(0.6f, 1.2f, 5.7f, -2f, 1.0f, 5.7f));
                    animAct(0.05f, () -> tr.smokeJump());
                    animAct(0.22f, () -> { tr.capture(d + "/anim-2-pulo-lado.png"); System.out.println("ANIM pulo lado " + tr.status()); });
                    animAct(1.5f, () -> { });
                    animAct(0.05f, () -> tr.smokePress(com.semlimites.hud.ButtonId.CROUCH));
                    animAct(1.0f, () -> { tr.capture(d + "/anim-3-agachado-lado.png"); System.out.println("ANIM agachado lado " + tr.status()); tr.smokeViewReset(); animDone = true; });
                }
                if (animActs.isEmpty()) return;
                if (animDue < 0) animDue = t + (Float) animActs.peek()[0];
                if (t >= animDue) {
                    Object[] a = animActs.poll();
                    ((Runnable) a[1]).run();
                    animDue = -1;
                }
            }
            private int poseStep;
            private float poseT;

            /**
             * Inspeção de pose: jogador parado mirando (postura de ombro), vista de costas (câmera normal) e vistas livres
             * de frente, de lado e de três quartos. Não altera o jogo: só posiciona a câmera de teste.
             */
            private void runPoseScript(CharacterTrainingScreen tr) {
                poseT += Gdx.graphics.getDeltaTime();
                switch (poseStep) {
                    case 0:
                        tr.smokeRealInput();
                        tr.smokePlace(0f, -6f, 0f);
                        tr.smokeHold(com.semlimites.hud.ButtonId.AIM, true);
                        poseStep++; poseT = 0f;
                        break;
                    case 1:
                        if (poseT >= 2.0f) { tr.capture(dir + "/pose-1-costas.png"); hudLogPose(tr, "costas"); poseStep++; poseT = 0f; }
                        break;
                    case 2:
                        tr.smokeViewFrom(0f, 1.45f, -2.6f, 0f, 1.35f, -6f);
                        if (poseT >= 0.3f) { tr.capture(dir + "/pose-2-frente.png"); hudLogPose(tr, "frente"); poseStep++; poseT = 0f; }
                        break;
                    case 3:
                        tr.smokeViewFrom(-2.6f, 1.45f, -6f, 0f, 1.35f, -6f);
                        if (poseT >= 0.3f) { tr.capture(dir + "/pose-3-lado-direito.png"); hudLogPose(tr, "lado direito"); poseStep++; poseT = 0f; }
                        break;
                    case 4:
                        tr.smokeViewFrom(-2.0f, 1.7f, -2.4f, 0f, 1.35f, -6f);
                        if (poseT >= 0.3f) { tr.capture(dir + "/pose-4-tres-quartos.png"); hudLogPose(tr, "tres quartos"); poseStep++; poseT = 0f; }
                        break;
                    case 5:
                        tr.smokeViewReset();
                        tr.smokeHold(com.semlimites.hud.ButtonId.AIM, false);
                        poseDone = true;
                        break;
                    default:
                        break;
                }
            }

            private void hudLogPose(CharacterTrainingScreen tr, String vista) {
                System.out.println("POSE " + vista + ": " + tr.status());
            }

            private boolean hudDone;
            private CharacterTrainingScreen hudTr;
            private final java.util.ArrayDeque<Object[]> hudActs = new java.util.ArrayDeque<>();
            private double hudDue = -1;

            /** Agenda uma ação do roteiro do HUD, {@code delay} segundos depois da anterior. */
            private void act(float delay, Runnable r) {
                hudActs.add(new Object[]{delay, r});
            }

            private void tapAt(com.semlimites.hud.ButtonId id, int ptr) {
                float[] p = hudTr.smokeSpot(id);
                hudTr.smokeTouchDown(ptr, (int) p[0], (int) p[1]);
                hudTr.smokeTouchUp(ptr, (int) p[0], (int) p[1]);
            }

            private void pressAt(com.semlimites.hud.ButtonId id, int ptr) {
                float[] p = hudTr.smokeSpot(id);
                hudTr.smokeTouchDown(ptr, (int) p[0], (int) p[1]);
            }

            private void releaseAt(com.semlimites.hud.ButtonId id, int ptr) {
                float[] p = hudTr.smokeSpot(id);
                hudTr.smokeTouchUp(ptr, (int) p[0], (int) p[1]);
            }

            private void hudLog(String what) {
                System.out.println("HUD t=" + String.format(java.util.Locale.ROOT, "%.1f", t) + " " + what + ": " + hudTr.status());
            }

            /** Registra o estado depois de um quadro (o toque é aplicado no quadro seguinte) e, se pedido, captura. */
            private void hudLogLater(String msg, String capturePath) {
                hudActs.addFirst(new Object[]{0.2f, (Runnable) () -> {
                    hudLog(msg);
                    if (capturePath != null) hudTr.capture(capturePath);
                }});
            }

            private void hudBuild(CharacterTrainingScreen tr) {
                hudTr = tr;
                String d = dir;
                ButtonId PICK_BOX = ButtonId.PICK_BOX, PICK_AMMO = ButtonId.PICK_AMMO, MEDKIT = ButtonId.MEDKIT,
                        BACKPACK = ButtonId.BACKPACK, WALL = ButtonId.WALL, GRENADE = ButtonId.GRENADE,
                        JUMP = ButtonId.JUMP, FIRE = ButtonId.FIRE, AIM = ButtonId.AIM, RUN = ButtonId.RUN,
                        CROUCH = ButtonId.CROUCH, PRONE = ButtonId.PRONE, RELOAD = ButtonId.RELOAD,
                        SWAP = ButtonId.SWAP, PICK_WEAPON = ButtonId.PICK_WEAPON;
                act(1.0f, () -> { hudLog("H00 HUD inteiro, 16 controles na tela"); tr.capture(d + "/hud-00-tudo.png"); });
                // 1. coleta: caixa A (tudo), caixa B (só munição), caixa B (o resto)
                act(0.3f, () -> { tr.smokePlace(-12f, -8.5f, 0f); hudLog("H01 ao lado da caixa A"); });
                act(0.3f, () -> { tapAt(PICK_BOX, 1); hudLogLater("H02 PEGAR CAIXA (caixa A): leva tudo que coube", null); });
                act(0.3f, () -> { tr.smokePlace(12f, -4.5f, 0f); hudLog("H03 ao lado da caixa B"); });
                act(0.3f, () -> { tapAt(PICK_AMMO, 1); hudLogLater("H04 PEGAR MUNICAO (caixa B): so a municao", null); });
                act(0.3f, () -> { tapAt(PICK_BOX, 1); hudLogLater("H05 PEGAR CAIXA (caixa B): o que sobrou", null); });
                // 2. cura: vida 60, kit leva 4 s; tentar com a vida cheia não deve iniciar
                act(0.3f, () -> { tr.smokePlace(-2f, -4f, 0f); tr.smokeDamage(40f); hudLog("H06 vida 60, de volta ao centro"); });
                act(0.3f, () -> { tapAt(MEDKIT, 2); hudLogLater("H07 KIT MEDICO: cura inicia", null); });
                act(2.0f, () -> hudLog("H08 cura: metade do tempo (+25)"));
                act(2.5f, () -> hudLog("H09 cura: deve ter terminado (4 s, vida 100)"));
                act(0.3f, () -> { tapAt(MEDKIT, 2); hudLogLater("H10 KIT com vida cheia: nao deve iniciar", null); });
                // 3. mochila: usar kit com vida cheia não tem efeito; fechar
                act(0.3f, () -> { tapAt(BACKPACK, 3); hudLogLater("H11 MOCHILA aberta", d + "/hud-02-mochila.png"); });
                act(0.5f, () -> { float[] k = tr.smokePanelCenter(true); tr.smokeTouchDown(4, (int) k[0], (int) k[1]); tr.smokeTouchUp(4, (int) k[0], (int) k[1]); hudLogLater("H12 USAR KIT no painel (vida cheia): sem efeito", null); });
                act(0.3f, () -> { float[] c = tr.smokePanelCenter(false); tr.smokeTouchDown(5, (int) c[0], (int) c[1]); tr.smokeTouchUp(5, (int) c[0], (int) c[1]); hudLogLater("H13 FECHAR painel", null); });
                // 4. parede à frente do corpo
                act(0.3f, () -> { tapAt(WALL, 6); hudLogLater("H14 PAREDE de protecao implantada", d + "/hud-03-parede.png"); });
                // 5. granada: perto do bot, mirando no tronco, carga total
                act(0.3f, () -> { tr.smokePlace(0f, 12f, 0f); tr.smokeAimAtBot(); hudLog("H15 perto do bot, mirando no tronco"); });
                act(0.3f, () -> { pressAt(GRENADE, 7); hudLogLater("H16 GRANADA: segurando (carga)", null); });
                act(0.6f, () -> hudLogLater("H17 granada carregando (botao BUSY)", d + "/hud-10-granada-carregando.png"));
                act(0.6f, () -> { releaseAt(GRENADE, 7); hudLogLater("H18 granada arremessada com carga total", null); });
                act(0.3f, () -> hudLog("H19 granada em voo"));
                act(3.5f, () -> hudLog("H20 apos a explosao (fusivel 2,5 s)"));
                // 6. multitoque: analógico cheio para a frente (dedo 11), atirar (12), câmera (15), mirar (13), correr (14)
                act(0.3f, () -> { float[] j = tr.smokeSpot(ButtonId.JOYSTICK); tr.smokeTouchDown(11, (int) j[0], (int) j[1] - 120); hudLogLater("H21 analogico para frente, cheio (dedo 11)", null); });
                act(0.2f, () -> { pressAt(FIRE, 12); hudLogLater("H22 ATIRAR (dedo 12) com analogico", null); });
                act(0.2f, () -> { tr.smokeTouchDown(15, 800, 300); hudLog("H23 dedo 15 arrasta a camera"); });
                act(0.2f, () -> tr.smokeTouchDragged(15, 840, 300));
                act(0.2f, () -> tr.smokeTouchDragged(15, 880, 300));
                act(0.3f, () -> hudLogLater("H24 atirando (RUN e aim soltos), camera girando", d + "/hud-05-atirar.png"));
                act(0.3f, () -> { pressAt(AIM, 13); hudLogLater("H25 MIRAR (dedo 13)", null); });
                act(0.5f, () -> hudLogLater("H26 mirando: fov deve fechar para 45", d + "/hud-06-mirar.png"));
                act(0.5f, () -> { tr.smokeCameraYaw(90f); });
                act(0.6f, () -> { tr.capture(d + "/hud-06b-mirar-lado.png"); hudLog("H26b postura de ombro vista de lado (so a camera girou)"); tr.smokeCameraYaw(0f); });
                act(0.2f, () -> { pressAt(RUN, 14); hudLogLater("H27 CORRER (dedo 14) com MIRAR: a corrida nao entra (estado WALK)", null); });
                act(0.5f, () -> { releaseAt(AIM, 13); hudLogLater("H28 soltou MIRAR: CORRER ativa (estado RUN)", null); });
                act(0.3f, () -> { releaseAt(FIRE, 12); hudLogLater("H29 soltou ATIRAR: o analogico continua", null); });
                act(0.3f, () -> { tr.smokeTouchUp(15, 880, 300); releaseAt(RUN, 14); hudLogLater("H30 soltou CORRER e a camera", null); });
                act(0.2f, () -> { float[] j = tr.smokeSpot(ButtonId.JOYSTICK); tr.smokeTouchUp(11, (int) j[0], (int) j[1] - 120); hudLogLater("H31 soltou o analogico", null); });
                // 7. postura: agachar, deitar, levantar
                act(0.3f, () -> { tapAt(CROUCH, 16); hudLogLater("H32 AGACHAR", d + "/hud-07-agachado.png"); });
                act(0.3f, () -> { tapAt(PRONE, 16); hudLogLater("H33 DEITAR (de agachado para deitado)", d + "/hud-08-deitado.png"); });
                act(0.6f, () -> { tr.smokeCameraYaw(90f); });
                act(0.5f, () -> { tr.capture(d + "/hud-08b-deitado-lado.png"); hudLog("H33b deitado visto de lado (so a camera girou)"); tr.smokeCameraYaw(0f); });
                act(0.3f, () -> { tapAt(PRONE, 16); hudLogLater("H34 DEITAR de novo: em pe", null); });
                // 8. recarga, troca e coleta de arma (sem efeito), pulo
                act(0.3f, () -> { tapAt(RELOAD, 17); hudLogLater("H35 RECARREGAR", null); });
                act(2.3f, () -> hudLog("H36 apos o tempo de recarga (pente cheio)"));
                act(0.3f, () -> { tapAt(SWAP, 18); hudLogLater("H37 TROCA RAPIDA (desativada: sem segunda arma)", null); });
                act(0.3f, () -> { tapAt(PICK_WEAPON, 18); hudLogLater("H38 PEGAR ARMA (desativado: sem arma no alcance)", null); });
                act(0.3f, () -> { tapAt(JUMP, 19); hudLogLater("H39 PULAR", null); });
                act(0.6f, () -> hudLog("H40 apos o pulo"));
                act(2.0f, () -> { tr.capture(d + "/hud-09-final.png"); hudLog("H41 final, 16 controles"); hudDone = true; });
            }

            /**
             * Roteiro de combate: postura de ombro, disparos com clarão e traçador, rajada com recuo, recuperação do
             * recuo, corrida e giro pelo analógico. Cada passo registra o estado e grava capturas.
             */
            private void runCombatScript(CharacterTrainingScreen tr) {
                if (hudTr == null) combatBuild(tr);
                if (hudActs.isEmpty()) return;
                if (hudDue < 0) hudDue = t + (Float) hudActs.peek()[0];
                if (t >= hudDue) {
                    Object[] a = hudActs.poll();
                    ((Runnable) a[1]).run();
                    if (!hudActs.isEmpty()) hudDue = t + (Float) hudActs.peek()[0];
                }
            }

            private void combatBuild(CharacterTrainingScreen tr) {
                hudTr = tr;
                String d = dir;
                act(1.0f, () -> { tr.smokePlace(0f, 10f, 0f); tr.smokeAimAtBot(); hudLog("C00 perto do bot (10 m), mirando no tronco, parado"); });
                act(0.2f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.AIM, true); hudLog("C01 MIRAR: postura de ombro sobe"); });
                act(0.8f, () -> { hudLog("C02 mirando (postura de ombro)"); tr.capture(d + "/combate-01-mirando.png"); });
                act(0.2f, () -> { tr.smokeViewFrom(-1.4f, 1.55f, 9.2f, -0.2f, 1.45f, 14.5f); tr.smokeShot(); hudLog("C03 um tiro (clarao, tracador e impacto)"); });
                act(0.02f, () -> { tr.capture(d + "/combate-02-tiro-clarao.png"); hudLog("C04 captura logo apos o tiro (vista lateral de inspecao)"); tr.smokeViewReset(); });
                act(0.5f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.FIRE, true); hudLog("C05 ATIRAR preso: rajada com recuo"); });
                act(0.25f, () -> hudLog("C06 rajada: recuo acumulado"));
                act(0.25f, () -> { tr.capture(d + "/combate-03-rajada-recuo.png"); hudLog("C07 rajada (captura com recuo)"); });
                act(0.3f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.FIRE, false); hudLog("C08 soltou ATIRAR"); });
                act(0.3f, () -> hudLog("C09 recuo relaxando"));
                act(1.0f, () -> { hudLog("C10 recuo voltou perto de zero"); tr.capture(d + "/combate-04-depois-recuo.png"); });
                act(0.3f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.AIM, false); hudLog("C11 soltou MIRAR: postura desce"); });
                act(0.6f, () -> { hudLog("C12 postura baixa"); tr.capture(d + "/combate-05-postura-baixa.png"); });
                act(0.3f, () -> { tr.smokeSprint(true); tr.smokeJoystick(0f, 1f); hudLog("C13 CORRER + analogico para frente"); });
                act(1.2f, () -> hudLog("C14 correndo (estado RUN esperado)"));
                act(0.3f, () -> { tr.smokeJoystick(0f, 0.5f); hudLog("C15 analogico parcial, CORRER preso (RUN esperado)"); });
                act(0.8f, () -> hudLog("C16 analogico parcial correndo"));
                act(0.3f, () -> { tr.smokeSprint(false); tr.smokeJoystick(0f, 0f); hudLog("C17 soltou CORRER e o analogico"); });
                act(0.3f, () -> { tr.smokeJoystick(-1f, 0f); hudLog("C18 analogico para a esquerda (gira e anda)"); });
                act(0.5f, () -> hudLog("C19 girando para a esquerda"));
                act(1.2f, () -> hudLog("C20 andando para a esquerda (sem strafe)"));
                act(0.3f, () -> { tr.smokeJoystick(0f, 0f); hudLog("C21 parou"); });
                act(0.3f, () -> { tr.smokeJoystick(0f, -1f); hudLog("C22 analogico para tras (gira e anda para frente)"); });
                act(1.2f, () -> hudLog("C23 virado para tras, andando para frente"));
                act(0.3f, () -> { tr.smokeJoystick(0f, 0f); tr.smokeAimAtBot(); hudLog("C24 de volta a mira"); });
                // assistência: erro de 2° à direita; PADRÃO corrige para o torso, CONTROLE TOTAL não
                act(0.4f, () -> { tr.smokeAimMode(com.semlimites.mira.AimCoordinator.Mode.PADRAO); tr.smokeAimAtBot(); tr.smokeOffsetAim(4f, 0f); hudLog("C26 erro de 4 graus, modo PADRAO (acertos antes)"); });
                act(0.1f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.FIRE, true); });
                act(0.25f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.FIRE, false); hudLog("C27 PADRAO: tiros com assistencia"); });
                act(0.4f, () -> { tr.smokeAimMode(com.semlimites.mira.AimCoordinator.Mode.CONTROLE_TOTAL); tr.smokeAimAtBot(); tr.smokeOffsetAim(4f, 0f); hudLog("C28 erro de 4 graus, CONTROLE TOTAL (sem assistencia)"); });
                act(0.1f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.FIRE, true); });
                act(0.25f, () -> { tr.smokeHold(com.semlimites.hud.ButtonId.FIRE, false); hudLog("C29 CONTROLE TOTAL: tiros sem assistencia"); });
                // retículas e campo de visão por tipo de mira (PADRÃO, mirando, alvo no centro)
                act(0.4f, () -> { tr.smokeAimMode(com.semlimites.mira.AimCoordinator.Mode.PADRAO); tr.smokeAimAtBot(); tr.smokeSight(com.semlimites.weapons.Sight.X2); tr.smokeHold(com.semlimites.hud.ButtonId.AIM, true); hudLog("C30 MIRAR com mira 2x"); });
                act(1.0f, () -> { tr.capture(d + "/combate-06-mira-2x.png"); hudLog("C31 2x: fov fechado e retícula 2x"); tr.smokeSight(com.semlimites.weapons.Sight.RED_DOT); });
                act(0.6f, () -> { tr.capture(d + "/combate-07-ponto-vermelho.png"); hudLog("C32 ponto vermelho"); tr.smokeSight(com.semlimites.weapons.Sight.SNIPER); });
                act(0.6f, () -> { tr.capture(d + "/combate-08-sniper.png"); hudLog("C33 sniper: visao de luneta"); tr.smokeSight(com.semlimites.weapons.Sight.NONE); tr.smokeHold(com.semlimites.hud.ButtonId.AIM, false); });
                act(0.5f, () -> { hudLog("C25 fim"); hudDone = true; });
            }

            /** Roteiro do HUD: toques reais pelo roteador do jogo, em ordem, com log e capturas. */
            private void runHudScript(CharacterTrainingScreen tr) {
                if (hudTr == null) hudBuild(tr);
                if (hudActs.isEmpty()) return;
                if (hudDue < 0) hudDue = t + (Float) hudActs.peek()[0];
                if (t >= hudDue) {
                    Object[] a = hudActs.poll();
                    ((Runnable) a[1]).run();
                    if (!hudActs.isEmpty()) hudDue = t + (Float) hudActs.peek()[0];
                }
            }
            private boolean camDone;
            private int cstep;
            private int cframes;

            /** Roteiro de câmera. Cada passo roda um número fixo de quadros; cada quadro é uma entrada de toque. */
            private void runCameraScript(CharacterTrainingScreen tr) {
                cframes++;
                float[] fire = tr.smokeSpot(com.semlimites.hud.ButtonId.FIRE);
                float[] run = tr.smokeSpot(com.semlimites.hud.ButtonId.RUN);
                int fx = (int) fire[0], fy = (int) fire[1], rx = (int) run[0], ry = (int) run[1];
                switch (cstep) {
                    case 0: // espera o personagem assentar
                        if (t >= 1.5f) { cam(tr, "00 inicio: parado, sem nenhum toque"); tr.capture(dir + "/cam-00-inicio.png"); next(); }
                        break;
                    case 1: // parado: arrasto para a DIREITA, 50 quadros de 10 px (~ -90 graus de yaw)
                        if (cframes == 1) cam(tr, "01 inicio: parado, arrastar 90 graus para a direita");
                        tr.smokeDrag(10f, 0f);
                        if (cframes >= 50) { cam(tr, "01 fim: camera_yaw deve cair ~90, corpo_yaw igual"); tr.capture(dir + "/cam-01-parado-direita.png"); next(); }
                        break;
                    case 2: // parado: arrasto para a ESQUERDA, 100 quadros de -10 px (~ +180 graus)
                        if (cframes == 1) cam(tr, "02 inicio: parado, arrastar 180 graus para a esquerda");
                        tr.smokeDrag(-10f, 0f);
                        if (cframes >= 100) { cam(tr, "02 fim: camera_yaw ~ +90, corpo_yaw igual"); next(); }
                        break;
                    case 3: // parado: arrasto para CIMA, 20 quadros de 10 px (pitch sobe, câmera sobe)
                        if (cframes == 1) cam(tr, "03 inicio: parado, arrastar para cima");
                        tr.smokeDrag(0f, 10f);
                        if (cframes >= 20) { cam(tr, "03 fim: camera_pitch diminui (olha para cima)"); tr.capture(dir + "/cam-03-parado-cima.png"); next(); }
                        break;
                    case 4: // parado: arrasto para BAIXO, 40 quadros de -10 px (volta e limita em -40)
                        if (cframes == 1) cam(tr, "04 inicio: parado, arrastar para baixo");
                        tr.smokeDrag(0f, -10f);
                        if (cframes >= 40) { cam(tr, "04 fim: camera_pitch aumenta (olha para baixo), limitado a 48"); next(); }
                        break;
                    case 5: // parado: analógico para a direita da câmera (deve andar para a direita da tela)
                        if (cframes == 1) { tr.smokeJoystick(1f, 0f); cam(tr, "05 inicio: analogico direita, parado"); }
                        if (cframes >= 40) { tr.smokeJoystick(0f, 0f); cam(tr, "05 fim: jogador andou para a direita da camera"); next(); }
                        break;
                    case 6: // sem botão de correr: analógico para a frente, o corpo não gira
                        if (cframes == 1) { tr.smokeJoystick(0f, 1f); cam(tr, "06 inicio: andando sem correr, corpo fixo"); }
                        if (cframes == 30) cam(tr, "06 meio: corpo_yaw deve continuar igual");
                        if (cframes >= 60) { tr.smokeJoystick(0f, 0f); cam(tr, "06 fim"); next(); }
                        break;
                    case 7: // botão CORRER ligado + arrasto para a direita de 45 graus: o corpo deve seguir
                        if (cframes == 1) { tr.smokeSprint(true); cam(tr, "07 inicio: CORRER ligado, arrastar 45 graus para a direita"); }
                        tr.smokeDrag(10f, 0f);
                        if (cframes % 10 == 0) cam(tr, "07 acompanhando: corpo_yaw persegue camera_yaw");
                        if (cframes == 25) tr.capture(dir + "/cam-07-correr-girando.png");
                        if (cframes >= 25) { next(); }
                        break;
                    case 8: // CORRER ligado, parado: o corpo termina de alinhar e fica estável
                        if (cframes == 1) cam(tr, "08 inicio: CORRER ligado, camera parada");
                        if (cframes % 15 == 0) cam(tr, "08 estabilizando");
                        if (cframes >= 60) { cam(tr, "08 fim: corpo alinhado a camera"); next(); }
                        break;
                    case 9: // CORRER ligado + analógico para a frente: corrida na direção da câmera
                        if (cframes == 1) { tr.smokeJoystick(0f, 1f); cam(tr, "09 inicio: corrida para frente"); }
                        if (cframes == 60) { cam(tr, "09 meio: estado RUN"); tr.capture(dir + "/cam-09-correndo.png"); }
                        if (cframes >= 90) { tr.smokeJoystick(0f, 0f); cam(tr, "09 fim"); next(); }
                        break;
                    case 10: // pulo durante a corrida
                        if (cframes == 1) { tr.smokeJoystick(0f, 1f); tr.smokeJump(); cam(tr, "10 inicio: pulo durante a corrida"); }
                        if (cframes == 30) cam(tr, "10 no ar");
                        if (cframes >= 90) { tr.smokeJoystick(0f, 0f); cam(tr, "10 fim: pousou"); next(); }
                        break;
                    case 11: // CORRER ligado, arrasta a câmera enquanto o corpo ainda gira; depois SOLTA o botão
                        if (cframes == 1) { tr.smokeSprint(true); cam(tr, "11 inicio: arrastar para a esquerda com CORRER"); }
                        tr.smokeDrag(-10f, 0f);
                        if (cframes >= 40) { tr.smokeSprint(false); cam(tr, "11 soltou CORRER: corpo deve parar onde estiver"); next(); }
                        break;
                    case 12: // botão solto: câmera gira 90 graus, corpo NÃO deve seguir
                        if (cframes == 1) cam(tr, "12 inicio: CORRER solto, arrastar 90 graus");
                        tr.smokeDrag(10f, 0f);
                        if (cframes >= 50) { cam(tr, "12 fim: corpo_yaw igual ao passo 11"); next(); }
                        break;
                    case 13: // parede ao fundo: jogador em z=-24, câmera atrás (yaw 0); anda de costas até a parede em z=-30
                        if (cframes == 1) { tr.smokePlace(0f, -24f, 0f); cam(tr, "13 inicio: camera atras do jogador, parede ao fundo"); }
                        if (cframes == 5) { tr.smokeJoystick(0f, -1f); }
                        if (cframes % 20 == 0) cam(tr, "13 aproximando da parede");
                        if (cframes >= 240) { tr.smokeJoystick(0f, 0f); cam(tr, "13 fim: camera_dist deve encolher"); tr.capture(dir + "/cam-13-parede.png"); next(); }
                        break;
                    case 14: // toques simultâneos: joystick (dedo 1), câmera (dedo 2), FOGO (dedo 3) no meio do arrasto
                        if (cframes == 1) { tr.smokeRealInput(); tr.smokeTouchDown(1, 200, 500); tr.smokeTouchDown(2, 900, 300); cam(tr, "14 inicio: dedo 1 no analogico, dedo 2 arrasta a camera"); }
                        tr.smokeTouchDragged(1, 200 + Math.min(cframes, 40) * 3, 500);
                        tr.smokeTouchDragged(2, 900 + cframes * 6, 300);
                        if (cframes == 20) { tr.smokeTouchDown(3, fx, fy); cam(tr, "14 dedo 3 toca ATIRAR no meio do arrasto"); }
                        if (cframes == 21) { tr.smokeTouchUp(3, fx, fy); cam(tr, "14 dedo 3 soltou ATIRAR: a camera continua"); }
                        if (cframes == 25) { tr.smokeTouchDown(4, 100, 300); cam(tr, "14 dedo 4 na esquerda, com analogico ativo: nao deve mexer no analogico"); }
                        if (cframes == 30) tr.smokeTouchUp(4, 100, 300);
                        if (cframes == 40) cam(tr, "14 meio: analogico (1,0) e camera girando");
                        if (cframes == 60) { tr.smokeTouchUp(1, 300, 500); cam(tr, "14 dedo 1 soltou o analogico: a camera continua com o dedo 2"); }
                        if (cframes == 80) { tr.smokeTouchUp(2, 900 + 80 * 6, 300); cam(tr, "14 fim: dedo 2 soltou a camera"); tr.capture(dir + "/cam-14-multitoque.png"); next(); }
                        break;
                    case 15: // CORRER com o dedo 5 no botão e a câmera com o dedo 6
                        if (cframes == 1) { tr.smokeTouchDown(5, rx, ry); tr.smokeTouchDown(6, 900, 300); cam(tr, "15 inicio: dedo 5 segura CORRER, dedo 6 arrasta a camera"); }
                        tr.smokeTouchDragged(6, 900 + cframes * 6, 300);
                        if (cframes == 40) cam(tr, "15 meio: corpo acompanha a camera enquanto CORRER esta preso");
                        if (cframes == 60) { tr.smokeTouchUp(5, rx, ry); cam(tr, "15 dedo 5 soltou CORRER"); }
                        if (cframes == 80) { tr.smokeTouchUp(6, 900 + 80 * 6, 300); cam(tr, "15 fim: sem CORRER o corpo para"); next(); }
                        break;
                    case 16: // arrasto vertical pelos handlers reais: dedo para CIMA (y de tela diminui, 100 px)
                        if (cframes == 1) { tr.smokeRealInput(); tr.smokeTouchDown(7, 900, 400); cam(tr, "16 inicio: dedo para cima, 100 px, no toque"); }
                        tr.smokeTouchDragged(7, 900, 400 - Math.min(cframes, 20) * 5);
                        if (cframes == 30) { tr.smokeTouchUp(7, 900, 300); cam(tr, "16 fim: arrasto para cima: camera_pitch diminui ~18 graus"); tr.capture(dir + "/cam-16-toque-cima.png"); next(); }
                        break;
                    default:
                        camDone = true;
                        break;
                }
            }

            private void next() {
                cstep++;
                cframes = 0;
            }

            private void cam(CharacterTrainingScreen tr, String what) {
                System.out.println("CAMERA t=" + String.format(java.util.Locale.ROOT, "%.1f", t) + " " + what + ": " + tr.status());
            }

            /** Roteiro: cada passo acontece uma vez, no instante indicado. */
            private void runScript(CharacterTrainingScreen tr) {
                switch (step) {
                    case 0: if (t >= 2.0f) { log(tr, "parado"); tr.capture(dir + "/01-parado.png"); step++; } break;
                    case 1: if (t >= 2.5f) { tr.smokeJoystick(0f, 0.6f); step++; } break;
                    case 2: if (t >= 4.0f) { log(tr, "caminhada"); tr.capture(dir + "/02-caminhada.png"); step++; } break;
                    case 3: if (t >= 4.5f) { tr.smokeSprint(true); tr.smokeJoystick(0f, 1f); step++; } break;
                    case 4: if (t >= 6.0f) { log(tr, "corrida"); tr.capture(dir + "/03-corrida.png"); step++; } break;
                    case 5: if (t >= 6.5f) { tr.smokeJoystick(0f, 0f); tr.smokeSprint(false); step++; } break;
                    case 6: if (t >= 7.2f) { log(tr, "solto (deve parar)"); step++; } break;
                    case 7: if (t >= 7.5f) { tr.smokeJump(); step++; } break;
                    case 8: if (t >= 8.0f) { log(tr, "pulo no ar"); tr.capture(dir + "/04-pulo.png"); step++; } break;
                    case 9: if (t >= 9.5f) { tr.smokeJoystick(1f, 0f); step++; } break;
                    case 10: if (t >= 10.5f) { log(tr, "strafe direita"); tr.capture(dir + "/05-strafe.png"); tr.smokeJoystick(0f, 0f); step++; } break;
                    case 11: if (t >= 11.5f) { tr.smokeAimAtBot(); step++; } break;
                    case 12: if (t >= 12.0f) { System.out.println("SMOKE tiro 1: " + tr.smokeShot()); step++; } break;
                    case 13: if (t >= 12.5f) { System.out.println("SMOKE tiro 2: " + tr.smokeShot()); step++; } break;
                    case 14: if (t >= 13.0f) { System.out.println("SMOKE tiro 3: " + tr.smokeShot()); step++; } break;
                    case 15: if (t >= 13.5f) { System.out.println("SMOKE tiro 4: " + tr.smokeShot()); step++; } break;
                    case 16: if (t >= 14.5f) { log(tr, "apos tiros"); tr.capture(dir + "/06-impactos.png"); step++; } break;
                    default: break;
                }
            }

            private void log(CharacterTrainingScreen tr, String what) {
                System.out.println("SMOKE t=" + String.format(java.util.Locale.ROOT, "%.1f", t) + " " + what + ": " + tr.status());
            }
        };
        new Lwjgl3Application(game, config);
    }
}
