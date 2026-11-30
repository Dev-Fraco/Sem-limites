package com.semlimites.mira;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AimCoordinatorMultiTest {
    private static final Vector3 ORIGEM = new Vector3(0f, 1.5f, 0f);

    @Test
    void controleTotalSoSomaOArrasto() {
        AimCoordinator c = new AimCoordinator();
        Vector3[] torsos = {new Vector3(0f, 1.2f, 20f), new Vector3(5f, 1.2f, 30f)};
        boolean[] vivos = {true, true};
        AimCoordinator.Result r = c.updateAlvos(1f / 60f, AimCoordinator.Mode.CONTROLE_TOTAL, false, 10f, -5f,
                1.5f, 0.5f, true, true, torsos, vivos, 2, new Colliders(), ORIGEM, 150f, 1f);
        assertEquals(11.5f, r.yawDeg, 1e-4f);
        assertEquals(-4.5f, r.pitchDeg, 1e-4f);
        assertFalse(r.assisted);
    }

    @Test
    void semAlvoVivoAMiraEhSoDoJogador() {
        AimCoordinator c = new AimCoordinator();
        Vector3[] torsos = {new Vector3(0f, 1.2f, 20f)};
        boolean[] vivos = {false};
        AimCoordinator.Result r = c.updateAlvos(1f / 60f, AimCoordinator.Mode.PADRAO, false, 0f, 0f,
                2f, 1f, true, true, torsos, vivos, 1, new Colliders(), ORIGEM, 150f, 1f);
        assertEquals(2f, r.yawDeg, 1e-4f);
        assertEquals(1f, r.pitchDeg, 1e-4f);
        assertFalse(r.locked);
    }

    @Test
    void nenhumAlvoNaoQuebra() {
        AimCoordinator c = new AimCoordinator();
        AimCoordinator.Result r = c.updateAlvos(1f / 60f, AimCoordinator.Mode.PADRAO, false, 0f, 0f,
                0f, 0f, false, false, new Vector3[0], new boolean[0], 0, new Colliders(), ORIGEM, 150f, 1f);
        assertEquals(0f, r.yawDeg, 1e-6f);
    }
}
