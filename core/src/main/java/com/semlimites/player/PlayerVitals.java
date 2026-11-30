package com.semlimites.player;

/**
 * Vida do jogador e cura com kit médico.
 *
 * O kit leva {@link #HEAL_TIME_S} segundos e recupera {@link #HEAL_AMOUNT} de vida, em ritmo constante. O kit é
 * consumido ao começar. Não se inicia com a vida cheia, com recarga em andamento ou sem kit. Dano interrompe a cura
 * (o kit já consumido não volta): é a regra de "estado que impede a utilização" deste jogo.
 */
public final class PlayerVitals {
    public static final float MAX_HP = 100f;
    public static final float HEAL_TIME_S = 4f;
    public static final float HEAL_AMOUNT = 50f;

    private float hp = MAX_HP;
    private boolean healing;
    private float healLeftS;

    public float hp() { return hp; }
    public float fraction() { return hp / MAX_HP; }
    public boolean isHealing() { return healing; }
    public boolean isDead() { return hp <= 0f; }

    /** Se o kit pode começar agora. */
    public boolean canHeal(Inventory inv, boolean reloading) {
        return !healing && !isDead() && hp < MAX_HP && inv.medkits() > 0 && !reloading;
    }

    /** Começa a cura e consome o kit. Devolve false (sem efeito) se não for permitido. */
    public boolean startHeal(Inventory inv, boolean reloading) {
        if (!canHeal(inv, reloading)) return false;
        inv.takeMedkit();
        healing = true;
        healLeftS = HEAL_TIME_S;
        return true;
    }

    public void update(float dt) {
        if (!healing) return;
        float step = Math.min(Math.max(dt, 0f), healLeftS);
        hp = Math.min(MAX_HP, hp + HEAL_AMOUNT / HEAL_TIME_S * step);
        healLeftS -= step;
        if (healLeftS <= 0f) healing = false;
    }

    /** Dano recebido. Interrompe a cura em andamento. */
    public void damage(float amount) {
        if (amount <= 0f || isDead()) return;
        hp = Math.max(0f, hp - amount);
        healing = false;
    }
}
