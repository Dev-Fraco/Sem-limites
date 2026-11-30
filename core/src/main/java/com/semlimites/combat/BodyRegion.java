package com.semlimites.combat;

/**
 * Região do corpo atingida. O multiplicador vale para qualquer alvo humanoide.
 * HEAD, NECK, TORSO, ARM_LEFT/RIGHT e LEG_LEFT/RIGHT vêm dos ossos (ver SkeletonLayout).
 * ARMS e LEGS são as regiões do proxy de cápsula antigo (HitboxSet), mantidas para o fallback.
 */
public enum BodyRegion {
    HEAD(2.0f, "CABECA"),
    NECK(1.5f, "PESCOCO"),
    TORSO(1.0f, "TORSO"),
    ARM_LEFT(0.8f, "BRACO ESQ"),
    ARM_RIGHT(0.8f, "BRACO DIR"),
    LEG_LEFT(0.75f, "PERNA ESQ"),
    LEG_RIGHT(0.75f, "PERNA DIR"),
    ARMS(0.8f, "BRACOS"),
    LEGS(0.75f, "PERNAS");

    public final float multiplier;
    public final String label;

    BodyRegion(float multiplier, String label) {
        this.multiplier = multiplier;
        this.label = label;
    }
}
