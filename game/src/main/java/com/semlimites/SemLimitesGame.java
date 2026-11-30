package com.semlimites;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.semlimites.character.CharacterAssets;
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
    @Override
    public void create() {
        showLobby();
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
