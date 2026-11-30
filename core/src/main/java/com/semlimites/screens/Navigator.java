package com.semlimites.screens;

/** Navegação entre telas. Implementada pelo jogo (módulo game); as telas do núcleo só conhecem esta interface. */
public interface Navigator {
    void showLobby();

    void showTraining();

    /** Arena de mira: alvos que param, andam e correm, para treinar a mira. */
    void showAimArena();

    /** Tela de ajustes de mira e sensibilidade. */
    void showAimSettings();

    /** Configurações: editar HUD e editar sensibilidade. */
    void showSettingsMenu();

    /** Editor do HUD: mover, mudar o tamanho e a opacidade de cada controle. */
    void showHudEditor();
}
