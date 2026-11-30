package com.semlimites.anim;

import com.semlimites.anim.LocomotionMachine.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocomotionMachineTest {
    private static final float DT = 1f / 60f;

    private static void frames(LocomotionMachine m, int n, float fwd, float lat, boolean run, boolean grounded) {
        for (int i = 0; i < n; i++) m.update(DT, fwd, lat, run, grounded, false);
    }

    @Test
    void comecaParadoEmPoseDeRepouso() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, 0f, false, true, false);
        assertEquals(State.IDLE_REST, m.state());
        assertNull(m.clipName(), "parado não usa clipe");
    }

    @Test
    void andarParaTrasUsaOWalkAoContrarioSemTocarParaFrente() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, -1.3f, 0f, false, true, false);
        assertEquals(State.WALK, m.state());
        assertEquals("walk", m.clipName());
        assertTrue(m.playbackSpeed() < 0f, "velocidade negativa: o clipe anda ao contrário: " + m.playbackSpeed());
        assertEquals(-1f, m.playbackSpeed(), 1e-4f);
    }

    @Test
    void andarComecaEVelocidadeDoClipeAcompanhaOJogador() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 1.3f, 0f, false, true, false);
        assertEquals(State.WALK, m.state());
        assertEquals("walk", m.clipName());
        assertEquals(1.0f, m.playbackSpeed(), 1e-4f, "1,3 m/s = velocidade nominal do clipe");
        m.update(DT, 2.6f, 0f, false, true, false);
        assertEquals(2.0f, m.playbackSpeed(), 1e-4f, "o dobro da velocidade toca o dobro");
    }

    @Test
    void corridaSoComAnalogicoNoMaximo() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 4.0f, 0f, false, true, false);
        assertEquals(State.WALK, m.state(), "sem pedido de corrida, anda mesmo rápido");
        m.update(DT, 4.0f, 0f, true, true, false);
        assertEquals(State.RUN, m.state());
        assertEquals("run", m.clipName());
    }

    @Test
    void soltarOAnalogicoParaDeAndarImediatamente() {
        LocomotionMachine m = new LocomotionMachine();
        frames(m, 30, 1.3f, 0f, false, true);
        assertEquals(State.WALK, m.state());
        m.update(DT, 0f, 0f, false, true, false);
        assertEquals(State.IDLE_REST, m.state(), "não continua caminhando depois de soltar");
    }

    @Test
    void strafeEsquerdaEDireitaPelaDirecaoLateral() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, -1.3f, false, true, false);
        assertEquals(State.STRAFE_LEFT, m.state());
        assertEquals("strafe_left", m.clipName());
        m.update(DT, 0f, 1.3f, false, true, false);
        assertEquals(State.STRAFE_RIGHT, m.state());
        assertEquals("strafe_right", m.clipName());
    }

    @Test
    void puloSoComChaoEDuraODuracaoDoClipe() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, 0f, false, true, true);
        assertEquals(State.JUMP, m.state());
        assertEquals("jump", m.clipName());
        int frames = 0;
        while (m.state() == State.JUMP && frames < 1000) {
            m.update(DT, 0f, 0f, false, false, false);
            frames++;
        }
        assertEquals(State.IDLE_REST, m.state());
        assertEquals(LocomotionMachine.JUMP_TIME_S, frames * DT, 0.03f, "o pulo dura o tempo do clipe");
    }

    @Test
    void puloNaoRepeteNoAr() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, 0f, false, true, true);
        for (int i = 0; i < 60; i++) m.update(DT, 0f, 0f, false, false, true);   // pulo segurado no ar
        assertEquals(State.JUMP, m.state());
        assertTrue(m.jumpProgress() > 0f);
    }

    @Test
    void andarDuranteOPuloNaoInterrompeOClipe() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, 0f, false, true, true);
        for (int i = 0; i < 30; i++) m.update(DT, 3f, 0f, true, false, false);
        assertEquals(State.JUMP, m.state(), "o clipe de pulo continua até o fim");
    }
}
