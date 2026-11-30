package com.semlimites.camera;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Câmera de terceira pessoa em órbita: gira em torno de um pivô (o jogador) com yaw e pitch, a uma distância.
 * Pitch positivo = olhando para baixo. O giro é separado do corpo: o jogador pode girar a câmera sem girar o
 * personagem.
 */
public final class ThirdPersonRig {
    /**
     * Inclinação mínima (olhando de baixo para cima). A posição da câmera é {@code pivô + sen(pitch) × distância}:
     * com -10° e a distância máxima (6 m) a câmera fica a ~0,46 m do chão (com -40° ela ficava abaixo do piso).
     */
    /**
     * Limites verticais. Negativo = olhando para cima (céu, horizonte); positivo = olhando para baixo (pés, terreno).
     * Olhar muito para cima baixa a câmera: a distância é reduzida para que a câmera nunca fique abaixo de
     * {@link #FLOOR_CLEARANCE_M} do chão (ver {@link #floorLimitM}).
     */
    public static final float MIN_PITCH_DEG = -30f;
    public static final float MAX_PITCH_DEG = 80f;
    /** Altura mínima da lente acima do chão (m). */
    public static final float FLOOR_CLEARANCE_M = 0.35f;
    /** Deslocamento lateral padrão do ombro (m), para a direita do corpo. */
    public static final float SHOULDER_OFFSET_DEFAULT_M = 0.30f;
    public static final float SHOULDER_OFFSET_MAX_M = 0.6f;
    public static final float MIN_DISTANCE_M = 1.5f;
    public static final float MAX_DISTANCE_M = 6f;

    private float yawDeg;
    private float pitchDeg;
    private float distanceM = 3.2f;

    public void rotate(float dYawDeg, float dPitchDeg) {
        yawDeg = wrap(yawDeg + dYawDeg);
        pitchDeg = MathUtils.clamp(pitchDeg + dPitchDeg, MIN_PITCH_DEG, MAX_PITCH_DEG);
    }

    private float shoulderOffsetM = SHOULDER_OFFSET_DEFAULT_M;

    /** Deslocamento lateral da câmera para a direita do personagem (m), limitado a [0, {@link #SHOULDER_OFFSET_MAX_M}]. */
    public void setShoulderOffsetM(float m) {
        shoulderOffsetM = MathUtils.clamp(m, 0f, SHOULDER_OFFSET_MAX_M);
    }

    public float shoulderOffsetM() { return shoulderOffsetM; }

    /**
     * Origem da câmera (de onde o raio da câmera sai): o pivô deslocado {@link #shoulderOffsetM()} no eixo direito
     * do personagem. {@code rightFlat} é o vetor à direita do corpo (horizontal, unitário).
     */
    public Vector3 aimOrigin(Vector3 pivot, Vector3 rightFlat, Vector3 out) {
        return out.set(pivot).mulAdd(rightFlat, shoulderOffsetM);
    }

    /**
     * Distância máxima da câmera ao pivô para que a lente fique acima de {@link #FLOOR_CLEARANCE_M}. Olhando para
     * baixo (pitch positivo) não há limite; olhando para cima a câmera está abaixo do pivô e a distância é limitada.
     */
    public float floorLimitM(float eyeY) {
        float sinP = MathUtils.sin(MathUtils.degreesToRadians * pitchDeg);
        if (sinP >= 0f) return MAX_DISTANCE_M;
        float room = eyeY - FLOOR_CLEARANCE_M;
        return MathUtils.clamp(room / -sinP, 0f, MAX_DISTANCE_M);
    }

    /** Define a orientação (usado pelo coordenador de mira, que já resolveu o arrasto e a assistência). */
    public void setOrientation(float yawDeg, float pitchDeg) {
        yawDeg = wrap(yawDeg);
        pitchDeg = MathUtils.clamp(pitchDeg, MIN_PITCH_DEG, MAX_PITCH_DEG);
        this.yawDeg = yawDeg;
        this.pitchDeg = pitchDeg;
    }

    public void zoom(float dDistanceM) {
        distanceM = MathUtils.clamp(distanceM + dDistanceM, MIN_DISTANCE_M, MAX_DISTANCE_M);
    }

    public float yawDeg() { return yawDeg; }
    public float pitchDeg() { return pitchDeg; }
    public float distanceM() { return distanceM; }

    private float kickPitchDeg, kickYawDeg;

    /**
     * Coice do disparo, somado só à direção de visão (3D): a mira sobe e desvia, e o tiro segue a mira. Não altera a
     * orientação de movimento nem os limites de {@link #rotate}.
     */
    public void setKick(float pitchDeg, float yawDeg) {
        kickPitchDeg = pitchDeg;
        kickYawDeg = yawDeg;
    }

    /** Direção para onde a câmera olha (vetor unitário), com o coice do disparo. */
    public Vector3 forward(Vector3 out) {
        float y = MathUtils.degreesToRadians * (yawDeg + kickYawDeg);
        float p = MathUtils.degreesToRadians * (pitchDeg + kickPitchDeg);
        return out.set(MathUtils.sin(y) * MathUtils.cos(p), -MathUtils.sin(p), MathUtils.cos(y) * MathUtils.cos(p));
    }

    /**
     * Horizontal à direita da câmera (para o joystick andar em relação à câmera). É {@code forwardFlat × up}: com yaw 0
     * a câmera olha para +Z e a direita é -X (o personagem tem o ombro direito em -X no modelo).
     */
    public Vector3 rightFlat(Vector3 out) {
        float y = MathUtils.degreesToRadians * yawDeg;
        return out.set(-MathUtils.cos(y), 0f, MathUtils.sin(y));
    }

    /** Horizontal para a frente da câmera (sem inclinação). */
    public Vector3 forwardFlat(Vector3 out) {
        float y = MathUtils.degreesToRadians * yawDeg;
        return out.set(MathUtils.sin(y), 0f, MathUtils.cos(y));
    }

    /** Posição da câmera: atrás do pivô, na direção oposta à mira, a {@link #distanceM()}. */
    public Vector3 cameraPosition(Vector3 pivot, Vector3 out) {
        return cameraPosition(pivot, distanceM, out);
    }

    /** Posição da câmera a uma distância dada (já resolvida contra paredes, ver {@link CameraCollision}). */
    public Vector3 cameraPosition(Vector3 pivot, float distance, Vector3 out) {
        float d = Math.min(distance, floorLimitM(pivot.y));    // nunca abaixo do chão
        forward(out);
        return out.scl(-d).add(pivot);
    }

    static float wrap(float deg) {
        float d = deg % 360f;
        return d < 0f ? d + 360f : d;
    }
}
