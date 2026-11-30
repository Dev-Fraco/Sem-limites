package com.semlimites.weapons;

import com.semlimites.input.Sensitivity;

/**
 * Tipos de mira. Cada uma tem retícula própria (desenhada pelo jogo, sem textura de terceiros), campo de visão ao
 * mirar, ampliação e uma categoria de sensibilidade. A mira sem ampliação é a mira de ferro padrão da arma.
 *
 * Só a mira de ferro é encontrada no jogo hoje (não há acessórios de mira no treino). As demais estão preparadas
 * e testadas, e entram quando houver itens de mira.
 */
public enum Sight {
    NONE("sem ampliação", 60f, 1f, Reticle.CROSS, false, Sensitivity.Category.GERAL),
    RED_DOT("ponto vermelho", 60f, 1f, Reticle.DOT, true, Sensitivity.Category.PONTO_VERMELHO),
    HOLO("holográfica", 58f, 1f, Reticle.RING_DOT, true, Sensitivity.Category.PONTO_VERMELHO),
    X2("mira 2x", 34f, 2f, Reticle.CROSS_TICKS, true, Sensitivity.Category.MIRA_2X),
    X4("mira 4x", 17f, 4f, Reticle.CROSS_TICKS, true, Sensitivity.Category.MIRA_4X),
    SNIPER("sniper", 9f, 8f, Reticle.SCOPE, true, Sensitivity.Category.SNIPER);

    /** Formato da retícula. */
    public enum Reticle { CROSS, DOT, RING_DOT, CROSS_TICKS, SCOPE }

    public final String label;
    /** Campo de visão ao mirar (graus, vertical). */
    public final float fovAimDeg;
    /** Ampliação (1 = sem zoom óptico). */
    public final float magnification;
    public final Reticle reticle;
    /** Mira óptica (ponto vermelho ou ampliada). A mira de ferro não é óptica. */
    public final boolean optic;
    public final Sensitivity.Category sensitivity;

    Sight(String label, float fovAimDeg, float magnification, Reticle reticle, boolean optic,
          Sensitivity.Category sensitivity) {
        this.label = label;
        this.fovAimDeg = fovAimDeg;
        this.magnification = magnification;
        this.reticle = reticle;
        this.optic = optic;
        this.sensitivity = sensitivity;
    }
}
