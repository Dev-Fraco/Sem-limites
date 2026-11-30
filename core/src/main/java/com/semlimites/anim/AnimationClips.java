package com.semlimites.anim;

import com.semlimites.anim.AnimationStateMachine.State;

/**
 * Arquivo de clipe (em assets/characters/sem-limites-operador/clips) para cada estado.
 *
 * Só entram clipes com origem CMU documentada no LICENSE.txt do exportador do Ara (ver docs/licencas-animacoes.md).
 * Clipes de origem não documentada (idle, agachar, pulo no ar, reação, rifle) NÃO são usados: null = lacuna,
 * que a camada de renderização trata mantendo a última pose.
 */
public final class AnimationClips {
    private AnimationClips() {}

    public static String clipFor(State s) {
        switch (s) {
            case WALK: return "walk";
            case RUN: return "run";
            case JUMP: return "jump";
            case IDLE: return null;           // sem parado com origem documentada
            case CROUCH: return null;
            case CROUCH_WALK: return null;
            case FALL: return null;           // o clipe de pulo inclui aterrissagem; não serve para queda
            case LAND: return null;
            case HIT: return null;
            case PRONE: return null;
            default: throw new IllegalArgumentException("estado sem tratamento: " + s);
        }
    }

    /** Estados que hoje não têm clipe com procedência documentada. */
    public static boolean hasGap(State s) {
        return clipFor(s) == null;
    }
}
