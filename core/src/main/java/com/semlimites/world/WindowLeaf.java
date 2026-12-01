package com.semlimites.world;

import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.Vector3;

/**
 * Uma portinhola da janela da muralha. Gira em torno de uma dobradiça (eixo vertical), de 0 (fechada, no plano da
 * parede) a 90 graus (aberta, para dentro da muralha). Cada folha tem animação e atraso próprios, então as duas
 * abrem de forma independente.
 *
 * Coordenadas: a dobradiça fica em (hingeX, hingeZ) do mundo, na base da janela (bottomY). A folha se estende de
 * {@code dirX * width} a partir da dobradiça, com espessura {@code thickness}, e tem altura {@code height}.
 */
public final class WindowLeaf {
    public static final float OPEN_TIME_S = 0.6f;

    private final float hingeX;
    private final float hingeZ;
    private final float bottomY;
    private final float width;
    private final float height;
    private final float thickness;
    private final float dirX;       // +1: a folha vai para +X a partir da dobradiça; -1: para -X
    private final float side;       // +1 ou -1: sentido de rotação (escolhido para abrir para dentro)
    private final float delayS;     // atraso antes de começar a mover, depois de cada comando

    private boolean wantOpen;
    private float progress;         // 0 fechada .. 1 aberta
    private float delayLeft;

    public WindowLeaf(float hingeX, float hingeZ, float bottomY, float width, float height, float thickness,
                      float dirX, float side, float delayS) {
        this.hingeX = hingeX;
        this.hingeZ = hingeZ;
        this.bottomY = bottomY;
        this.width = width;
        this.height = height;
        this.thickness = thickness;
        this.dirX = dirX;
        this.side = side;
        this.delayS = delayS;
    }

    /** Pede para abrir ou fechar. Sem efeito se já estiver nesse estado. */
    public void setOpen(boolean open) {
        if (open == wantOpen) return;
        wantOpen = open;
        delayLeft = delayS;
    }

    public boolean wantsOpen() { return wantOpen; }

    /** Verdadeiro quando a folha chegou ao fim da abertura. */
    public boolean fullyOpen() { return wantOpen && progress >= 1f; }

    /** Verdadeiro quando a folha chegou ao fim do fechamento. */
    public boolean fullyClosed() { return !wantOpen && progress <= 0f; }

    public float progress() { return progress; }

    /** Ângulo atual em radianos (sinal de {@link #side}). */
    public float angleRad() { return progress * (float) (Math.PI / 2.0) * side; }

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
     * Fechada, é o plano da portinhola; aberta a 90 graus, é uma faixa fina ao longo do eixo Z.
     */
    public void bounds(BoundingBox out) {
        float c = (float) Math.cos(angleRad());
        float s = (float) Math.sin(angleRad());
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        float[] us = {0f, width};
        float[] vs = {-thickness / 2f, thickness / 2f};
        for (float u : us) {
            for (float v : vs) {
                float lx = dirX * u;                       // ponto local, a partir da dobradiça
                float rx = lx * c + v * s;                 // rotação em torno de Y
                float rz = -lx * s + v * c;
                float wx = hingeX + rx, wz = hingeZ + rz;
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
    public float dirX() { return dirX; }
}
