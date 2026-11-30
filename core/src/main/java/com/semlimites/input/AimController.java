package com.semlimites.input;

import com.semlimites.weapons.WeaponCatalog;

/**
 * Converte o arrasto do dedo em giro (yaw) e subida/descida (pitch) da mira, em graus por quadro.
 *
 * Entrada: pixels no MESMO sinal do yaw/pitch da câmera (o {@link com.semlimites.hud.HudInput} já entrega assim: dedo
 * para a direita dá yaw negativo; dedo para baixo dá pitch positivo).
 *
 * Suavização: o arrasto entra num acumulador e sai aos poucos (nenhum movimento se perde, só chega distribuído em
 * alguns quadros), o que deixa o "puxar para cima" preciso e sem tremido. A escala é normalizada pela altura da tela,
 * então um mesmo gesto dá o mesmo ângulo em qualquer aparelho.
 */
public final class AimController {
    /** Radianos por altura de tela arrastada, com sensibilidade 100% (valor do sistema de mira enviado). */
    public static final float BASE_RAD_PER_SCREEN = 4.0f;
    private static final float DEG_PER_RAD = (float) (180.0 / Math.PI);

    private float pendYaw, pendPitch;      // pixels ainda não aplicados
    private float yawDeg, pitchDeg;        // resultado deste quadro (graus)

    /** Entrada deste quadro (acumulada até o próximo {@link #update}). */
    public void addPixels(float yawPx, float pitchPx) {
        pendYaw += yawPx;
        pendPitch += pitchPx;
    }

    /**
     * Um quadro. Depois, {@link #yawDeg()} e {@link #pitchDeg()} dão o giro deste quadro.
     *
     * @param screenH altura da tela (px), para normalizar a escala
     * @param aiming  mirando (MIRAR pressionado)
     * @param sight   categoria da mira em uso (só vale ao mirar)
     * @param weapon  categoria da arma em uso
     * @param firing  atirando: vale só X e Y, a geral não
     */
    public void update(float dt, float screenH, Sensitivity s, boolean aiming, Sensitivity.Category sight,
                       WeaponCatalog.Category weapon, boolean firing) {
        float frac = s.smoothing <= 0.001f ? 1f : 1f - (float) Math.pow(s.smoothing, Math.max(dt, 1e-4f) * 30f);
        float ox = pendYaw * frac, oy = pendPitch * frac;
        pendYaw -= ox;
        pendPitch -= oy;
        if (Math.abs(pendYaw) < 0.01f) pendYaw = 0f;
        if (Math.abs(pendPitch) < 0.01f) pendPitch = 0f;

        float geral = firing ? 1f : s.multiplier(Sensitivity.Category.GERAL);
        float mira = aiming && sight != Sensitivity.Category.GERAL ? s.multiplier(sight) : 1f;
        float k = BASE_RAD_PER_SCREEN * DEG_PER_RAD / Math.max(1f, screenH) * geral * mira * s.weaponCategory(weapon);
        float sx = firing ? s.fireX : 1f, sy = firing ? s.fireY : 1f;
        yawDeg = ox * k * s.horizontal * sx;
        pitchDeg = oy * k * s.vertical * sy;
    }

    /** Giro horizontal deste quadro (graus; + = câmera para a esquerda, como o yaw do rig). */
    public float yawDeg() { return yawDeg; }

    /** Subida/descida deste quadro (graus; + = olhando para baixo, como o pitch do rig). */
    public float pitchDeg() { return pitchDeg; }

    public void clear() {
        pendYaw = pendPitch = 0f;
        yawDeg = pitchDeg = 0f;
    }
}
