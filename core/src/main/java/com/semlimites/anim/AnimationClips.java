package com.semlimites.anim;

import com.semlimites.anim.AnimationStateMachine.State;

/**
 * Nome do clipe (na biblioteca Quaternius, ver assets/third_party/quaternius-ual) para cada estado.
 * null = sem clipe na fonte atual (lacuna documentada em docs/animacoes.md). A camada de renderização
 * deve tratar null sem travar: manter a última pose.
 */
public final class AnimationClips {
    private AnimationClips() {}

    public static String clipFor(State s) {
        switch (s) {
            case IDLE: return "Idle_Loop";
            case WALK: return "Walk_Loop";
            case RUN: return "Jog_Fwd_Loop";
            case CROUCH: return "Crouch_Idle_Loop";
            case CROUCH_WALK: return "Crouch_Fwd_Loop";
            case JUMP: return "Jump_Start";
            case FALL: return "Jump_Loop";      // laço no ar; não há clipe de queda específico
            case LAND: return "Jump_Land";
            case HIT: return "Hit_Chest";
            case PRONE: return null;            // falta: nenhum clipe de deitado na fonte atual
            default: throw new IllegalArgumentException("estado sem tratamento: " + s);
        }
    }

    /** Estados que hoje não têm clipe próprio. */
    public static boolean hasGap(State s) {
        return clipFor(s) == null;
    }
}
