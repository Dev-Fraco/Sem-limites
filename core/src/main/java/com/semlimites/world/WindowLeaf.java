package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

/**
 * Uma portinhola da janela da muralha. Gira em torno de uma dobradiça vertical, de 0 (fechada, no plano da parede)
 * a 90 graus (aberta, para dentro). Cada folha tem animação e atraso próprios, então as duas abrem de forma independente.
 *
 * Geometria: a folha começa na dobradiça e se estende {@code width} na direção {@code e1} (fechada), com espessura
 * {@code thickness} na direção {@code e2} (a direção para onde ela abre). Ao abrir, {@code e1} gira em direção a {@code e2}.
 * {@code e1} e {@code e2} são unitários no plano horizontal (XZ).
 */
public final class WindowLeaf {
    public static final float OPEN_TIME_S = 0.6f;

    private final float hingeX, hingeZ, bottomY, width, height, thickness;
    private final float e1x, e1z, e2x, e2z;
    private final float delayS;

    private boolean wantOpen;
    private float progress;         // 0 fechada .. 1 aberta
    private float delayLeft;

    public WindowLeaf(float hingeX, float hingeZ, float e1x, float e1z, float e2x, float e2z,
                      float bottomY, float width, float height, float thickness, float delayS) {
        this.hingeX = hingeX;
        this.hingeZ = hingeZ;
        this.e1x = e1x;
        this.e1z = e1z;
        this.e2x = e2x;
        this.e2z = e2z;
        this.bottomY = bottomY;
        this.width = width;
        this.height = height;
        this.thickness = thickness;
        this.delayS = delayS;
    }

    /** Pede para abrir ou fechar. Sem efeito se já estiver nesse estado. */
    public void setOpen(boolean open) {
        if (open == wantOpen) return;
        wantOpen = open;
        delayLeft = delayS;
    }

    public boolean wantsOpen() { return wantOpen; }

    public boolean fullyOpen() { return wantOpen && progress >= 1f; }

    public boolean fullyClosed() { return !wantOpen && progress <= 0f; }

    public float progress() { return progress; }

    /** Ângulo atual, em radianos: 0 fechada, pi/2 aberta. */
    public float angleRad() { return progress * (float) (Math.PI / 2.0); }

    public void update(float dt) {
        if (delayLeft > 0f) {
            delayLeft -= dt;
            if (delayLeft > 0f) return;
            dt = -delayLeft;                      // sobra do quadro depois do atraso
            delayLeft = 0f;
        }
        float step = dt / OPEN_TIME_S;
        progress = wantOpen ? Math.min(1f, progress + step) : Math.max(0f, progress - step);
    }

    /**
     * Caixa que a folha ocupa agora (conservadora: a menor caixa alinhada aos eixos que contém os quatro cantos girados).
     * Fechada é o plano da portinhola; aberta a 90 graus é uma faixa fina na direção de {@code e2}.
     */
    public void bounds(BoundingBox out) {
        float c = (float) Math.cos(angleRad());
        float s = (float) Math.sin(angleRad());
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        float[] us = {0f, width};
        float[] vs = {-thickness / 2f, thickness / 2f};
        for (float u : us) {
            for (float v : vs) {
                float a = u * c - v * s;            // coeficiente em e1
                float b = u * s + v * c;            // coeficiente em e2
                float wx = hingeX + a * e1x + b * e2x;
                float wz = hingeZ + a * e1z + b * e2z;
                minX = Math.min(minX, wx); maxX = Math.max(maxX, wx);
                minZ = Math.min(minZ, wz); maxZ = Math.max(maxZ, wz);
            }
        }
        out.set(new Vector3(minX, bottomY, minZ), new Vector3(maxX, bottomY + height, maxZ));
    }

    public float hingeX() { return hingeX; }
    public float hingeZ() { return hingeZ; }
    public float bottomY() { return bottomY; }
    public float width() { return width; }
    public float height() { return height; }
    public float thickness() { return thickness; }
    public float e1x() { return e1x; }
    public float e1z() { return e1z; }
    public float e2x() { return e2x; }
    public float e2z() { return e2z; }
}
