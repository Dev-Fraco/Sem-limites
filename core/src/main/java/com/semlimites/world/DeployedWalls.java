package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Paredes de proteção implantadas pelo jogador. Cada parede vira uma caixa do cenário ({@link Colliders}), então bloqueia
 * tiros, câmera e movimento como as coberturas.
 *
 * A parede fica à frente do jogador, alinhada ao eixo cardeal mais próximo da frente do corpo (a caixa é
 * axis-aligned; um ângulo qualquer não seria representado com exatidão). Limite de {@link #MAX_ACTIVE} paredes
 * na sala. Não é implantada sobre outro obstáculo, dentro da arena fora da área, nem sobre o jogador.
 */
public final class DeployedWalls {
    public static final float WIDTH_M = 2.6f;
    public static final float HEIGHT_M = 1.6f;
    public static final float DEPTH_M = 0.35f;
    public static final float REACH_M = 1.9f;
    public static final float PLAYER_RADIUS_M = 0.45f;
    public static final int MAX_ACTIVE = 4;

    private final Colliders colliders;
    private final float arenaHalfM;
    private final List<BoundingBox> placed = new ArrayList<>();

    public DeployedWalls(Colliders colliders, float arenaHalfM) {
        this.colliders = colliders;
        this.arenaHalfM = arenaHalfM;
    }

    public int count() { return placed.size(); }

    /**
     * Centro e orientação da parede se for implantada agora. {@code forwardX/Z} é a frente horizontal do corpo.
     * Devolve o centro (y = 0) e escreve em {@code out}; o eixo é decidido em {@link #placeAt}.
     */
    public static Vector3 spot(Vector3 playerPos, float forwardX, float forwardZ, Vector3 out) {
        out.set(playerPos);
        out.x += forwardX * REACH_M;
        out.z += forwardZ * REACH_M;
        out.y = 0f;
        return out;
    }

    /**
     * A parede se estende no eixo X quando a frente do corpo aponta mais para Z (e então é perpendicular a Z). Se a
     * frente aponta mais para X, a parede se estende em Z.
     */
    static boolean extendsAlongX(float forwardX, float forwardZ) {
        return Math.abs(forwardZ) > Math.abs(forwardX);
    }

    /** Se pode implantar a parede com centro {@code center} e frente (forwardX, forwardZ). */
    public boolean canPlace(Vector3 center, float forwardX, float forwardZ, Vector3 playerPos) {
        if (placed.size() >= MAX_ACTIVE) return false;
        float[] s = size(forwardX, forwardZ);
        float halfX = s[0] / 2f, halfZ = s[2] / 2f;
        if (Math.abs(center.x) + halfX > arenaHalfM || Math.abs(center.z) + halfZ > arenaHalfM) return false;
        float dxp = clampDist(playerPos.x, center.x - halfX, center.x + halfX);
        float dzp = clampDist(playerPos.z, center.z - halfZ, center.z + halfZ);
        if (dxp * dxp + dzp * dzp < PLAYER_RADIUS_M * PLAYER_RADIUS_M) return false;
        BoundingBox candidate = new BoundingBox(
                new Vector3(center.x - halfX, 0f, center.z - halfZ),
                new Vector3(center.x + halfX, HEIGHT_M, center.z + halfZ));
        for (BoundingBox b : colliders.boxes()) {
            if (b.intersects(candidate)) return false;
        }
        return true;
    }

    /** Implanta a parede. Devolve false se não puder (sem efeito). */
    public boolean placeAt(Vector3 center, float forwardX, float forwardZ, Vector3 playerPos) {
        if (!canPlace(center, forwardX, forwardZ, playerPos)) return false;
        float[] s = size(forwardX, forwardZ);
        BoundingBox b = colliders.addBox(center.x, HEIGHT_M / 2f, center.z, s[0], HEIGHT_M, s[2]);
        placed.add(b);
        return true;
    }

    /** Tamanho {x, y, z} da caixa para a frente dada (o mesmo valor usado no colisor e no desenho). */
    public static float[] size(float forwardX, float forwardZ) {
        if (extendsAlongX(forwardX, forwardZ)) return new float[]{WIDTH_M, HEIGHT_M, DEPTH_M};
        return new float[]{DEPTH_M, HEIGHT_M, WIDTH_M};
    }

    private static float clampDist(float p, float lo, float hi) {
        if (p < lo) return lo - p;
        if (p > hi) return p - hi;
        return 0f;
    }
}
