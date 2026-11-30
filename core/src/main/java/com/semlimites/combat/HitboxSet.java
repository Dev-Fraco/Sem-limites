package com.semlimites.combat;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Hitboxes separadas por região, em coordenadas locais do alvo (origem nos pés, de frente para +Z).
 *
 * ATENÇÃO: o layout abaixo é TEMPORÁRIO, feito para o boneco de treino (cápsula). Quando o personagem real
 * estiver aprovado, cada volume será gerado a partir dos ossos (cabeça, tronco, braços, pernas) e este
 * construtor deixa de ser usado. A regra de classificação não muda: a região é a parte que o raio atinge
 * primeiro, nunca a altura do impacto.
 */
public final class HitboxSet {
    /** Uma parte de corpo: região e volume em coordenadas locais. */
    public static final class Part {
        public final BodyRegion region;
        public final BoundingBox local;

        Part(BodyRegion region, BoundingBox local) {
            this.region = region;
            this.local = local;
        }
    }

    /** Resultado de um raio contra o alvo. */
    public static final class Hit {
        public final BodyRegion region;
        public final float distance;
        public final Vector3 point;

        Hit(BodyRegion region, float distance, Vector3 point) {
            this.region = region;
            this.distance = distance;
            this.point = point;
        }
    }

    private final List<Part> parts;
    private final Vector3 origin = new Vector3();
    private final Vector3 scratch = new Vector3();

    private HitboxSet(List<Part> parts) {
        this.parts = parts;
    }

    /** Layout temporário do boneco de treino. Altura total 1,80 m; cabeça começa em 1,52 m. */
    public static HitboxSet trainingProxy() {
        List<Part> p = new ArrayList<>();
        p.add(box(BodyRegion.HEAD, -0.13f, 0.13f, 1.52f, 1.80f, -0.13f, 0.13f));
        p.add(box(BodyRegion.TORSO, -0.22f, 0.22f, 0.95f, 1.52f, -0.15f, 0.15f));
        p.add(box(BodyRegion.ARMS, -0.37f, -0.22f, 0.95f, 1.45f, -0.08f, 0.08f));
        p.add(box(BodyRegion.ARMS, 0.22f, 0.37f, 0.95f, 1.45f, -0.08f, 0.08f));
        p.add(box(BodyRegion.LEGS, -0.20f, -0.04f, 0.00f, 0.95f, -0.10f, 0.10f));
        p.add(box(BodyRegion.LEGS, 0.04f, 0.20f, 0.00f, 0.95f, -0.10f, 0.10f));
        return new HitboxSet(p);
    }

    private static Part box(BodyRegion r, float x0, float x1, float y0, float y1, float z0, float z1) {
        return new Part(r, new BoundingBox(new Vector3(x0, y0, z0), new Vector3(x1, y1, z1)));
    }

    public List<Part> parts() {
        return parts;
    }

    /**
     * Raio contra o alvo colocado na posição {@code at} (pés). Devolve a parte mais próxima atingida até
     * {@code maxDistance}, ou null. {@code ray} deve ter direção normalizada.
     */
    public Hit raycast(Ray ray, Vector3 at, float maxDistance) {
        origin.set(ray.origin).sub(at);
        Ray local = new Ray(origin, ray.direction);
        Hit best = null;
        for (Part part : parts) {
            scratch.set(0f, 0f, 0f);
            if (!Intersector.intersectRayBounds(local, part.local, scratch)) continue;
            float d = scratch.dst(origin);
            if (d > maxDistance) continue;
            if (best == null || d < best.distance) {
                best = new Hit(part.region, d, new Vector3(scratch).add(at));
            }
        }
        return best;
    }
}
