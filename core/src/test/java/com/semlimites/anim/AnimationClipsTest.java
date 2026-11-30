package com.semlimites.anim;

import com.semlimites.anim.AnimationStateMachine.State;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimationClipsTest {
    /** Diretório de clipes, relativo ao módulo core (Gradle roda os testes nele). */
    private static final File CLIPS = new File("../assets/characters/sem-limites-operador/clips");

    @Test
    void clipesMapeadosExistemNoRepositorio() {
        for (State s : State.values()) {
            String clip = AnimationClips.clipFor(s);
            if (clip == null) continue;
            File f = new File(CLIPS, "SemLimites_Operador@" + clip + ".glb");
            assertTrue(f.isFile(), s + " -> " + f.getPath());
        }
    }

    @Test
    void lacunasSaoOsEstadosSemOrigemDocumentada() {
        Set<State> gaps = EnumSet.noneOf(State.class);
        for (State s : State.values()) if (AnimationClips.hasGap(s)) gaps.add(s);
        assertEquals(EnumSet.of(State.IDLE, State.CROUCH, State.CROUCH_WALK, State.FALL, State.LAND,
                State.HIT, State.PRONE), gaps);
        assertNull(AnimationClips.clipFor(State.PRONE));
    }

    @Test
    void nomesDoAraEstaoCorretos() {
        assertEquals("walk", AnimationClips.clipFor(State.WALK));
        assertEquals("run", AnimationClips.clipFor(State.RUN));
        assertEquals("jump", AnimationClips.clipFor(State.JUMP));
    }
}
