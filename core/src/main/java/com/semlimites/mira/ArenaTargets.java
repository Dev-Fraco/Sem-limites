package com.semlimites.mira;

/**
 * Vida, morte, respawn e contagem da ARENA DE MIRA (sem tela): cada alvo tem {@link #HP} de vida; ao morrer, some e
 * volta depois de {@link BotMira#RESPAWN_SEG}. Os números (acertos, dano, abates, tiros) ficam aqui para serem testados.
 */
public final class ArenaTargets {
    public static final float HP = 200f;

    private final float[] hp;
    private final float[] respawnS;
    private final boolean invencivel;
    public int shots, hits, kills;
    public float damageTotal;

    public ArenaTargets(int n) {
        this(n, false);
    }

    /** Com {@code invencivel}, o alvo leva acertos e conta o dano, mas nunca morre (fica sempre em pé). */
    public ArenaTargets(int n, boolean invencivel) {
        hp = new float[n];
        respawnS = new float[n];
        this.invencivel = invencivel;
        for (int i = 0; i < n; i++) hp[i] = HP;
    }

    public int size() { return hp.length; }

    public boolean alive(int i) { return respawnS[i] <= 0f; }

    public float hp(int i) { return hp[i]; }

    /** Tempo até o alvo voltar (s); 0 quando está vivo. */
    public float respawnLeft(int i) { return Math.max(0f, respawnS[i]); }

    public void registerShot() { shots++; }

    /**
     * Acerto em um alvo vivo com o dano dado. Devolve true quando este acerto abate o alvo.
     */
    public boolean registerHit(int i, float damage) {
        if (!alive(i)) return false;
        hits++;
        damageTotal += damage;
        if (invencivel) return false;
        hp[i] -= damage;
        if (hp[i] > 0f) return false;
        kills++;
        respawnS[i] = BotMira.RESPAWN_SEG;
        return true;
    }

    /** Avança o tempo de um alvo morto. Devolve true no quadro em que ele volta (vida cheia). */
    public boolean tick(int i, float dt) {
        if (alive(i)) return false;
        respawnS[i] -= dt;
        if (respawnS[i] > 0f) return false;
        respawnS[i] = 0f;
        hp[i] = HP;
        return true;
    }

    /** Zera os números (botão ZERAR), sem mexer na vida dos alvos. */
    public void resetStats() {
        shots = hits = kills = 0;
        damageTotal = 0f;
    }
}
