package com.semlimites.anim;

/**
 * Máquina de estados da locomoção, guiada pelos controles reais do jogador. Decide qual clipe aprovado toca e em
 * que velocidade. Só usa os clipes documentados: walk, run, jump, strafe_left, strafe_right. Parado = IDLE_REST,
 * uma pose estática de repouso (sem clipe). Não decide a mistura de ossos: isso é a camada de renderização.
 *
 * Os velocidades nominais são as velocidades em que cada clipe foi feito. Se o jogador anda mais rápido, o clipe
 * toca mais rápido na mesma proporção (sem deslizar os pés); se anda mais devagar, toca mais devagar.
 */
public final class LocomotionMachine {
    public enum State { IDLE_REST, WALK, RUN, JUMP, STRAFE_LEFT, STRAFE_RIGHT }

    /** Velocidade (m/s) abaixo da qual o personagem está parado. */
    public static final float MOVE_MIN_MS = 0.2f;
    /** Velocidade nominal do clipe walk (m/s), estimada do ciclo de passada. */
    public static final float WALK_NOMINAL_MS = 1.3f;
    /** Velocidade nominal do clipe run (m/s). */
    public static final float RUN_NOMINAL_MS = 4.2f;
    /** Duração do clipe jump (s), incluindo impulso, ar e aterrissagem. */
    public static final float JUMP_TIME_S = 2.8f;

    private State state = State.IDLE_REST;
    private float jumpT;
    private float playbackSpeed = 1f;

    public State state() { return state; }
    public float playbackSpeed() { return playbackSpeed; }
    public float jumpProgress() { return state == State.JUMP ? jumpT / JUMP_TIME_S : 0f; }

    /**
     * Um quadro. Só recebe movimento para a frente do corpo (o movimento lateral e para trás é resolvido pelo giro do
     * personagem, em {@link GroundMovement}). Não seleciona STRAFE_LEFT, STRAFE_RIGHT nem marcha à ré.
     *
     * @param forwardMs   velocidade para a frente do corpo (m/s), sempre ≥ 0
     * @param running     a corrida está ativa neste quadro (decidida fora, pelo botão e pelas condições reais)
     * @param grounded    pés no chão
     * @param jumpPressed pulo pedido neste quadro (borda, não segurado)
     */
    public void update(float dt, float forwardMs, boolean running, boolean grounded, boolean jumpPressed) {
        if (state == State.JUMP) {
            jumpT += dt;
            if (jumpT >= JUMP_TIME_S) {
                jumpT = 0f;
                state = State.IDLE_REST;     // o movimento abaixo decide o próximo estado no mesmo quadro
            } else {
                playbackSpeed = 1f;
                return;
            }
        }
        if (jumpPressed && grounded) {
            state = State.JUMP;
            jumpT = 0f;
            playbackSpeed = 1f;
            return;
        }
        float speed = Math.max(0f, forwardMs);
        if (speed < MOVE_MIN_MS) {
            state = State.IDLE_REST;
            playbackSpeed = 1f;
            return;
        }
        if (running) {
            state = State.RUN;
            playbackSpeed = speed / RUN_NOMINAL_MS;
        } else {
            state = State.WALK;
            playbackSpeed = speed / WALK_NOMINAL_MS;
        }
    }

    /** Nome do clipe (sem o prefixo) para o estado atual, ou null para pose de repouso ou pulo sem clipe. */
    public String clipName() {
        switch (state) {
            case WALK: return "walk";
            case RUN: return "run";
            case JUMP: return "jump";
            case STRAFE_LEFT: return "strafe_left";
            case STRAFE_RIGHT: return "strafe_right";
            default: return null;
        }
    }
}
