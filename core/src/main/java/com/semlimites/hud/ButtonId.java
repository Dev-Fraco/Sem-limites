package com.semlimites.hud;

/**
 * Os controles do HUD mobile. Cada um tem um papel fixo. O desenho (PNG) fica na camada de jogo; a lógica fica aqui.
 *
 * Tipo de toque:
 * - HOLD: vale enquanto o dedo estiver sobre o botão (correr, atirar, mirar, carregar granada).
 * - TAP: um acionamento por toque; manter o dedo não repete a ação.
 * - JOYSTICK: analógico de movimento, tratado à parte (ver {@link HudInput}).
 */
public enum ButtonId {
    JOYSTICK(false),
    RUN(true),
    JUMP(false),
    CROUCH(false),
    PRONE(false),
    FIRE(true),
    AIM(true),
    RELOAD(false),
    SWAP(false),
    WALL(false),
    GRENADE(true),
    MEDKIT(false),
    BACKPACK(false),
    PICK_BOX(false),
    PICK_WEAPON(false),
    PICK_AMMO(false);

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
