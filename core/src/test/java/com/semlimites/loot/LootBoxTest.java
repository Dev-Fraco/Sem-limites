package com.semlimites.loot;

import com.semlimites.player.Inventory;
import com.semlimites.weapons.WeaponSpec;
import com.semlimites.weapons.WeaponState;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootBoxTest {
    private static WeaponState rifle(int reserva) {
        return new WeaponState(new WeaponSpec("teste", 10f, 0.1f, 30, reserva, 1f));
    }

    @Test
    void pegarCaixaLevaTudoQueCabe() {
        LootBox box = new LootBox(0f, 0f, 30, 2, 1, 1);
        Inventory inv = new Inventory();
        WeaponState w = rifle(0);
        int got = box.takeAll(inv, w);
        assertEquals(34, got);
        assertEquals(30, w.reserve());
        assertEquals(2, inv.medkits());
        assertEquals(1, inv.grenades());
        assertEquals(1, inv.walls());
        assertTrue(box.isEmpty());
    }

    @Test
    void inventarioCheioDeixaOQueNaoCoube() {
        LootBox box = new LootBox(0f, 0f, 0, 3, 0, 0);
        Inventory inv = new Inventory();
        inv.addMedkits(Inventory.MEDKIT_MAX - 1);   // cabe só 1
        box.takeAll(inv, rifle(0));
        assertEquals(Inventory.MEDKIT_MAX, inv.medkits());
        assertEquals(2, box.medkits(), "o que não coube fica na caixa");
        assertFalse(box.isEmpty());
    }

    @Test
    void pegarMunicaoLevaSoAMunicao() {
        LootBox box = new LootBox(0f, 0f, 45, 2, 0, 0);
        WeaponState w = rifle(10);
        assertEquals(45, box.takeAmmo(w));
        assertEquals(55, w.reserve());
        assertEquals(2, box.medkits(), "os outros itens continuam na caixa");
        assertEquals(0, box.ammo());
        assertFalse(box.hasAmmo());
    }

    @Test
    void municaoNaoPassaDoLimiteDaReserva() {
        LootBox box = new LootBox(0f, 0f, 500, 0, 0, 0);
        WeaponState w = rifle(0);
        int got = box.takeAmmo(w);
        assertEquals(WeaponSpec.RESERVE_MAX, got);
        assertEquals(500 - WeaponSpec.RESERVE_MAX, box.ammo());
    }

    @Test
    void caixaMaisProximaDentroDoAlcance() {
        LootBox a = new LootBox(0f, 0f, 1, 0, 0, 0);
        LootBox b = new LootBox(1f, 0f, 1, 0, 0, 0);
        LootBox longe = new LootBox(20f, 20f, 1, 0, 0, 0);
        List<LootBox> boxes = Arrays.asList(a, b, longe);
        assertSame(b, LootBox.nearest(boxes, 1.2f, 0f));
        assertNull(LootBox.nearest(boxes, 10f, 10f), "fora do alcance");
    }
}
