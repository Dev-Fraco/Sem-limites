package com.semlimites.camera;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Orientação horizontal do personagem (o corpo), separada da câmera.
 *
 * Sem o botão de correr, o corpo não gira: a câmera pode dar a volta inteira sem arrastar o personagem.
 * Com o botão de correr, o corpo passa a seguir o yaw da câmera: pelo caminho mais curto (nunca dá a volta
 * contrária), com velocidade angular limitada ({@link #TURN_MAX_DPS}) e com aproximação suave ({@link #FOLLOW_RATE}).
 * Ao soltar o botão o corpo fica onde está.
 *
 * Yaw segue o mesmo referencial de {@link ThirdPersonRig}: 0 = olhando para +Z; cresce para a direita da câmera.
 */
public final class BodyFacing {
    /** Velocidade angular máxima do corpo ao seguir a câmera (graus por segundo). */
    public static final float TURN_MAX_DPS = 360f;
    /** Taxa da aproximação suave (1/s): o corpo desacelera ao se aproximar do yaw da câmera. */
    public static final float FOLLOW_RATE = 8f;

    private float yawDeg;

    public BodyFacing(float yawDeg) {
        this.yawDeg = ThirdPersonRig.wrap(yawDeg);
    }

    public float yawDeg() { return yawDeg; }

    /**
     * Um quadro. Só gira com {@code sprintHeld}: a rotação não depende da velocidade do personagem, só do botão.
     */
    public void update(float dt, float cameraYawDeg, boolean sprintHeld) {
        if (!sprintHeld) return;
        float delta = shortestDeltaDeg(yawDeg, cameraYawDeg);
        float step = delta * (1f - (float) Math.exp(-FOLLOW_RATE * Math.max(dt, 0f)));
        float limit = TURN_MAX_DPS * Math.max(dt, 0f);
        yawDeg = ThirdPersonRig.wrap(yawDeg + MathUtils.clamp(step, -limit, limit));
    }

    /**
     * Gira o corpo até {@code targetDeg} pelo menor caminho, com velocidade angular constante de {@code rateDps}
     * graus por segundo. Não depende de nenhum botão: quem chama decide quando o corpo deve virar.
     */
    public void turnToward(float dt, float targetDeg, float rateDps) {
        float delta = shortestDeltaDeg(yawDeg, targetDeg);
        float limit = Math.max(rateDps, 0f) * Math.max(dt, 0f);
        yawDeg = ThirdPersonRig.wrap(yawDeg + MathUtils.clamp(delta, -limit, limit));
    }

    /** Horizontal para a frente do corpo. */
    public Vector3 forwardFlat(Vector3 out) {
        float y = MathUtils.degreesToRadians * yawDeg;
        return out.set(MathUtils.sin(y), 0f, MathUtils.cos(y));
    }

    /** Horizontal à direita do corpo. Mesma convenção de {@link ThirdPersonRig#rightFlat}. */
    public Vector3 rightFlat(Vector3 out) {
        float y = MathUtils.degreesToRadians * yawDeg;
        return out.set(-MathUtils.cos(y), 0f, MathUtils.sin(y));
    }

    /** Diferença angular com sinal, pelo caminho mais curto, em (-180, 180]. */
    public static float shortestDeltaDeg(float from, float to) {
        float d = (to - from) % 360f;
        if (d > 180f) d -= 360f;
        else if (d <= -180f) d += 360f;
        return d;
    }
}
