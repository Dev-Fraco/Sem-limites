package com.semlimites.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudLayoutTest {
    private static final float[][] TELAS = {
            {1280, 720}, {1920, 1080}, {2340, 1080}, {2400, 1080}, {2220, 1080},
            {1024, 768}, {1600, 900}, {2960, 1440}, {960, 540}};
    private static final float GAP = 4f;

    private static boolean centroCerto(float x, float y, HudLayout.Spot s) {
        return Math.abs(x - s.cx) < 1e-3f && Math.abs(y - s.cy) < 1e-3f;
    }

    @Test
    void todosOsCirculosFicamInteirosNaTela() {
        for (float[] t : TELAS) {
            HudLayout l = HudLayout.of(t[0], t[1]);
            for (ButtonId id : ButtonId.values()) {
                if (!id.isCircleButton()) continue;
                HudLayout.Spot s = l.spot(id);
                String msg = id + " em " + t[0] + "x" + t[1];
                assertTrue(s.cx - s.r >= 0f && s.cx + s.r <= t[0], msg + ": horizontal");
                assertTrue(s.cy - s.r >= 0f && s.cy + s.r <= t[1], msg + ": vertical");
            }
        }
    }

    @Test
    void nenhumDoisControlesSeSobrepoem() {
        for (float[] t : TELAS) {
            HudLayout l = HudLayout.of(t[0], t[1]);
            ButtonId[] ids = ButtonId.values();
            for (int i = 0; i < ids.length; i++) {
                for (int j = i + 1; j < ids.length; j++) {
                    if (!ids[i].isCircleButton() || !ids[j].isCircleButton()) continue;
                    HudLayout.Spot a = l.spot(ids[i]), b = l.spot(ids[j]);
                    float d = (float) Math.hypot(a.cx - b.cx, a.cy - b.cy);
                    assertTrue(d >= a.r + b.r + GAP,
                            ids[i] + " e " + ids[j] + " se sobrepõem em " + t[0] + "x" + t[1] + " (d=" + d + ")");
                }
            }
        }
    }

    @Test
    void analogicoNaoSeSobrepoeAosBotoes() {
        for (float[] t : TELAS) {
            HudLayout l = HudLayout.of(t[0], t[1]);
            for (ButtonId id : ButtonId.values()) {
                if (!id.isCircleButton()) continue;
                HudLayout.Spot s = l.spot(id);
                float d = (float) Math.hypot(s.cx - l.joyCx, s.cy - l.joyCy);
                assertTrue(d >= s.r + l.joyR + GAP, id + " sobrepõe o analógico em " + t[0] + "x" + t[1]);
            }
        }
    }

    @Test
    void analogicoNoCantoInferiorEsquerdoETiroNoDireito() {
        HudLayout l = HudLayout.of(1280, 720);
        assertTrue(l.joyCx < 1280f / 4f, "analógico na esquerda");
        assertTrue(l.joyCy < 720f / 2f, "analógico embaixo");
        HudLayout.Spot fire = l.spot(ButtonId.FIRE);
        assertTrue(fire.cx > 1280f * 0.75f && fire.cy < 720f / 3f, "atirar embaixo à direita");
        for (ButtonId id : ButtonId.values()) {
            if (!id.isCircleButton() || id == ButtonId.FIRE) continue;
            assertTrue(l.spot(id).r < fire.r, id + " menor que atirar");
        }
    }

    @Test
    void trioDeColetaFicaCentralizadoEmLinha() {
        for (float[] t : TELAS) {
            HudLayout l = HudLayout.of(t[0], t[1]);
            HudLayout.Spot a = l.spot(ButtonId.PICK_BOX), b = l.spot(ButtonId.PICK_WEAPON), c = l.spot(ButtonId.PICK_AMMO);
            assertEquals(a.cy, b.cy, 1e-3f);
            assertEquals(b.cy, c.cy, 1e-3f);
            assertEquals(t[0] / 2f, b.cx, 1e-3f, "centro horizontal");
            assertTrue(c.cx > b.cx && b.cx > a.cx);
        }
    }

    @Test
    void zonaDoAnalogicoNaoContemBotoes() {
        for (float[] t : TELAS) {
            HudLayout l = HudLayout.of(t[0], t[1]);
            for (ButtonId id : ButtonId.values()) {
                if (!id.isCircleButton()) continue;
                HudLayout.Spot s = l.spot(id);
                assertTrue(!l.inJoystickZone(s.cx, s.cy), id + " no centro da zona do analógico");
            }
        }
    }

    @Test
    void cadaControleResolveParaSiMesmo() {
        HudLayout l = HudLayout.of(1280, 720);
        for (ButtonId id : ButtonId.values()) {
            if (!id.isCircleButton()) continue;
            HudLayout.Spot s = l.spot(id);
            assertNotNull(s);
            assertEquals(id, l.buttonAt(s.cx, s.cy), "toque no centro de " + id);
        }
        assertEquals(null, l.buttonAt(640f, 560f), "área livre do centro não é botão");
    }

    @Test
    void trioDeColetaFicaLongeDoCentroDaTelaQuandoCabeNaBase() {
        // em tela larga a linha de coleta vai para a base: não cobre o personagem nem o ponto de mira
        HudLayout l = HudLayout.of(1280, 720);
        assertTrue(l.spot(ButtonId.PICK_WEAPON).cy < 720f * 0.25f, "coleta embaixo, fora do centro");
    }

    @Test
    void metadeEsquerdaNaoEhAreaDeCamera() {
        HudLayout l = HudLayout.of(1280, 720);
        assertTrue(!l.inLookZone(100f));
        assertTrue(l.inLookZone(900f));
    }
}
