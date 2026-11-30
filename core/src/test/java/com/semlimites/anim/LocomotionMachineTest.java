package com.semlimites.anim;

import com.semlimites.anim.LocomotionMachine.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocomotionMachineTest {
    private static final float DT = 1f / 60f;

    private static void frames(LocomotionMachine m, int n, float fwd, boolean run, boolean grounded) {
        for (int i = 0; i < n; i++) m.update(DT, fwd, run, grounded, false);
    }

    @Test
    void comecaParadoEmPoseDeRepouso() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, false, true, false);
        assertEquals(State.IDLE_REST, m.state());
        assertNull(m.clipName(), "parado não usa clipe");
    }

    @Test
    void andarUsaOWalkNaVelocidadeDoClipe() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 1.3f, false, true, false);
        assertEquals(State.WALK, m.state());
        assertEquals("walk", m.clipName());
        assertEquals(1f, m.playbackSpeed(), 1e-4f);
        m.update(DT, 2.6f, false, true, false);
        assertEquals(2f, m.playbackSpeed(), 1e-4f, "o clipe acompanha a velocidade do jogador");
    }

    @Test
    void correrNaoDependeDeUmLimiarDeVelocidade() {
        // antes: RUN exigia 3,2 m/s; um analógico parcial com CORRER pressionado virava WALK
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 2.0f, true, true, false);
        assertEquals(State.RUN, m.state(), "corrida com velocidade abaixo do antigo limiar");
        assertEquals("run", m.clipName());
    }

    @Test
    void semCorridaTodoMovimentoEhWalk() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 4.2f, false, true, false);
        assertEquals(State.WALK, m.state());
    }

    @Test
    void nuncaSelecionaStrafeNemMarchaAReNaLocomocao() {
        LocomotionMachine m = new LocomotionMachine();
        for (float v = 0f; v <= 5f; v += 0.5f) {
            for (boolean run : new boolean[]{false, true}) {
                m.update(DT, v, run, true, false);
                assertFalse(m.state() == State.STRAFE_LEFT || m.state() == State.STRAFE_RIGHT, "sem strafe: " + m.state());
                assertTrue(m.playbackSpeed() >= 0f, "sem clipe ao contrário");
            }
        }
    }

    @Test
    void soltarOMovimentoParaDeAndarImediatamente() {
        LocomotionMachine m = new LocomotionMachine();
        frames(m, 30, 1.3f, false, true);
        m.update(DT, 0f, false, true, false);
        assertEquals(State.IDLE_REST, m.state());
    }

    @Test
    void puloSoComChaoEDuraODuracaoDoClipe() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, false, true, true);
        assertEquals(State.JUMP, m.state());
        assertNull(m.clipName(), "pulo sem clipe: salto procedural");
        for (int i = 0; i < (int) (LocomotionMachine.JUMP_TIME_S / DT) + 2; i++) m.update(DT, 0f, false, false, false);
        assertEquals(State.IDLE_REST, m.state(), "o salto acaba no tempo configurado");
    }

    @Test
    void puloNaoRepeteNoAr() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, false, true, true);
        int metade = (int) (LocomotionMachine.JUMP_TIME_S / DT / 2);
        for (int i = 0; i < metade; i++) m.update(DT, 0f, false, false, true);   // pulo segurado no ar
        assertEquals(State.JUMP, m.state());
        assertTrue(m.jumpProgress() < 1f, "não reiniciou o salto no ar");
    }

    @Test
    void andarDuranteOPuloNaoInterrompeOClipe() {
        LocomotionMachine m = new LocomotionMachine();
        m.update(DT, 0f, false, true, true);
        for (int i = 0; i < 30; i++) m.update(DT, 3f, true, false, false);
        assertEquals(State.JUMP, m.state());
    }
}
