package com.semlimites.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HudCustomTest {
    @Test
    void salvaERecuperaOTexto() {
        HudCustom c = new HudCustom();
        c.put(ButtonId.FIRE, 0.5f, 0.25f, 1.2f, 0.4f);
        c.put(ButtonId.JOYSTICK, 0.1f, 0.3f, 0.8f, 1f);
        HudCustom lido = HudCustom.parse(c.serialize());
        assertEquals(0.5f, lido.get(ButtonId.FIRE).nx, 1e-6f);
        assertEquals(1.2f, lido.get(ButtonId.FIRE).scale, 1e-6f);
        assertEquals(0.4f, lido.get(ButtonId.FIRE).alpha, 1e-6f);
        assertEquals(0.8f, lido.get(ButtonId.JOYSTICK).scale, 1e-6f);
    }

    @Test
    void textoInvalidoEIgnorado() {
        HudCustom c = HudCustom.parse("NAO_EXISTE 0.1 0.1 1 1;FIRE x y z w;FIRE 0.5 0.5 1 1");
        assertNull(c.get(ButtonId.AIM));
        assertEquals(0.5f, c.get(ButtonId.FIRE).nx, 1e-6f);
    }

    @Test
    void limitesDeTamanhoEOpacidade() {
        HudCustom c = new HudCustom();
        c.put(ButtonId.AIM, 5f, -5f, 9f, 0f);
        assertEquals(0.98f, c.get(ButtonId.AIM).nx, 1e-6f);
        assertEquals(0.02f, c.get(ButtonId.AIM).ny, 1e-6f);
        assertEquals(HudCustom.MAX_SCALE, c.get(ButtonId.AIM).scale, 1e-6f);
        assertEquals(HudCustom.MIN_ALPHA, c.get(ButtonId.AIM).alpha, 1e-6f);
    }

    @Test
    void layoutAplicaPosicaoTamanhoEOpacidade() {
        HudLayout padrao = HudLayout.of(1280f, 720f);
        HudCustom c = new HudCustom();
        c.put(ButtonId.FIRE, 0.5f, 0.5f, 1.5f, 0.4f);
        c.put(ButtonId.JOYSTICK, 0.2f, 0.2f, 0.5f, 1f);
        HudLayout l = HudLayout.of(1280f, 720f, c);
        assertEquals(640f, l.spot(ButtonId.FIRE).cx, 1e-3f);
        assertEquals(360f, l.spot(ButtonId.FIRE).cy, 1e-3f);
        assertEquals(padrao.spot(ButtonId.FIRE).r * 1.5f, l.spot(ButtonId.FIRE).r, 1e-3f);
        assertEquals(0.4f, l.alpha(ButtonId.FIRE), 1e-6f);
        assertEquals(1f, l.alpha(ButtonId.AIM), 1e-6f, "sem personalização: opacidade normal");
        assertEquals(256f, l.joyCx, 1e-3f);
        assertEquals(padrao.joyR * 0.5f, l.joyR, 1e-3f);
    }
}
