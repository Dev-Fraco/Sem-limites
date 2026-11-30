package com.semlimites.anim;

/**
 * Máquina de estados da locomoção, guiada pelos controles reais do jogador. Decide qual clipe aprovado toca e em
 * que velocidade. Só usa os clipes documentados: walk, run, jump, strafe_left, strafe_right. Parado = IDLE_REST,
 * uma pose estática de repouso (sem clipe). Não decide a mistura de ossos: isso é a camada de renderização.
 *
 * Os velocidades nominais são as velocidades em que cada clipe foi feito. Se o jogador anda mais rápido, o clipe
 * toca mais rápido na mesma proporção (sem deslizar os pés); se anda mais devagar, toca mais devagar.
 *
 * Pulo: sem clipe. É um salto procedural de {@link #JUMP_TIME_S} com altura {@link #JUMP_HEIGHT_M}, que começa no
 * mesmo quadro em que o pulo é pedido (sem animação de preparação).
 */
public final class LocomotionMachine {
    public enum State { IDLE_REST, WALK, RUN, JUMP, STRAFE_LEFT, STRAFE_RIGHT }

    /** Velocidade (m/s) abaixo da qual o personagem está parado. */
    public static final float MOVE_MIN_MS = 0.2f;
    /** Velocidade nominal do clipe walk (m/s), estimada do ciclo de passada. */
    public static final float WALK_NOMINAL_MS = 1.3f;
    /** Velocidade nominal do clipe run (m/s). */
    public static final float RUN_NOMINAL_MS = 4.2f;
    /** Duração do salto (s). Sem animação de preparação: começa no quadro do pedido. */
    public static final float JUMP_TIME_S = 0.6f;
    /** Altura máxima do salto (m), na metade do tempo. */
    public static final float JUMP_HEIGHT_M = 1.0f;

    private State state = State.IDLE_REST;
    private float jumpT;
    private float playbackSpeed = 1f;

    public State state() { return state; }
    public float playbackSpeed() { return playbackSpeed; }
    public float jumpProgress() { return state == State.JUMP ? jumpT / JUMP_TIME_S : 0f; }

    /** Altura do salto neste instante (m): parábola de 0 a {@link #JUMP_HEIGHT_M} e de volta a 0. */
    public float hopHeightM() {
        if (state != State.JUMP) return 0f;
        float s = jumpT / JUMP_TIME_S;
        return JUMP_HEIGHT_M * 4f * s * (1f - s);
    }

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

    /** Nome do clipe (sem o prefixo) para o estado atual, ou null para pose de repouso (inclui o pulo, sem clipe). */
    public String clipName() {
        switch (state) {
            case WALK: return "walk";
            case RUN: return "run";
            case JUMP: return null;
            case STRAFE_LEFT: return "strafe_left";
            case STRAFE_RIGHT: return "strafe_right";
            default: return null;
        }
    }
}
