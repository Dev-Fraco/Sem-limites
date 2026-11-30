package com.semlimites.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.semlimites.input.Sensitivity;

/**
 * Salva e lê os ajustes de mira e sensibilidade (preferências do aparelho). Falha em silêncio: sem preferências, vale
 * o padrão, e os ajustes duram até fechar o jogo.
 */
public final class AimSettingsStore {
    static final String PREFS = "aim_settings_sem_limites_v2";   // v2: sensibilidades novas (movimento, sem mira, 2x, 4x, 8x, X, Y)

    private AimSettingsStore() {}

    public static void load(Sensitivity s) {
        try {
            Preferences p = Gdx.app.getPreferences(PREFS);
            for (int i = 0; i < Sensitivity.NAMES.length; i++) {
                float v = p.getFloat("v" + i, Float.NaN);
                if (!Float.isNaN(v)) s.set(i, v);
            }
        } catch (Throwable t) {
            // sem preferências: padrão
        }
    }

    public static void save(Sensitivity s) {
        try {
            Preferences p = Gdx.app.getPreferences(PREFS);
            for (int i = 0; i < Sensitivity.NAMES.length; i++) p.putFloat("v" + i, s.get(i));
            p.flush();
        } catch (Throwable t) {
            // não salvou: vale até fechar o jogo
        }
    }
}
