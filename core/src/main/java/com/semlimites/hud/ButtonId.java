package com.semlimites.hud;

/**
 * Os controles do HUD mobile. Cada um tem um papel fixo. O desenho (PNG) fica na camada de jogo; a lógica fica aqui.
 *
 * Tipo de toque:
 * - HOLD: vale enquanto o dedo estiver sobre o botão (atirar, carregar granada).
 * - TAP: um acionamento por toque; manter o dedo não repete a ação. CORRER e MIRAR são TAP com trava: um toque liga,
 *   outro toque desliga (a tela guarda o estado).
 * - JOYSTICK: analógico de movimento, tratado à parte (ver {@link HudInput}).
 */
public enum ButtonId {
    JOYSTICK(false),
    RUN(false),
    JUMP(false),
    CROUCH(false),
    PRONE(false),
    FIRE(true),
    AIM(false),
    RELOAD(false),
    SWAP(false),
    WALL(false),
    GRENADE(true),
    MEDKIT(false),
    BACKPACK(false),
    PICK_BOX(false),
    PICK_WEAPON(false),
    PICK_AMMO(false),
    INTERACT(false);   // abre e fecha a janela da muralha (toque)

    private final boolean hold;

    ButtonId(boolean hold) {
        this.hold = hold;
    }

    public boolean isHold() {
        return hold;
    }

    /** Botões que aparecem como círculo no HUD (todos menos o analógico, que tem zona própria). */
    public boolean isCircleButton() {
        return this != JOYSTICK;
    }
}
