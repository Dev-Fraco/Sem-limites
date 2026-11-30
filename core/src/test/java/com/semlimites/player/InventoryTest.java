package com.semlimites.player;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryTest {
    @Test
    void limitesDeCadaItem() {
        Inventory inv = new Inventory();
        assertEquals(Inventory.MEDKIT_MAX, inv.addMedkits(99), "entra só até o limite");
        assertEquals(0, inv.addMedkits(1), "cheio");
        assertEquals(Inventory.GRENADE_MAX, inv.addGrenades(10));
        assertEquals(Inventory.WALL_MAX, inv.addWalls(10));
    }

    @Test
    void usarConsomeUmaUnidadeESeAcabaNaoUsa() {
        Inventory inv = new Inventory();
        inv.addWalls(1);
        assertTrue(inv.takeWall());
        assertEquals(0, inv.walls());
        assertFalse(inv.takeWall(), "sem parede não se implanta");
    }
}
