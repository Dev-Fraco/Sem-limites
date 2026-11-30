package com.semlimites.camera;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;

import java.util.List;

/**
 * Optional fallback for static axis-aligned BoundingBox obstacles.
 * For production, prefer adapting the game's existing physics/world ray or shape cast,
 * which can filter the player and dynamic objects correctly.
 */
public final class AabbCameraCollisionResolver implements CameraCollisionResolver {
    private final List<BoundingBox> obstacles;
    private final Ray ray = new Ray(new Vector3(), new Vector3());
    private final Vector3 hitPoint = new Vector3();
    private final Vector3 direction = new Vector3();

    public AabbCameraCollisionResolver(List<BoundingBox> obstacles) {
        this.obstacles = obstacles;
    }

    @Override
    public float resolveSafeArmLength(Vector3 pivot, Vector3 desiredCameraPosition,
                                      float desiredArmLength, float padding, float probeRadius) {
        if (obstacles == null || obstacles.isEmpty() || desiredArmLength <= 0.0001f) {
            return desiredArmLength;
        }
        direction.set(desiredCameraPosition).sub(pivot).nor();
        ray.origin.set(pivot);
        ray.direction.set(direction);
        float nearest = desiredArmLength;
        for (BoundingBox box : obstacles) {
            if (box == null) continue;
            if (Intersector.intersectRayBounds(ray, box, hitPoint)) {
                float distance = pivot.dst(hitPoint) - Math.max(0.0f, padding + probeRadius);
                if (distance < nearest) nearest = distance;
            }
        }
        return Math.max(0.0f, Math.min(desiredArmLength, nearest));
    }
}
