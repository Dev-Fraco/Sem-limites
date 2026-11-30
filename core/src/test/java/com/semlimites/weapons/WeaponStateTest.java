package com.semlimites.weapons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponStateTest {
    private static WeaponState arma() {
        return new WeaponState(new WeaponSpec("TESTE", 25f, 0.1f, 3, 5, 1.0f));
    }

    @Test
    void cadenciaRespeitaOIntervalo() {
        WeaponState w = arma();
        assertTrue(w.tryFire());
        assertFalse(w.tryFire(), "sem esperar o intervalo não atira");
        w.update(0.05f);
        assertFalse(w.tryFire());
        w.update(0.05f);
        assertTrue(w.tryFire());
        assertEquals(1, w.magazine());
    }

    @Test
    void pente_vazio_nao_atira_e_recarrega_so_o_que_falta() {
        WeaponState w = arma();
        for (int i = 0; i < 3; i++) {
            assertTrue(w.tryFire());
            w.update(0.1f);
        }
        assertEquals(0, w.magazine());
        assertTrue(w.isReloading(), "o último tiro já inicia a recarga sozinha");
        assertFalse(w.tryFire());
        assertFalse(w.startReload(), "já está recarregando");
        w.update(0.8f);                             // 0,1 s já passaram no laço: faltam 0,9 s
        assertTrue(w.isReloading(), "a recarga dura 1,0 s");
        w.update(0.2f);
        assertFalse(w.isReloading());
        assertEquals(3, w.magazine());
        assertEquals(2, w.reserve());
    }

    @Test
    void naoRecarregaComPenteCheioOuSemReserva() {
        WeaponState w = arma();
        assertFalse(w.startReload(), "pente cheio");
        WeaponState semReserva = new WeaponState(new WeaponSpec("X", 10f, 0.1f, 2, 0, 1f));
        semReserva.tryFire();
        assertFalse(semReserva.startReload(), "sem reserva");
    }

    @Test
    void durranteARecargaNaoAtira() {
        WeaponState w = arma();
        w.tryFire();
        w.update(0.1f);
        w.startReload();
        w.update(0.1f);
        assertFalse(w.tryFire());
    }

    @Test
    void especificacaoInvalidaFalha() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new WeaponSpec("ruim", 25f, 0.1f, 0, 10, 1f));
    }

    @Test
    void semReservaNaoRecarregaSozinho() {
        WeaponState w = new WeaponState(new WeaponSpec("TESTE", 10f, 0.1f, 3, 0, 1.0f));
        for (int i = 0; i < 3; i++) {
            assertTrue(w.tryFire());
            w.update(0.1f);
        }
        assertEquals(0, w.magazine());
        assertFalse(w.isReloading(), "sem reserva não há o que recarregar");
    }

    @Test
    void municaoInfinitaNaoGastaPenteNemReserva() {
        WeaponState w = arma();
        w.setInfinite(true);
        for (int i = 0; i < 50; i++) {
            assertTrue(w.tryFire());
            w.update(0.1f);
        }
        assertEquals(3, w.magazine(), "o pente continua cheio");
        assertEquals(5, w.reserve(), "a reserva não muda");
        assertFalse(w.isReloading(), "não há recarga com munição infinita");
    }
}
