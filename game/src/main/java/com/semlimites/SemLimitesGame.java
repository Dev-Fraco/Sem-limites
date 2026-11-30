package com.semlimites;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.semlimites.character.CharacterAssets;
import com.semlimites.screens.AimArenaScreen;
import com.semlimites.screens.AimSettingsScreen;
import com.semlimites.screens.HudEditorScreen;
import com.semlimites.screens.SettingsMenuScreen;
import com.semlimites.screens.CharacterTrainingScreen;
import com.semlimites.screens.LobbyScreen;
import com.semlimites.screens.Navigator;
import com.semlimites.screens.TrainingScreen;

/**
 * Ponto de entrada do jogo (Android e desktop). Lobby, e sala de treinamento com o personagem real.
 *
 * Fallback: se o personagem não carregar, ou se a propriedade {@code semlimites.fallback=capsule} estiver definida,
 * a sala abre a versão anterior, com a cápsula (TrainingScreen, no núcleo). Ela não foi removida.
 */
public class SemLimitesGame extends Game implements Navigator {
    /** Captura de tela para teste (desktop): -Dsemlimites.shot=<arquivo.png> -Dsemlimites.shotAfter=<s>. */
    private float shotT;

    @Override
    public void render() {
        super.render();
        String shot = System.getProperty("semlimites.shot");
        if (shot == null) return;
        shotT += Gdx.graphics.getDeltaTime();
        if (shotT < Float.parseFloat(System.getProperty("semlimites.shotAfter", "3"))) return;
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, w, h);
        PixmapIO.writePNG(Gdx.files.absolute(shot), pm);
        pm.dispose();
        Gdx.app.exit();
    }

    @Override
    public void create() {
        // -Dsemlimites.start=arena abre direto a arena de mira (teste de fumaça no desktop)
        String inicio = System.getProperty("semlimites.start", "");
        if ("arena".equals(inicio)) {
            showAimArena();
        } else if ("ajustes".equals(inicio)) {
            showAimSettings();
        } else if ("configuracoes".equals(inicio)) {
            showSettingsMenu();
        } else if ("editorhud".equals(inicio)) {
            showHudEditor();
        } else {
            showLobby();
        }
    }

    @Override
    public void showLobby() {
        swap(new LobbyScreen(this));
    }

    @Override
    public void showTraining() {
        if ("capsule".equals(System.getProperty("semlimites.fallback"))) {
            swap(new TrainingScreen(this));
            return;
        }
        try {
            swap(new CharacterTrainingScreen(this));
        } catch (Throwable t) {
            Gdx.app.error("SemLimites", "personagem não carregou; usando a sala de cápsula (fallback)", t);
            swap(new TrainingScreen(this));
        }
    }

    @Override
    public void showAimArena() {
        swap(new AimArenaScreen(this));
    }

    @Override
    public void showAimSettings() {
        swap(new AimSettingsScreen(this));
    }

    @Override
    public void showSettingsMenu() {
        swap(new SettingsMenuScreen(this));
    }

    @Override
    public void showHudEditor() {
        swap(new HudEditorScreen(this));
    }

    private void swap(Screen next) {
        Screen old = getScreen();
        setScreen(next);
        if (old != null) old.dispose();
    }

    @Override
    public void dispose() {
        super.dispose();
        CharacterAssets.dispose();
    }
}
