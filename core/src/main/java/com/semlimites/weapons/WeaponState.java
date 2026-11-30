package com.semlimites.weapons;

/** Estado de uma arma em uso: pente, reserva, cadência e recarga. Não sabe nada de tela nem de física. */
public final class WeaponState {
    private final WeaponSpec spec;
    private int magazine;
    private int reserve;
    private float cooldownS;
    private boolean reloading;
    private float reloadLeftS;
    private boolean infinite;

    public WeaponState(WeaponSpec spec) {
        this.spec = spec;
        this.magazine = spec.magazine;
        this.reserve = spec.reserve;
    }

    public WeaponSpec spec() { return spec; }
    public int magazine() { return magazine; }
    public int reserve() { return reserve; }
    public boolean isReloading() { return reloading; }

    /** Munição infinita (treino): o pente não cai e a reserva não muda. A cadência continua valendo. */
    public void setInfinite(boolean on) { infinite = on; }

    /** Tenta atirar. Devolve true se o tiro saiu. Ao gastar o último tiro do pente, a recarga começa sozinha. */
    public boolean tryFire() {
        if (reloading || cooldownS > 0f || magazine == 0) return false;
        cooldownS = spec.fireIntervalS;
        if (infinite) return true;             // treino: nada é gasto
        magazine--;
        if (magazine == 0) startReload();      // recarga automática (sem reserva, não começa)
        return true;
    }

    /** Começa a recarga. Devolve false se não há o que recarregar ou não há reserva. */
    public boolean startReload() {
        if (reloading || magazine == spec.magazine || reserve == 0) return false;
        reloading = true;
        reloadLeftS = spec.reloadS;
        return true;
    }

    /** Acrescenta munição à reserva (limite {@link WeaponSpec#RESERVE_MAX}). Devolve quanto entrou. */
    public int addReserve(int rounds) {
        int take = Math.min(Math.max(0, rounds), WeaponSpec.RESERVE_MAX - reserve);
        reserve += take;
        return take;
    }

    public void update(float dt) {
        cooldownS = Math.max(0f, cooldownS - dt);
        if (reloading) {
            reloadLeftS -= dt;
            if (reloadLeftS <= 0f) finishReload();
        }
    }

    private void finishReload() {
        int need = spec.magazine - magazine;
        int take = Math.min(need, reserve);
        magazine += take;
        reserve -= take;
        reloading = false;
        reloadLeftS = 0f;
    }
}
