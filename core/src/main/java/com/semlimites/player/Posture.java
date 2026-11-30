package com.semlimites.player;

import com.badlogic.gdx.math.MathUtils;

/**
 * Postura do jogador: em pé, agachado ou deitado. Cada postura muda a velocidade de deslocamento e a altura dos olhos
 * (usada pelo pivô da câmera).
 *
 * Limitações conhecidas: o corpo não tem colisão de altura (a colisão é um cilindro no chão), então agachar não
 * estreita o espaço de passagem. Não há animação de agachar nem de deitar com origem documentada (ver
 * {@code AnimationClips}), então o modelo mantém a pose de repouso enquanto a postura é outra.
 */
public final class Posture {
    public enum Stance { STAND, CROUCH, PRONE }

    public static final float EYE_STAND_M = 1.5f;
    public static final float EYE_CROUCH_M = 1.0f;
    public static final float EYE_PRONE_M = 0.45f;
    private static final float EYE_RATE = 10f;

    private Stance stance = Stance.STAND;
    private float eyeM = EYE_STAND_M;

    public Stance stance() { return stance; }
    public float eyeM() { return eyeM; }

    /** Fator sobre a velocidade de caminhada (corrida só em pé). */
    public float speedFactor() {
        switch (stance) {
            case CROUCH: return 0.5f;
            case PRONE: return 0.25f;
            default: return 1f;
        }
    }

    public boolean canRun() {
        return stance == Stance.STAND;
    }

    /** Alterna agachado. Não vale no ar. Deitado vai para agachado. */
    public boolean toggleCrouch(boolean airborne) {
        if (airborne) return false;
        stance = stance == Stance.CROUCH ? Stance.STAND : Stance.CROUCH;
        return true;
    }

    /** Alterna deitado. Não vale no ar. */
    public boolean toggleProne(boolean airborne) {
        if (airborne) return false;
        stance = stance == Stance.PRONE ? Stance.STAND : Stance.PRONE;
        return true;
    }

    public void update(float dt) {
        float target;
        switch (stance) {
            case CROUCH: target = EYE_CROUCH_M; break;
            case PRONE: target = EYE_PRONE_M; break;
            default: target = EYE_STAND_M; break;
        }
        eyeM = MathUtils.lerp(eyeM, target, 1f - (float) Math.exp(-EYE_RATE * Math.max(dt, 0f)));
    }
}
