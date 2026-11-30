package com.semlimites.anim;

import com.semlimites.camera.BodyFacing;

/**
 * Movimento no chão no estilo de combate: o personagem não anda de lado nem de costas.
 *
 * Direção desejada = yaw da câmera + ângulo do analógico (esquerda = -90°, direita = +90°, trás = 180°). O corpo gira
 * para essa direção pelo menor caminho, com velocidade angular de {@code turnDps}. A translação é sempre no sentido
 * para onde o corpo está virado, então a direção física, a orientação do corpo e a animação coincidem.
 *
 * Velocidade: {@code velocidade do clipe × intensidade do analógico × alinhamento}. O alinhamento é 1 até 30° de erro
 * entre o corpo e a direção desejada, cai até 0 em 90° (o personagem gira no lugar, sem clipe) e fica em 0 acima disso.
 * Diagonais não aceleram: a intensidade é o módulo do analógico, limitado a 1.
 *
 * Corrida: vale enquanto o botão CORRER estiver pressionado, o personagem estiver em pé e não estiver mirando.
 * Com o analógico, corre na direção dele, a {@link #RUN_MS} × intensidade. Sem analógico, CORRER começa a corrida
 * na direção da câmera: o corpo gira para ela e corre a {@link #RUN_MS} (o clique já inicia a corrida).
 */
public final class GroundMovement {
    public static final float TURN_DPS_DEFAULT = 360f;
    public static final float DEAD_ZONE = 0.08f;
    public static final float ALIGN_START_DEG = 30f;
    public static final float ALIGN_END_DEG = 90f;
    public static final float WALK_MS = 1.6f;
    public static final float RUN_MS = 4.2f;
    /** Fator de velocidade de caminhada com a mira aberta (andar mirando é mais lento). */
    public static final float AIM_WALK_FACTOR = 0.7f;
    /** Giro do corpo para a câmera quando a mira está aberta ou se atira: rápido, para o corpo acompanhar o tiro. */
    public static final float FACE_TURN_DPS = 900f;

    /** Situação do quadro. TURNING = girando no lugar, sem translação (não há clipe de giro). */
    public enum Kind { IDLE, TURNING, WALK, RUN }

    private final BodyFacing body;
    private float turnDps = TURN_DPS_DEFAULT;
    private Kind kind = Kind.IDLE;
    private float speedMs;
    private float alignDeg;
    private float desiredYawDeg;

    public GroundMovement(float bodyYawDeg) {
        this.body = new BodyFacing(bodyYawDeg);
    }

    public float bodyYawDeg() { return body.yawDeg(); }
    public Kind kind() { return kind; }
    /** Velocidade ao longo da frente do corpo (m/s), já com alinhamento e intensidade. Sempre ≥ 0. */
    public float speedMs() { return speedMs; }
    /** Erro entre o corpo e a direção desejada neste quadro (graus, positivo). */
    public float alignErrorDeg() { return alignDeg; }
    public float desiredYawDeg() { return desiredYawDeg; }
    public boolean running() { return kind == Kind.RUN; }

    /** Velocidade de giro do corpo (graus/s). Ajustável; o padrão é {@link #TURN_DPS_DEFAULT}. */
    public void setTurnDps(float dps) {
        this.turnDps = Math.max(1f, dps);
    }

    /**
     * Um quadro.
     *
     * @param jx,jy       analógico (x para a direita, y para a frente), no intervalo -1..1
     * @param camYawDeg   yaw da câmera (graus), mesma convenção de ThirdPersonRig
     * @param runHeld     botão CORRER pressionado
     * @param canRun      postura permite correr (em pé, sem mirar, sem cura, sem disparo)
     * @param postureSpeedFactor fator de velocidade da postura (agachado 0,5; deitado 0,25)
     * @param aiming      mira aberta OU atirando: o corpo gira rápido para a câmera e só anda para frente
     */
    public void update(float dt, float jx, float jy, float camYawDeg, boolean runHeld, boolean canRun,
                       float postureSpeedFactor, boolean aiming) {
        float mag = Math.min(1f, (float) Math.sqrt(jx * jx + jy * jy));
        boolean moving = mag > DEAD_ZONE;
        if (aiming) {
            // mirando: o corpo fica voltado para a câmera e só anda para frente (no sentido da mira). Lateral e trás não
            // andam: não há strafe nem marcha à ré, e o corpo não gira para o analógico enquanto mira.
            desiredYawDeg = camYawDeg;
            body.turnToward(dt, camYawDeg, Math.max(turnDps, FACE_TURN_DPS));
            alignDeg = Math.abs(BodyFacing.shortestDeltaDeg(body.yawDeg(), camYawDeg));
            float forward = Math.max(0f, jy);
            float align = alignFactor(alignDeg);
            if (forward <= DEAD_ZONE || align <= 0f) {
                kind = Kind.IDLE;
                speedMs = 0f;
                return;
            }
            kind = Kind.WALK;
            speedMs = WALK_MS * forward * align * postureSpeedFactor * AIM_WALK_FACTOR;
            return;
        }
        if (moving) {
            // frente = yaw da câmera; direita = yaw - 90 (mesma convenção de rightFlat); trás = +180
            desiredYawDeg = camYawDeg + (float) Math.toDegrees(Math.atan2(-jx, jy));
            body.turnToward(dt, desiredYawDeg, turnDps);
            alignDeg = Math.abs(BodyFacing.shortestDeltaDeg(body.yawDeg(), desiredYawDeg));
        } else if (runHeld) {
            // corrida parada: o corpo acompanha a câmera (é o comportamento da mira de corrida), e não corre
            desiredYawDeg = camYawDeg;
            body.turnToward(dt, camYawDeg, turnDps);
            alignDeg = Math.abs(BodyFacing.shortestDeltaDeg(body.yawDeg(), camYawDeg));
        } else {
            desiredYawDeg = body.yawDeg();
            alignDeg = 0f;
        }

        float align = alignFactor(alignDeg);
        boolean run = runHeld && canRun && !aiming;
        boolean startRun = !moving && run;          // CORRER sem analógico: corre na direção da câmera
        boolean translating = (moving || startRun) && align > 0f;
        if (moving && !translating) {
            kind = Kind.TURNING;
            speedMs = 0f;
            return;
        }
        if (!translating) {
            kind = Kind.IDLE;
            speedMs = 0f;
            return;
        }
        float base = run ? RUN_MS : WALK_MS;
        float factor = postureSpeedFactor * (aiming ? AIM_WALK_FACTOR : 1f);
        float intensity = moving ? mag : 1f;
        speedMs = base * intensity * align * factor;
        kind = run ? Kind.RUN : Kind.WALK;
    }

    /** 1 até ALIGN_START, cai linearmente até 0 em ALIGN_END, 0 acima. */
    static float alignFactor(float errDeg) {
        if (errDeg <= ALIGN_START_DEG) return 1f;
        if (errDeg >= ALIGN_END_DEG) return 0f;
        return (ALIGN_END_DEG - errDeg) / (ALIGN_END_DEG - ALIGN_START_DEG);
    }
}
