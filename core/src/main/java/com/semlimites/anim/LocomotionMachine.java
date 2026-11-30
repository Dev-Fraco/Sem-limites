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
    /** Velocidade (m/s) a partir da qual vale correr. */
    public static final float RUN_MIN_MS = 3.2f;
    /** Velocidade nominal do clipe walk (m/s), estimada do ciclo de passada. */
    public static final float WALK_NOMINAL_MS = 1.3f;
    /** Velocidade nominal do clipe run (m/s). */
    public static final float RUN_NOMINAL_MS = 4.2f;
    /** Velocidade nominal do strafe (m/s). */
    public static final float STRAFE_NOMINAL_MS = 1.3f;
    /** Duração do clipe jump (s), incluindo impulso, ar e aterrissagem. */
    public static final float JUMP_TIME_S = 2.8f;

    private State state = State.IDLE_REST;
    private float jumpT;
    private float playbackSpeed = 1f;

    public State state() { return state; }
    public float playbackSpeed() { return playbackSpeed; }
    public float jumpProgress() { return state == State.JUMP ? jumpT / JUMP_TIME_S : 0f; }

    /**
     * Um quadro.
     *
     * @param forwardMs  velocidade para a frente do personagem (m/s); negativa = para trás
     * @param lateralMs  velocidade para a direita do personagem (m/s); negativa = para a esquerda
     * @param running    o jogador pediu corrida (analógico no máximo)
     * @param grounded   pés no chão
     * @param jumpPressed pulo pedido neste quadro (borda, não segurado)
     */
    public void update(float dt, float forwardMs, float lateralMs, boolean running, boolean grounded, boolean jumpPressed) {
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
        float speed = (float) Math.sqrt(forwardMs * forwardMs + lateralMs * lateralMs);
        if (speed < MOVE_MIN_MS) {
            state = State.IDLE_REST;
            playbackSpeed = 1f;
            return;
        }
        boolean lateralDominates = Math.abs(lateralMs) > Math.abs(forwardMs) * 1.5f;
        if (lateralDominates) {
            state = lateralMs < 0f ? State.STRAFE_LEFT : State.STRAFE_RIGHT;
            playbackSpeed = Math.abs(lateralMs) / STRAFE_NOMINAL_MS;
        } else if (running && speed >= RUN_MIN_MS && forwardMs > 0f) {
            state = State.RUN;
            playbackSpeed = speed / RUN_NOMINAL_MS;
        } else {
            // andar para trás usa o mesmo clipe walk ao contrário (velocidade negativa: o libGDX toca em loop reverso)
            state = State.WALK;
            float magnitude = speed / WALK_NOMINAL_MS;
            playbackSpeed = forwardMs < 0f ? -magnitude : magnitude;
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
