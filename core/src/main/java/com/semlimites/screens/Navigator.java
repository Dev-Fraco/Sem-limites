package com.semlimites.screens;

/** Navegação entre telas. Implementada pelo jogo (módulo game); as telas do núcleo só conhecem esta interface. */
public interface Navigator {
    void showLobby();

    void showTraining();
}
