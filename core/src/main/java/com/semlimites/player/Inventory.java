package com.semlimites.player;

/**
 * Itens consumíveis do jogador: kits médicos, granadas e paredes de proteção. A munição fica em
 * {@link com.semlimites.weapons.WeaponState} (é a reserva da arma). Cada item tem limite de carga.
 */
public final class Inventory {
    public static final int MEDKIT_MAX = 4;
    public static final int GRENADE_MAX = 3;
    public static final int WALL_MAX = 2;

    private int medkits;
    private int grenades;
    private int walls;

    public int medkits() { return medkits; }
    public int grenades() { return grenades; }
    public int walls() { return walls; }

    /** Adiciona até o limite. Devolve quantos entraram. */
    public int addMedkits(int n) {
        int take = Math.min(Math.max(0, n), MEDKIT_MAX - medkits);
        medkits += take;
        return take;
    }

    public int addGrenades(int n) {
        int take = Math.min(Math.max(0, n), GRENADE_MAX - grenades);
        grenades += take;
        return take;
    }

    public int addWalls(int n) {
        int take = Math.min(Math.max(0, n), WALL_MAX - walls);
        walls += take;
        return take;
    }

    public boolean takeMedkit() {
        if (medkits == 0) return false;
        medkits--;
        return true;
    }

    public boolean takeGrenade() {
        if (grenades == 0) return false;
        grenades--;
        return true;
    }

    public boolean takeWall() {
        if (walls == 0) return false;
        walls--;
        return true;
    }
}
