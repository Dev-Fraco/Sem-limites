package com.semlimites.combat;

import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.semlimites.world.Colliders;

/**
 * Resolve um tiro (raio instantâneo) contra o cenário e o alvo. Se uma parede estiver antes do alvo, o tiro
 * para na parede: o alvo atrás dela não é atingido.
 */
public final class ShotResolver {
    public enum Kind { MISS, WORLD, BODY }

    public static final class Result {
        public final Kind kind;
        public final float distance;
        public final Vector3 point;
        public final BodyRegion region;

        Result(Kind kind, float distance, Vector3 point, BodyRegion region) {
            this.kind = kind;
            this.distance = distance;
            this.point = point;
            this.region = region;
        }
    }

    private ShotResolver() {}

    /**
     * Tiro contra cápsulas (hitboxes do esqueleto). Vale a cápsula mais próxima, desde que esteja antes da parede
     * mais próxima. Parede no caminho = WORLD, mesmo que o alvo esteja atrás dela.
     */
    public static Result resolveCapsules(Ray ray, float range, Colliders world, java.util.List<Capsule> capsules) {
        float worldDist = world.raycast(ray, range);
        float best = Float.NaN;
        BodyRegion region = null;
        for (Capsule c : capsules) {
            float t = c.raycast(ray.origin, ray.direction);
            if (Float.isNaN(t) || t > range) continue;
            if (Float.isNaN(best) || t < best) {
                best = t;
                region = c.region;
            }
        }
        if (!Float.isNaN(best) && best <= worldDist) {
            return new Result(Kind.BODY, best, new Vector3(ray.origin).mulAdd(ray.direction, best), region);
        }
        if (worldDist < range) {
            return new Result(Kind.WORLD, worldDist, new Vector3(ray.origin).mulAdd(ray.direction, worldDist), null);
        }
        return new Result(Kind.MISS, range, new Vector3(ray.origin).mulAdd(ray.direction, range), null);
    }

    /**
     * Trecho livre entre a boca do cano e o ponto de mira. Devolve o ponto onde o tiro para: o próprio {@code end} se
     * o caminho está livre, ou o ponto da primeira parede se houver uma entre a boca e o alvo. Quando a parede bloqueia,
     * o alvo não é atingido (o chamador decide com {@link #muzzleBlocked}).
     */
    public static Vector3 muzzleClearance(Vector3 muzzle, Vector3 end, Colliders world, Vector3 out) {
        out.set(end);
        Vector3 seg = new Vector3(end).sub(muzzle);
        float len = seg.len();
        if (len <= 1e-4f) return out;
        seg.scl(1f / len);
        float d = world.raycast(new Ray(new Vector3(muzzle), seg), len);
        if (d < len - 0.02f) out.set(muzzle).mulAdd(seg, Math.max(0f, d));
        return out;
    }

    /** Verdadeiro se uma parede bloqueia o caminho da boca até o ponto de mira. */
    public static boolean muzzleBlocked(Vector3 muzzle, Vector3 end, Colliders world) {
        Vector3 seg = new Vector3(end).sub(muzzle);
        float len = seg.len();
        if (len <= 1e-4f) return false;
        seg.scl(1f / len);
        return world.raycast(new Ray(new Vector3(muzzle), seg), len) < len - 0.02f;
    }

    public static Result resolve(Ray ray, float range, Colliders world, HitboxSet target, Vector3 targetAt) {
        float worldDist = world.raycast(ray, range);
        HitboxSet.Hit hit = target == null ? null : target.raycast(ray, targetAt, Math.min(range, worldDist));
        if (hit != null) {
            return new Result(Kind.BODY, hit.distance, hit.point, hit.region);
        }
        if (worldDist < range) {
            return new Result(Kind.WORLD, worldDist, new Vector3(ray.origin).mulAdd(ray.direction, worldDist), null);
        }
        return new Result(Kind.MISS, range, new Vector3(ray.origin).mulAdd(ray.direction, range), null);
    }
}
