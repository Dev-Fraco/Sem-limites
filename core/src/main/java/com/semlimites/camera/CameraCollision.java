package com.semlimites.camera;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;

/**
 * Prevenção de clipping da câmera. Lança um raio do pivô até a posição desejada da câmera; se houver parede no
 * caminho, a câmera para antes dela (com folga). Aproxima rápido e volta devagar, para não tremer.
 */
public final class CameraCollision {
    /** Folga entre a câmera e a parede (m). */
    public static final float MARGIN_M = 0.25f;
    /**
     * Distância mínima do pivô (m). Quando o personagem está encostado numa parede, a câmera não pode ficar atrás
     * da parede: ela fica no piso, atrás da cabeça, e o personagem não é escondido (limitação documentada).
     */
    public static final float MIN_M = 0.15f;
    /** Velocidade de volta à distância normal (1/s). */
    private static final float RETURN_RATE = 3f;

    private float currentM = -1f;
    private final Ray ray = new Ray();
    private final Vector3 dir = new Vector3();

    /** Distância efetiva da câmera ao pivô, dada a distância desejada e o cenário. */
    public float resolve(float dt, Vector3 pivot, Vector3 forward, float desiredM, Colliders colliders) {
        dir.set(forward).scl(-1f);                 // do pivô para a câmera
        ray.set(pivot, dir);
        float wall = colliders.raycast(ray, desiredM);
        float target = wall < desiredM ? Math.max(MIN_M, wall - MARGIN_M) : desiredM;
        if (currentM < 0f) currentM = desiredM;
        if (target < currentM) {
            currentM = target;                      // entra na hora (sem atravessar a parede)
        } else {
            currentM += (target - currentM) * (1f - (float) Math.exp(-RETURN_RATE * dt));
        }
        currentM = MathUtils.clamp(currentM, MIN_M, desiredM);
        return currentM;
    }

    /** Distância atual (m), para testes. */
    public float currentM() {
        return currentM;
    }
}
