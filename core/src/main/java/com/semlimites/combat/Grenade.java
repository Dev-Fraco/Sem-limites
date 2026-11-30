package com.semlimites.combat;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.semlimites.world.Colliders;

/**
 * Granada: física de arremesso (gravidade, colisão com o cenário e com o chão) e explosão com dano em área.
 *
 * O dano só chega ao alvo com linha de visão: uma parede entre a explosão e o alvo o protege. A explosão não é só
 * visual: quem está no raio recebe dano pela função {@link #damageTo}.
 */
public final class Grenade {
    public static final float FUSE_S = 2.5f;
    public static final float GRAVITY = 9.8f;
    public static final float CHARGE_S = 1.2f;
    public static final float MIN_SPEED_MS = 6f;
    public static final float MAX_SPEED_MS = 16f;
    public static final float RADIUS_M = 6f;
    public static final float MAX_DAMAGE = 120f;
    private static final float MAX_STEP_S = 1f / 120f;

    private final Vector3 pos = new Vector3();
    private final Vector3 vel = new Vector3();
    private final Ray ray = new Ray();
    private final Vector3 dir = new Vector3();
    private float fuseLeftS = FUSE_S;
    private boolean landed;

    private Grenade(Vector3 origin, Vector3 velocity) {
        pos.set(origin);
        vel.set(velocity);
    }

    /**
     * Arremesso. {@code aim} é a direção (sem precisar ser unitária) e {@code charge} vai de 0 a 1 (tempo de carga).
     */
    public static Grenade throwFrom(Vector3 origin, Vector3 aim, float charge) {
        float c = MathUtils.clamp(charge, 0f, 1f);
        float speed = MathUtils.lerp(MIN_SPEED_MS, MAX_SPEED_MS, c);
        Vector3 v = new Vector3(aim).nor().scl(speed);
        return new Grenade(origin, v);
    }

    public Vector3 position() { return pos; }
    public boolean isLanded() { return landed; }
    public float fuseLeftS() { return fuseLeftS; }

    /**
     * Um passo da simulação. Devolve true no quadro em que a granada explode (o fusível acabou).
     */
    public boolean update(float dt, Colliders colliders) {
        float left = Math.max(dt, 0f);
        while (left > 0f) {
            float h = Math.min(left, MAX_STEP_S);
            step(h, colliders);
            left -= h;
        }
        fuseLeftS -= dt;
        return fuseLeftS <= 0f;
    }

    private void step(float h, Colliders colliders) {
        if (landed) return;
        vel.y -= GRAVITY * h;
        float len = vel.len() * h;
        if (len <= 0f) return;
        dir.set(vel).nor();
        ray.set(pos, dir);
        float wall = colliders.raycast(ray, len);
        if (wall < len) {
            pos.mulAdd(dir, Math.max(0f, wall - 0.02f));
            stop();
            return;
        }
        Vector3 next = new Vector3(pos).mulAdd(vel, h);
        if (next.y <= 0f) {
            float t = pos.y / (pos.y - next.y);          // onde a trajetória toca o chão
            pos.set(pos).mulAdd(vel, h * t);
            pos.y = 0f;
            stop();
            return;
        }
        pos.set(next);
    }

    private void stop() {
        vel.setZero();
        landed = true;
    }

    /** Dano de uma explosão a {@code distM} do centro: linear, de {@link #MAX_DAMAGE} no centro até zero no raio. */
    public static float damageAt(float distM) {
        if (distM >= RADIUS_M) return 0f;
        return MAX_DAMAGE * (1f - Math.max(0f, distM) / RADIUS_M);
    }

    /**
     * Dano que a explosão em {@code center} causa ao alvo em {@code target}, com linha de visão.
     */
    public static float damageTo(Vector3 center, Vector3 target, Colliders colliders) {
        Vector3 d = new Vector3(target).sub(center);
        float dist = d.len();
        if (dist >= RADIUS_M || dist <= 1e-5f) return dist <= 1e-5f ? MAX_DAMAGE : 0f;
        Ray r = new Ray(new Vector3(center), d.scl(1f / dist));
        if (colliders.raycast(r, dist) < dist - 0.05f) return 0f;   // parede entre a explosão e o alvo
        return damageAt(dist);
    }
}
