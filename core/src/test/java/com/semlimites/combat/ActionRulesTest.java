package com.semlimites.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionRulesTest {
    @Test
    void correrNaoFuncionaMirandoNemAtirando() {
        assertTrue(ActionRules.canRun(true, true, false, false, false, false));
        assertFalse(ActionRules.canRun(true, true, true, false, false, false), "mirar cancela correr");
        assertFalse(ActionRules.canRun(true, true, false, true, false, false), "atirar cancela correr");
    }

    @Test
    void correrSoEmPeEVivo() {
        assertFalse(ActionRules.canRun(true, false, false, false, false, false), "agachado não corre");
        assertFalse(ActionRules.canRun(false, true, false, false, false, false), "morto não corre");
        assertFalse(ActionRules.canRun(true, true, false, false, true, false), "curando não corre");
        assertFalse(ActionRules.canRun(true, true, false, false, false, true), "com o painel aberto não corre");
    }

    @Test
    void atirarNaoCancelaMirarEMirarNaoCancelaAtirar() {
        assertTrue(ActionRules.canFire(true, false, false));
        assertTrue(ActionRules.canAim(true, false));
        // tiro com a mira aberta: as duas são permitidas ao mesmo tempo
        assertTrue(ActionRules.canFire(true, false, false) && ActionRules.canAim(true, false));
    }

    @Test
    void curandoNaoAtira() {
        assertFalse(ActionRules.canFire(true, true, false));
        assertFalse(ActionRules.canFire(true, false, true), "painel aberto não atira");
    }

    @Test
    void puloSoNoChaoEmPe() {
        assertTrue(ActionRules.canJump(true, true, true, false, false));
        assertFalse(ActionRules.canJump(true, false, true, false, false), "no ar não repete");
        assertFalse(ActionRules.canJump(true, true, false, false, false), "agachado não pula");
        assertFalse(ActionRules.canJump(true, true, true, true, false), "curando não pula");
    }

    @Test
    void mortoNaoAgeEmNada() {
        assertFalse(ActionRules.canAim(false, false));
        assertFalse(ActionRules.canReload(false, false));
        assertFalse(ActionRules.canFire(false, false, false));
    }
}
