package com.semlimites.ik;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * IK de dois ossos (braço: ombro, cotovelo, punho), em geometria pura, sem estado.
 *
 * O punho é levado ao alvo se estiver ao alcance. Fora do alcance, o alvo é puxado para dentro do limite (o braço
 * não estica além do comprimento). Dentro do alcance, o ângulo interno do cotovelo é limitado a
 * [MIN_ELBOW_DEG, MAX_ELBOW_DEG], para o cotovelo não dobrar além do natural nem ficar reto demais.
 * O plano de dobra é escolhido pelo vetor "pole": o cotovelo fica do lado dele.
 */
public final class TwoBoneIK {
    /** Ângulo interno mínimo do cotovelo (graus): 180 = braço reto. */
    public static final float MIN_ELBOW_DEG = 25f;
    /** Ângulo interno máximo do cotovelo (graus). */
    public static final float MAX_ELBOW_DEG = 170f;

    private TwoBoneIK() {}

    /**
     * @param root    posição do ombro (início do braço)
     * @param target  onde o punho deve ficar
     * @param l1      comprimento do braço (ombro até cotovelo), > 0
     * @param l2      comprimento do antebraço (cotovelo até punho), > 0
     * @param pole    direção aproximada para onde o cotovelo aponta (não precisa ser unitária)
     * @param elbowOut recebe a posição do cotovelo
     * @param handOut  recebe a posição do punho alcançada (igual ao alvo se estiver ao alcance)
     * @return distância entre ombro e punho alcançada, depois dos limites
     */
    public static float solve(Vector3 root, Vector3 target, float l1, float l2, Vector3 pole,
                              Vector3 elbowOut, Vector3 handOut) {
        if (l1 <= 0f || l2 <= 0f) throw new IllegalArgumentException("comprimentos devem ser positivos");
        Vector3 d = new Vector3(target).sub(root);
        float dist = d.len();
        if (dist < 1e-6f) {
            // alvo exatamente no ombro: não há direção; o braço fica estendido na direção do pole
            Vector3 p = new Vector3(pole).nor();
            elbowOut.set(root).mulAdd(p, l1);
            handOut.set(root).mulAdd(p, l1 + l2);
            return 0f;
        }
        Vector3 dir = new Vector3(d).scl(1f / dist);

        float dMin = reachFor(l1, l2, MIN_ELBOW_DEG);   // cotovelo mais fechado (ângulo interno pequeno)
        float dMax = reachFor(l1, l2, MAX_ELBOW_DEG);   // cotovelo mais aberto (quase reto)
        float reach = MathUtils.clamp(dist, dMin, dMax);

        // ângulo entre o braço e a direção ombro→punho (lei dos cossenos)
        float cosA = (l1 * l1 + reach * reach - l2 * l2) / (2f * l1 * reach);
        float sinA = (float) Math.sqrt(Math.max(0f, 1f - cosA * cosA));

        // eixo perpendicular à direção, no plano definido pelo pole
        Vector3 perp = new Vector3(pole).mulAdd(dir, -pole.dot(dir));
        if (perp.len2() < 1e-10f) {
            perp.set(0f, 1f, 0f).mulAdd(dir, -dir.y);   // pole paralelo ao braço: usa "para cima" como referência
            if (perp.len2() < 1e-10f) perp.set(1f, 0f, 0f).mulAdd(dir, -dir.x);
        }
        perp.nor();

        elbowOut.set(root).mulAdd(dir, l1 * cosA).mulAdd(perp, l1 * sinA);
        handOut.set(root).mulAdd(dir, reach);
        return reach;
    }

    /** Distância ombro–punho para um ângulo interno do cotovelo (graus). */
    static float reachFor(float l1, float l2, float elbowDeg) {
        double c = Math.cos(Math.toRadians(elbowDeg));
        return (float) Math.sqrt(Math.max(0.0, l1 * l1 + l2 * l2 - 2.0 * l1 * l2 * c));
    }
}
