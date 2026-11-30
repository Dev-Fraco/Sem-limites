package com.semlimites.combat;

/** Região do corpo atingida. O multiplicador vale para qualquer alvo humanoide. */
public enum BodyRegion {
    HEAD(2.0f, "CABECA"),
    TORSO(1.0f, "TORSO"),
    ARMS(0.8f, "BRACOS"),
    LEGS(0.75f, "PERNAS");

    public final float multiplier;
    public final String label;

    BodyRegion(float multiplier, String label) {
        this.multiplier = multiplier;
        this.label = label;
    }
}
