package com.semlimites.combat;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MuzzleClearanceTest {
    private static final Vector3 MUZZLE = new Vector3(0f, 1.4f, 0f);
    private static final Vector3 END = new Vector3(0f, 1.4f, 20f);

    @Test
    void caminhoLivreMantemOPontoDeMira() {
        Vector3 out = ShotResolver.muzzleClearance(MUZZLE, END, new Colliders(), new Vector3());
        assertEquals(END.z, out.z, 1e-5f);
        assertFalse(ShotResolver.muzzleBlocked(MUZZLE, END, new Colliders()));
    }

    @Test
    void paredeEntreABocaEOMiraBloqueiaEParaNaParede() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.4f, 5f, 4f, 2f, 0.4f);              // face em z = 4,8
        assertTrue(ShotResolver.muzzleBlocked(MUZZLE, END, c));
        Vector3 out = ShotResolver.muzzleClearance(MUZZLE, END, c, new Vector3());
        assertTrue(out.z < 4.9f && out.z > 4.0f, "o tiro para na parede: " + out.z);
    }

    @Test
    void paredeDepoisDoAlvoNaoBloqueia() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.4f, 25f, 4f, 2f, 0.4f);
        assertFalse(ShotResolver.muzzleBlocked(MUZZLE, END, c));
    }

    @Test
    void bocaDentroDeParedeBloqueiaTudo() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.4f, 0.1f, 4f, 2f, 0.4f);            // a boca encosta na parede
        assertTrue(ShotResolver.muzzleBlocked(MUZZLE, END, c));
    }
}
