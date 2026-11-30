package com.semlimites.input;

/**
 * Arrasto da câmera pelo toque. Acompanha um único dedo (ponteiro): os outros dedos, como os dos botões e do
 * analógico, não mexem na câmera, e a saída de um dedo não interrompe o arrasto do outro.
 *
 * Convenção de sinal (coordenadas de tela com Y para cima):
 * - arrastar para a direita gira a visão para a direita (yaw diminui);
 * - arrastar para cima olha para cima (pitch diminui); arrastar para baixo olha para baixo (pitch aumenta).
 *   Pitch positivo = olhando para baixo (ver ThirdPersonRig).
 */
public final class LookDrag {
    public static final int NONE = Integer.MIN_VALUE;

    private int pointer = NONE;
    private float lastX, lastYUp;
    private float yawDeltaDeg, pitchDeltaDeg;

    public boolean isActive() { return pointer != NONE; }

    public boolean owns(int p) { return pointer != NONE && p == pointer; }

    /** Começa o arrasto com este dedo, se nenhum outro dedo estiver arrastando a câmera. */
    public boolean start(int p, float x, float yUp) {
        if (pointer != NONE) return false;
        pointer = p;
        lastX = x;
        lastYUp = yUp;
        yawDeltaDeg = 0f;
        pitchDeltaDeg = 0f;
        return true;
    }

    /** Movimento deste dedo. Devolve false se o dedo não é o da câmera (nada muda). */
    public boolean drag(int p, float x, float yUp, float degPerPx) {
        if (!owns(p)) return false;
        float dx = x - lastX;
        float dy = yUp - lastYUp;
        lastX = x;
        lastYUp = yUp;
        yawDeltaDeg = -dx * degPerPx;
        pitchDeltaDeg = -dy * degPerPx;                  // Y da tela cresce para cima: dedo para cima = olhar para cima
        return true;
    }

    /** Variação de yaw do último movimento (graus). Zerada depois de {@link #consumeDeltas()}. */
    public float yawDeltaDeg() { return yawDeltaDeg; }

    public float pitchDeltaDeg() { return pitchDeltaDeg; }

    /** Entrega as variações pendentes e as zera, para que cada movimento seja aplicado uma única vez. */
    public void consumeDeltas() {
        yawDeltaDeg = 0f;
        pitchDeltaDeg = 0f;
    }

    /** Solta o dedo da câmera (só se for o dedo que está arrastando). */
    public void end(int p) {
        if (owns(p)) {
            pointer = NONE;
            consumeDeltas();
        }
    }
}
