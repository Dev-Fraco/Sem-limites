package com.semlimites.ik;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TwoBoneIKTest {
    private static final float L1 = 0.28f, L2 = 0.285f;
    private static final Vector3 ROOT = new Vector3(0.2f, 1.5f, 0f);
    private static final Vector3 POLE_BACK_DOWN = new Vector3(0.3f, -1f, -0.5f);

    private static float elbowAngleDeg(Vector3 elbow, Vector3 hand) {
        Vector3 a = new Vector3(ROOT).sub(elbow).nor();
        Vector3 b = new Vector3(hand).sub(elbow).nor();
        return (float) Math.toDegrees(Math.acos(Math.max(-1f, Math.min(1f, a.dot(b)))));
    }

    @Test
    void alvoAoAlcanceMantemComprimentosEAtingeOPunho() {
        Vector3 target = new Vector3(0.0f, 1.2f, 0.3f);
        Vector3 elbow = new Vector3(), hand = new Vector3();
        TwoBoneIK.solve(ROOT, target, L1, L2, POLE_BACK_DOWN, elbow, hand);
        assertEquals(0f, hand.dst(target), 1e-4f, "punho deve chegar ao alvo");
        assertEquals(L1, elbow.dst(ROOT), 1e-4f, "comprimento do braço preservado");
        assertEquals(L2, hand.dst(elbow), 1e-4f, "comprimento do antebraço preservado");
    }

    @Test
    void cotoveloFicaDoLadoDoPole() {
        Vector3 target = new Vector3(0.0f, 1.2f, 0.3f);
        Vector3 elbow = new Vector3(), hand = new Vector3();
        TwoBoneIK.solve(ROOT, target, L1, L2, POLE_BACK_DOWN, elbow, hand);
        Vector3 dir = new Vector3(target).sub(ROOT).nor();
        Vector3 offset = new Vector3(elbow).sub(ROOT);
        Vector3 perp = new Vector3(offset).mulAdd(dir, -offset.dot(dir));
        assertTrue(perp.dot(POLE_BACK_DOWN) > 0f, "cotovelo deve apontar para o pole, não para o lado oposto");
    }

    @Test
    void alvoForaDeAlcanceEstendeOBracoNoLimite() {
        Vector3 far = new Vector3(0f, 1.2f, 3f);
        Vector3 elbow = new Vector3(), hand = new Vector3();
        float reach = TwoBoneIK.solve(ROOT, far, L1, L2, POLE_BACK_DOWN, elbow, hand);
        assertTrue(reach < ROOT.dst(far), "distância deve ser limitada ao alcance");
        assertEquals(reach, ROOT.dst(hand), 1e-4f);
        assertTrue(reach <= L1 + L2 + 1e-4f, "nunca passa do comprimento total do braço");
        // o punho fica na direção do alvo
        Vector3 toTarget = new Vector3(far).sub(ROOT).nor();
        Vector3 toHand = new Vector3(hand).sub(ROOT).nor();
        assertEquals(1f, toTarget.dot(toHand), 1e-4f);
    }

    @Test
    void cotoveloNuncaDobraAlemDoLimiteNemFicaRetoDemais() {
        // alvos em vários pontos dentro do alcance: o ângulo interno do cotovelo deve ficar nos limites
        float[][] targets = {{0.0f, 1.2f, 0.25f}, {-0.1f, 1.35f, 0.35f}, {0.1f, 1.1f, 0.05f}, {0.2f, 1.45f, 0.6f}};
        for (float[] t : targets) {
            Vector3 elbow = new Vector3(), hand = new Vector3();
            TwoBoneIK.solve(ROOT, new Vector3(t[0], t[1], t[2]), L1, L2, POLE_BACK_DOWN, elbow, hand);
            float ang = elbowAngleDeg(elbow, hand);
            assertTrue(ang >= TwoBoneIK.MIN_ELBOW_DEG - 0.5f && ang <= TwoBoneIK.MAX_ELBOW_DEG + 0.5f,
                    "ângulo do cotovelo fora dos limites: " + ang);
        }
    }

    @Test
    void alvoMuitoPertoEMantidoNoLimiteDeDobra() {
        Vector3 near = new Vector3(ROOT).mulAdd(new Vector3(0f, -1f, 0f), 0.05f);
        Vector3 elbow = new Vector3(), hand = new Vector3();
        float reach = TwoBoneIK.solve(ROOT, near, L1, L2, POLE_BACK_DOWN, elbow, hand);
        assertTrue(reach > 0.05f, "o punho não pode colapsar no ombro");
        assertTrue(elbowAngleDeg(elbow, hand) >= TwoBoneIK.MIN_ELBOW_DEG - 0.5f);
    }
}
