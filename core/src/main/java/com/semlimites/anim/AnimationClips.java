package com.semlimites.anim;

import com.semlimites.anim.AnimationStateMachine.State;

/**
 * Arquivo de clipe (em assets/characters/sem-limites-operador/clips) para cada estado, na versão desarmada do
 * personagem gerado pelo Ara 3D Gen. null = sem clipe equivalente na fonte atual (lacuna documentada em
 * docs/animacoes.md). A camada de renderização deve tratar null mantendo a última pose.
 */
public final class AnimationClips {
    private AnimationClips() {}

    public static String clipFor(State s) {
        switch (s) {
            case IDLE: return "idle";
            case WALK: return "walk";
            case RUN: return "run";
            case CROUCH: return "crouch";
            case CROUCH_WALK: return null;    // o Ara só tem caminhada agachado armado (rifle_crouch_walk)
            case JUMP: return "jump_start";
            case FALL: return "jump_air";     // laço no ar; o Ara não tem queda em loop
            case LAND: return "jump_land";
            case HIT: return "hit_front";
            case PRONE: return null;          // o Ara tem "lie_down" (uma vez), sem deitado em loop
            default: throw new IllegalArgumentException("estado sem tratamento: " + s);
        }
    }

    /** Estados que hoje não têm clipe próprio. */
    public static boolean hasGap(State s) {
        return clipFor(s) == null;
    }
}
