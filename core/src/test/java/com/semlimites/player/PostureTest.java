package com.semlimites.player;

import com.semlimites.player.Posture.Stance;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostureTest {
    @Test
    void agacharAlternaEVaiDeDeitadoParaAgachado() {
        Posture p = new Posture();
        assertTrue(p.toggleCrouch(false));
        assertEquals(Stance.CROUCH, p.stance());
        assertTrue(p.toggleCrouch(false));
        assertEquals(Stance.STAND, p.stance());
        p.toggleProne(false);
        p.toggleCrouch(false);
        assertEquals(Stance.CROUCH, p.stance(), "deitado, agachar leva a agachado");
    }

    @Test
    void naoMudaDePosturaNoAr() {
        Posture p = new Posture();
        assertFalse(p.toggleCrouch(true));
        assertFalse(p.toggleProne(true));
        assertEquals(Stance.STAND, p.stance());
    }

    @Test
    void velocidadeEAlturaDosOlhosPorPostura() {
        Posture p = new Posture();
        assertEquals(1f, p.speedFactor(), 1e-6f);
        assertTrue(p.canRun());
        p.toggleCrouch(false);
        assertEquals(0.5f, p.speedFactor(), 1e-6f);
        assertFalse(p.canRun(), "não corre agachado");
        p.toggleProne(false);
        assertEquals(0.25f, p.speedFactor(), 1e-6f);
        for (int i = 0; i < 600; i++) p.update(1f / 60f);
        assertEquals(Posture.EYE_PRONE_M, p.eyeM(), 1e-3f, "os olhos descem gradualmente até a altura deitada");
    }
}
