package com.semlimites.world;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/** Caixas estáticas do cenário (paredes, coberturas). Usadas por tiros, câmera e movimento. */
public final class Colliders {
    private final List<BoundingBox> boxes = new ArrayList<>();
    private final Vector3 hit = new Vector3();

    /** Caixa centrada em (cx, cy, cz) com tamanho (sx, sy, sz). */
    public BoundingBox addBox(float cx, float cy, float cz, float sx, float sy, float sz) {
        BoundingBox b = new BoundingBox(
                new Vector3(cx - sx / 2f, cy - sy / 2f, cz - sz / 2f),
                new Vector3(cx + sx / 2f, cy + sy / 2f, cz + sz / 2f));
        boxes.add(b);
        return b;
    }

    public List<BoundingBox> boxes() {
        return boxes;
    }

    /** Distância ao primeiro obstáculo na direção do raio, ou {@code maxDistance} se não houver nenhum. */
    public float raycast(Ray ray, float maxDistance) {
        float best = maxDistance;
        for (BoundingBox b : boxes) {
            if (!Intersector.intersectRayBounds(ray, b, hit)) continue;
            float d = hit.dst(ray.origin);
            if (d < best) best = d;
        }
        return best;
    }
}
