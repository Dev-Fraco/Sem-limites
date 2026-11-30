package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

/**
 * Movimento do jogador no chão contra caixas do cenário. O jogador é um círculo (raio fixo) no plano XZ.
 * Cada eixo é resolvido separadamente, então o jogador desliza ao longo das paredes. Se o passo levar o
 * círculo para dentro de uma caixa, ele volta pela face por onde entrou.
 */
public final class CircleMover {
    private final float radius;

    public CircleMover(float radius) {
        if (radius <= 0f) throw new IllegalArgumentException();
        this.radius = radius;
    }

    /**
     * Move {@code pos} por (dx, dz) contra as caixas. Altera {@code pos} e devolve o mesmo objeto.
     * Movimentos longos são divididos em sub-passos menores que o raio, para não atravessar uma parede fina.
     */
    public Vector3 move(Vector3 pos, float dx, float dz, Colliders colliders) {
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        int steps = Math.max(1, (int) Math.ceil(len / (radius * 0.5f)));
        for (int i = 0; i < steps; i++) {
            moveOnce(pos, dx / steps, dz / steps, colliders);
        }
        return pos;
    }

    private void moveOnce(Vector3 pos, float dx, float dz, Colliders colliders) {
        float prevX = pos.x, prevZ = pos.z;
        pos.x += dx;
        for (BoundingBox b : colliders.boxes()) {
            float minX = b.min.x - radius, maxX = b.max.x + radius;
            float minZ = b.min.z - radius, maxZ = b.max.z + radius;
            if (pos.x <= minX || pos.x >= maxX || pos.z <= minZ || pos.z >= maxZ) continue;
            if (prevX <= minX) pos.x = minX;
            else if (prevX >= maxX) pos.x = maxX;
            else pos.x = (pos.x - minX) < (maxX - pos.x) ? minX : maxX;
        }
        prevX = pos.x;
        pos.z += dz;
        for (BoundingBox b : colliders.boxes()) {
            float minX = b.min.x - radius, maxX = b.max.x + radius;
            float minZ = b.min.z - radius, maxZ = b.max.z + radius;
            if (pos.x <= minX || pos.x >= maxX || pos.z <= minZ || pos.z >= maxZ) continue;
            if (prevZ <= minZ) pos.z = minZ;
            else if (prevZ >= maxZ) pos.z = maxZ;
            else pos.z = (pos.z - minZ) < (maxZ - pos.z) ? minZ : maxZ;
        }
    }
}
