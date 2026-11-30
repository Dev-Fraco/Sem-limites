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
                runScript(tr);
                if (t >= smokeSeconds) Gdx.app.exit();
            }

            /** Roteiro: cada passo acontece uma vez, no instante indicado. */
            private void runScript(CharacterTrainingScreen tr) {
                switch (step) {
                    case 0: if (t >= 2.0f) { log(tr, "parado"); tr.capture(dir + "/01-parado.png"); step++; } break;
                    case 1: if (t >= 2.5f) { tr.smokeJoystick(0f, 0.6f); step++; } break;
                    case 2: if (t >= 4.0f) { log(tr, "caminhada"); tr.capture(dir + "/02-caminhada.png"); step++; } break;
                    case 3: if (t >= 4.5f) { tr.smokeJoystick(0f, 1f); step++; } break;
                    case 4: if (t >= 6.0f) { log(tr, "corrida"); tr.capture(dir + "/03-corrida.png"); step++; } break;
                    case 5: if (t >= 6.5f) { tr.smokeJoystick(0f, 0f); step++; } break;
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
