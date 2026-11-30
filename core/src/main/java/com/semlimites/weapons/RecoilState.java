package com.semlimites.weapons;

/**
 * Estado do recuo: acumula cada tiro e relaxa para zero. Determinístico e independente do FPS:
 * o retorno é exponencial ({@code e^(-k·dt)}), que compõe corretamente em passos de tempo diferentes, e a
 * oscilação segue o número do tiro (não há sorteio).
 */
public final class RecoilState {
    private float pitchDeg, yawDeg, backM;
    private int shots;

    public float pitchDeg() { return pitchDeg; }
    public float yawDeg() { return yawDeg; }
    public float backM() { return backM; }
    public int shots() { return shots; }

    /** Um tiro: soma o coice da arma. */
    public void onShot(RecoilSpec r) {
        // oscilação alterna de sinal a cada tiro, com fase fixa: mesmo número de tiros, mesmo resultado
        float wobble = (float) Math.sin(shots * 2.3f);
        float osc = r.oscillationDeg * wobble;
        pitchDeg = Math.min(r.maxPitchDeg, pitchDeg + r.verticalDeg + osc);
        yawDeg += r.horizontalDeg * (shots % 2 == 0 ? 1f : -1f);
        backM += r.backM;
        shots++;
    }

    /** Relaxa para zero. {@code dt} em segundos. */
    public void update(float dt, RecoilSpec r) {
        float decay = (float) Math.exp(-r.returnPerS * Math.max(dt, 0f));
        pitchDeg *= decay;
        yawDeg *= decay;
        backM *= decay;
        if (Math.abs(pitchDeg) < 1e-4f) pitchDeg = 0f;
        if (Math.abs(yawDeg) < 1e-4f) yawDeg = 0f;
        if (Math.abs(backM) < 1e-6f) backM = 0f;
    }

    public void reset() {
        pitchDeg = 0f;
        yawDeg = 0f;
        backM = 0f;
        shots = 0;
    }
}
