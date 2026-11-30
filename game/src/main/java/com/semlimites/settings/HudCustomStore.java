package com.semlimites.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.semlimites.hud.HudCustom;

/** Salva e lê a personalização do HUD (preferências do aparelho). Falha em silêncio: sem preferências, vale o padrão. */
public final class HudCustomStore {
    static final String PREFS = "hud_sem_limites_v1";

    private HudCustomStore() {}

    public static HudCustom load() {
        try {
            Preferences p = Gdx.app.getPreferences(PREFS);
            return HudCustom.parse(p.getString("layout", ""));
        } catch (Throwable t) {
            return new HudCustom();
        }
    }

    public static void save(HudCustom c) {
        try {
            Preferences p = Gdx.app.getPreferences(PREFS);
            p.putString("layout", c.serialize());
            p.flush();
        } catch (Throwable t) {
            // não salvou: vale até fechar o jogo
        }
    }
}
