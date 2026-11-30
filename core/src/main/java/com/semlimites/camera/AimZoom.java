package com.semlimites.camera;

/**
 * Campo de visão da câmera na mira: fecha de {@link #FOV_NORMAL_DEG} para {@link #FOV_AIM_DEG} e volta, suave e sem
 * ultrapassar os extremos. Só o campo de visão muda: a orientação e a posição da câmera ficam com
 * {@link ThirdPersonRig}.
 */
public final class AimZoom {
    public static final float FOV_NORMAL_DEG = 67f;
    public static final float FOV_AIM_DEG = 45f;
    private static final float RATE = 10f;

    private float fovDeg = FOV_NORMAL_DEG;

    public float fovDeg() { return fovDeg; }

    public void update(float dt, boolean aiming) {
        updateTo(dt, aiming ? FOV_AIM_DEG : FOV_NORMAL_DEG);
    }

    /** Vai ao campo de visão alvo (o da mira em uso) com a mesma suavização. */
    public void updateTo(float dt, float targetFovDeg) {
        fovDeg += (targetFovDeg - fovDeg) * (1f - (float) Math.exp(-RATE * Math.max(dt, 0f)));
    }
}
