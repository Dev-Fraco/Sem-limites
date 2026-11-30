package com.semlimites.combat;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.combat.BodyRegion;
import com.semlimites.combat.Capsule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapsuleTest {
    /** Cápsula vertical de 0 a 1,8 m, em x=0,z=0, raio 0,15 m. */
    private static Capsule torso() {
        Capsule c = new Capsule(BodyRegion.TORSO, 0.15f);
        c.set(new Vector3(0, 0f, 0), new Vector3(0, 1.8f, 0));
        return c;
    }

    @Test
    void raioHorizontalAtingeAFaceDoCilindro() {
        float t = torso().raycast(new Vector3(-2f, 1f, 0f), new Vector3(1f, 0f, 0f));
        assertEquals(1.85f, t, 1e-4f);    // face em x = -0,15
    }

    @Test
    void raioQueErraNaoAtinge() {
        float t = torso().raycast(new Vector3(-2f, 1f, 0.5f), new Vector3(1f, 0f, 0f));
        assertTrue(Float.isNaN(t));
    }

    @Test
    void raioAcimaDaCapsulaNaoAtinge() {
        float t = torso().raycast(new Vector3(-2f, 2.2f, 0f), new Vector3(1f, 0f, 0f));
        assertTrue(Float.isNaN(t), "passa acima da extremidade (ponta da cápsula é esférica)");
    }

    @Test
    void pontaEsfericaAtingeAcimaDoSegmento() {
        float t = torso().raycast(new Vector3(-2f, 1.8f + 0.1f, 0f), new Vector3(1f, 0f, 0f));
        assertTrue(!Float.isNaN(t), "a ponta de cima tem raio 0,15 m");
    }

    @Test
    void raioDeCimaParaBaixoAtingeOTopo() {
        Vector3 d = new Vector3(0f, -1f, 0f);
        float t = torso().raycast(new Vector3(0f, 3f, 0f), d);
        assertEquals(3f - 1.8f - 0.15f, t, 1e-4f);
    }

    @Test
    void origemDentroDaCapsulaDaZero() {
        assertEquals(0f, torso().raycast(new Vector3(0f, 1f, 0f), new Vector3(1f, 0f, 0f)), 0f);
    }

    @Test
    void atrasDaOrigemNaoConta() {
        float t = torso().raycast(new Vector3(2f, 1f, 0f), new Vector3(1f, 0f, 0f));
        assertTrue(Float.isNaN(t), "alvo atrás do tiro");
    }
}
