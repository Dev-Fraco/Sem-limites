package com.semlimites.hud;

import com.semlimites.input.LookDrag;
import com.semlimites.input.VirtualJoystick;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Roteador de todos os toques do HUD. Cada dedo (pointerId) tem um papel só: analógico, arrasto da câmera, um
 * controle, ou o botão VOLTAR. Um dedo que solta libera apenas o próprio papel. Um controle já ocupado por outro dedo
 * ignora o segundo toque. Um controle TAP vale uma vez por pressão, mesmo com o dedo parado.
 *
 * Prioridade no toque inicial: painel aberto (modal), depois controles, VOLTAR, analógico, câmera. Fora disso o toque
 * é ignorado. Coordenadas com Y para cima (a origem é embaixo, como o libGDX depois da conversão).
 */
public final class HudInput {
    public static final int NONE = Integer.MIN_VALUE;

    private HudLayout layout;
    private final VirtualJoystick joystick;
    private final LookDrag look = new LookDrag();

    private int joyPointer = NONE;
    private final Map<ButtonId, Integer> owner = new EnumMap<>(ButtonId.class);
    private final Map<Integer, ButtonId> heldBy = new HashMap<>();
    private final EnumSet<ButtonId> tapPending = EnumSet.noneOf(ButtonId.class);
    private int backPointer = NONE;
    private boolean backPending;

    /** Arrasto acumulado desde a última leitura, em pixels. A sensibilidade é aplicada na leitura. */
    private float yawAccumPx, pitchAccumPx;
    private boolean modal;
    private final List<float[]> modalTaps = new ArrayList<>();

    public HudInput(HudLayout layout) {
        this.layout = layout;
        this.joystick = new VirtualJoystick(layout.joyR, 0.15f);
    }

    public void resize(HudLayout newLayout) {
        this.layout = newLayout;
    }

    public HudLayout layout() { return layout; }

    /** Toque inicial. */
    public void down(int pointer, float x, float y) {
        if (modal) {
            modalTaps.add(new float[]{x, y});
            return;
        }
        ButtonId b = layout.buttonAt(x, y);
        if (b != null) {
            if (!owner.containsKey(b) && !heldBy.containsKey(pointer)) {
                owner.put(b, pointer);
                heldBy.put(pointer, b);
                if (!b.isHold()) tapPending.add(b);
                // ATIRAR também é superfície de mira: segurando o botão, arrastar move a mira (como o sistema enviado)
                if (b == ButtonId.FIRE && !look.isActive()) look.start(pointer, x, y);
            }
            return;
        }
        if (layout.back.contains(x, y)) {
            if (backPointer == NONE) {
                backPointer = pointer;
                backPending = true;
            }
            return;
        }
        if (joyPointer == NONE && layout.inJoystickZone(x, y) && !heldBy.containsKey(pointer)) {
            joyPointer = pointer;
            setJoy(x, y);
            return;
        }
        if (layout.inLookZone(x) && !look.isActive() && !heldBy.containsKey(pointer)) {
            look.start(pointer, x, y);
        }
    }

    /** Arrasto de um dedo. */
    public void dragged(int pointer, float x, float y) {
        if (pointer == joyPointer) {
            setJoy(x, y);
        } else if (look.owns(pointer)) {
            if (look.drag(pointer, x, y, 1f)) {          // deltas em pixels (escala 1); graus na leitura
                yawAccumPx += look.yawDeltaDeg();
                pitchAccumPx += look.pitchDeltaDeg();
                look.consumeDeltas();
            }
        }
    }

    /** Liberação de um dedo: só o papel dele é desfeito. */
    public void up(int pointer) {
        ButtonId b = heldBy.remove(pointer);
        if (b != null) owner.remove(b);
        if (pointer == joyPointer) {
            joyPointer = NONE;
            joystick.reset();
        }
        if (pointer == backPointer) backPointer = NONE;
        look.end(pointer);
    }

    private void setJoy(float x, float y) {
        joystick.setOffset(x - layout.joyCx, y - layout.joyCy);
    }

    public float joyX() { return joystick.x(); }
    public float joyY() { return joystick.y(); }

    public boolean isHeld(ButtonId id) {
        return owner.containsKey(id);
    }

    /** Ação de um controle TAP desde a última consulta. Devolve true uma vez por toque. */
    public boolean consumeTap(ButtonId id) {
        return tapPending.remove(id);
    }

    public boolean consumeBack() {
        boolean v = backPending;
        backPending = false;
        return v;
    }

    /**
     * Variação de yaw e pitch acumulada desde a última chamada (graus), com a sensibilidade dada (graus por pixel). O
     * arrasto é em pixels: a sensibilidade muda por categoria (geral, ponto vermelho, 2x, 4x, sniper, câmera livre).
     */
    public float[] takeLookDelta(float degPerPx) {
        // LookDrag já dá o yaw com sinal (arrastar para a direita: yaw diminui); só converte pixels em graus
        float[] d = {yawAccumPx * degPerPx, pitchAccumPx * degPerPx};
        yawAccumPx = 0f;
        pitchAccumPx = 0f;
        return d;
    }

    /**
     * Arrasto acumulado desde a última chamada, em PIXELS, com o sinal do yaw e do pitch da câmera (ver
     * {@link com.semlimites.input.AimController}). Zera o acumulado.
     */
    public float[] takeLookPixels() {
        float[] d = {yawAccumPx, pitchAccumPx};
        yawAccumPx = 0f;
        pitchAccumPx = 0f;
        return d;
    }

    public boolean isLookActive() { return look.isActive(); }

    /** Painel aberto: toques vão para a lista do painel, e os controles de jogo ficam sem efeito. */
    public void setModal(boolean on) {
        modal = on;
        if (on) {
            // solta tudo que estava pressionado: o painel não deve deixar um controle "preso"
            for (int p : new ArrayList<>(heldBy.keySet())) up(p);
            tapPending.clear();
        }
    }

    public boolean isModal() { return modal; }

    /** Toque no painel aberto (x, y), na ordem em que chegaram. Null se não houver. */
    public float[] pollModalTap() {
        return modalTaps.isEmpty() ? null : modalTaps.remove(0);
    }
}
