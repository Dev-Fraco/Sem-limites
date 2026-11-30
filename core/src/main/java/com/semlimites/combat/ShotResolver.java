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
