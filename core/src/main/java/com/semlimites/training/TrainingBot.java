package com.semlimites.training;

import com.semlimites.combat.BodyRegion;

/**
 * Único bot da sala de treinamento. Nunca morre: a vida fica configurada como infinita, então o bot não
 * tem animação de morte e nunca sai da cena. Os acertos continuam sendo contados e o dano é registrado.
 */
public final class TrainingBot {
    /** Altura do corpo do bot (m), da sola ao topo da cabeça. */
    public static final float HEIGHT_M = 1.8f;

    private int hits;
    private int headshots;
    private float totalDamage;
    private float lastDamage;
    private BodyRegion lastRegion;

    /**
     * Registra um acerto na região dada pelo {@link com.semlimites.combat.HitboxSet}. Devolve o dano aplicado.
     * A vida do bot não muda: o dano é contado e mostrado, mas o bot continua em pé.
     */
    public float hit(float baseDamage, BodyRegion region) {
        float damage = baseDamage * region.multiplier;
        hits++;
        if (region == BodyRegion.HEAD) headshots++;
        totalDamage += damage;
        lastDamage = damage;
        lastRegion = region;
        return damage;
    }

    /** Dano de explosão (granada): conta no total, mas não é um acerto de tiro. */
    public void explosionDamage(float damage) {
        if (damage <= 0f) return;
        totalDamage += damage;
        lastDamage = damage;
    }

    /** Fração da barra de vida mostrada. Sempre cheia: vida infinita. */
    public float healthFraction() {
        return 1f;
    }

    public boolean isAlive() {
        return true;
    }

    public int hits() { return hits; }
    public int headshots() { return headshots; }
    public float totalDamage() { return totalDamage; }
    public float lastDamage() { return lastDamage; }
    public BodyRegion lastRegion() { return lastRegion; }

    public void resetCounters() {
        hits = 0;
        headshots = 0;
        totalDamage = 0f;
        lastDamage = 0f;
        lastRegion = null;
    }
}
