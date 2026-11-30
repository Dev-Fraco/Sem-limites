package com.semlimites.loot;

import com.semlimites.player.Inventory;
import com.semlimites.weapons.WeaponState;

import java.util.List;

/**
 * Caixa de loot. Tem munição, kits, granadas e paredes. Dois controles coletam dela de formas diferentes:
 * PEGAR CAIXA leva tudo que cabe no inventário; PEGAR MUNIÇÃO leva só a munição. O que não coube fica na caixa.
 */
public final class LootBox {
    public static final float REACH_M = 1.9f;

    public final float x, z;
    private int ammo, medkits, grenades, walls;

    public LootBox(float x, float z, int ammo, int medkits, int grenades, int walls) {
        this.x = x;
        this.z = z;
        this.ammo = ammo;
        this.medkits = medkits;
        this.grenades = grenades;
        this.walls = walls;
    }

    public int ammo() { return ammo; }
    public int medkits() { return medkits; }
    public int grenades() { return grenades; }
    public int walls() { return walls; }
    public boolean hasAmmo() { return ammo > 0; }
    public boolean isEmpty() { return ammo == 0 && medkits == 0 && grenades == 0 && walls == 0; }

    public boolean inReach(float px, float pz) {
        float dx = px - x, dz = pz - z;
        return dx * dx + dz * dz <= REACH_M * REACH_M;
    }

    /** Pega tudo o que couber. Devolve quantos itens (somados) saíram da caixa. */
    public int takeAll(Inventory inv, WeaponState weapon) {
        int got = 0;
        int m = inv.addMedkits(medkits);
        medkits -= m;
        got += m;
        int g = inv.addGrenades(grenades);
        grenades -= g;
        got += g;
        int w = inv.addWalls(walls);
        walls -= w;
        got += w;
        int a = weapon.addReserve(ammo);
        ammo -= a;
        got += a;
        return got;
    }

    /** Pega só a munição. Devolve quantas balas entraram na reserva. */
    public int takeAmmo(WeaponState weapon) {
        int a = weapon.addReserve(ammo);
        ammo -= a;
        return a;
    }

    /** Caixa mais próxima dentro do alcance, ou null. */
    public static LootBox nearest(List<LootBox> boxes, float px, float pz) {
        LootBox best = null;
        float bestD = Float.MAX_VALUE;
        for (LootBox b : boxes) {
            if (!b.inReach(px, pz)) continue;
            float dx = px - b.x, dz = pz - b.z;
            float d = dx * dx + dz * dz;
            if (d < bestD) {
                bestD = d;
                best = b;
            }
        }
        return best;
    }
}
