package com.semlimites.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.semlimites.SemLimitesGame;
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
        config.setWindowedMode(1280, 720);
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
                if (cameraScript) runCameraScript(tr); else runScript(tr);
                if (cameraScript ? camDone : t >= smokeSeconds) Gdx.app.exit();
            }

            private final boolean cameraScript = "true".equals(System.getProperty("smoke.camera"));
            private boolean camDone;
            private int cstep;
            private int cframes;

            /** Roteiro de câmera. Cada passo roda um número fixo de quadros; cada quadro é uma entrada de toque. */
            private void runCameraScript(CharacterTrainingScreen tr) {
                cframes++;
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
                        if (cframes >= 20) { cam(tr, "03 fim: camera_pitch aumenta, câmera mais alta"); tr.capture(dir + "/cam-03-parado-cima.png"); next(); }
                        break;
                    case 4: // parado: arrasto para BAIXO, 40 quadros de -10 px (volta e limita em -40)
                        if (cframes == 1) cam(tr, "04 inicio: parado, arrastar para baixo");
                        tr.smokeDrag(0f, -10f);
                        if (cframes >= 40) { cam(tr, "04 fim: camera_pitch no limite inferior (-10), camera acima do chão"); next(); }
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
                        if (cframes == 20) { tr.smokeTouchDown(3, 1165, 615); cam(tr, "14 dedo 3 toca FOGO no meio do arrasto"); }
                        if (cframes == 21) { tr.smokeTouchUp(3, 1165, 615); cam(tr, "14 dedo 3 soltou FOGO: a camera continua"); }
                        if (cframes == 25) { tr.smokeTouchDown(4, 100, 300); cam(tr, "14 dedo 4 na esquerda, com analogico ativo: nao deve mexer no analogico"); }
                        if (cframes == 30) tr.smokeTouchUp(4, 100, 300);
                        if (cframes == 40) cam(tr, "14 meio: analogico (1,0) e camera girando");
                        if (cframes == 60) { tr.smokeTouchUp(1, 300, 500); cam(tr, "14 dedo 1 soltou o analogico: a camera continua com o dedo 2"); }
                        if (cframes == 80) { tr.smokeTouchUp(2, 900 + 80 * 6, 300); cam(tr, "14 fim: dedo 2 soltou a camera"); tr.capture(dir + "/cam-14-multitoque.png"); next(); }
                        break;
                    case 15: // CORRER com o dedo 5 no botão e a câmera com o dedo 6
                        if (cframes == 1) { tr.smokeTouchDown(5, 1010, 490); tr.smokeTouchDown(6, 900, 300); cam(tr, "15 inicio: dedo 5 segura CORRER, dedo 6 arrasta a camera"); }
                        tr.smokeTouchDragged(6, 900 + cframes * 6, 300);
                        if (cframes == 40) cam(tr, "15 meio: corpo acompanha a camera enquanto CORRER esta preso");
                        if (cframes == 60) { tr.smokeTouchUp(5, 1010, 490); cam(tr, "15 dedo 5 soltou CORRER"); }
                        if (cframes == 80) { tr.smokeTouchUp(6, 900 + 80 * 6, 300); cam(tr, "15 fim: sem CORRER o corpo para"); next(); }
                        break;
                    case 16: // arrasto vertical pelos handlers reais: dedo para CIMA (y de tela diminui, 100 px)
                        if (cframes == 1) { tr.smokeRealInput(); tr.smokeTouchDown(7, 900, 400); cam(tr, "16 inicio: dedo para cima, 100 px, no toque"); }
                        tr.smokeTouchDragged(7, 900, 400 - Math.min(cframes, 20) * 5);
                        if (cframes == 30) { tr.smokeTouchUp(7, 900, 300); cam(tr, "16 fim: camera_pitch sobe ~18 graus e a camera sobe"); tr.capture(dir + "/cam-16-toque-cima.png"); next(); }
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
