package com.semlimites.anim;

import com.semlimites.anim.AnimationStateMachine.State;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AnimationClipsTest {
    @Test
    void todoEstadoTemClipeOuLacunaExplicita() {
        for (State s : State.values()) {
            if (s == State.PRONE) continue;
            assertNotNull(AnimationClips.clipFor(s), s.name());
        }
    }

    @Test
    void lacunasSaoExatamenteDeitarECairCompletos() {
        Set<State> gaps = EnumSet.noneOf(State.class);
        for (State s : State.values()) if (AnimationClips.hasGap(s)) gaps.add(s);
        assertEquals(EnumSet.of(State.PRONE), gaps, "deitar continua sem clipe; o resto tem fonte");
        assertNull(AnimationClips.clipFor(State.PRONE));
    }

    @Test
    void nomesVemDaBibliotecaVerificada() {
        assertEquals("Walk_Loop", AnimationClips.clipFor(State.WALK));
        assertEquals("Jog_Fwd_Loop", AnimationClips.clipFor(State.RUN));
        assertEquals("Hit_Chest", AnimationClips.clipFor(State.HIT));
    }
}
