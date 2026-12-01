package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MedievalWallTest {
    private static final float WALL_Z = -14f;

    private static MedievalWall wall(Colliders c) {
        MedievalWall w = new MedievalWall(0f, WALL_Z);
        w.registerColliders(c);
        return w;
    }

    /** Distância do tiro da frente (z = -20) para a frente da muralha, passando por (x, y). Range de 10 m. */
    private static float shotThrough(Colliders c, float x, float y) {
        Ray r = new Ray(new Vector3(x, y, -20f), new Vector3(0f, 0f, 1f));
        return c.raycast(r, 10f);
    }

    @Test
    void janelaFechadaBloqueiaOTiro() {
        Colliders c = new Colliders();
        wall(c);
        assertTrue(shotThrough(c, 0f, 2.5f) < 10f, "tiro pela janela fechada tem que parar na parede");
    }

    @Test
    void janelaAbertaDeixaOTiroPassar() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.toggleWindow();
        for (int i = 0; i < 30; i++) w.update(0.05f);   // 1,5 s: as duas folhas chegam a 90 graus
        assertTrue(w.windowOpen());
        assertEquals(10f, shotThrough(c, 0f, 2.5f), 1e-4f, "janela aberta tem que deixar o tiro passar");
    }

    @Test
    void peitorilBloqueiaMesmoComJanelaAberta() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.toggleWindow();
        for (int i = 0; i < 30; i++) w.update(0.05f);
        assertTrue(shotThrough(c, 0f, 1.0f) < 10f, "abaixo do peitoril a parede é sólida");
    }

    @Test
    void painelLateralSempreBloqueia() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.toggleWindow();
        for (int i = 0; i < 30; i++) w.update(0.05f);
        assertTrue(shotThrough(c, 6f, 2.5f) < 10f, "fora da janela a parede é sólida, aberta ou não");
    }

    @Test
    void portinholasSaoIndependentes() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.leaves().get(0).setOpen(true);                // só a esquerda
        for (int i = 0; i < 10; i++) w.update(0.05f);
        assertTrue(w.leaves().get(0).progress() > 0.5f, "a folha comandada abre");
        assertEquals(0f, w.leaves().get(1).progress(), 1e-6f, "a outra folha continua fechada");
        assertFalse(w.windowOpen(), "janela não está totalmente aberta com uma folha só");
    }

    @Test
    void folhaDireitaTemAtraso() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.toggleWindow();
        w.update(0.1f);
        assertTrue(w.leaves().get(0).progress() > 0f, "a esquerda já começou");
        assertEquals(0f, w.leaves().get(1).progress(), 1e-6f, "a direita espera o atraso");
    }

    @Test
    void folhaAbertaAFica_NaFaixaFinaDaJanela() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.toggleWindow();
        for (int i = 0; i < 30; i++) w.update(0.05f);
        for (int i = 0; i < 2; i++) {
            com.badlogic.gdx.math.collision.BoundingBox b = w.leafBounds(i);
            float thinX = b.max.x - b.min.x;
            float deep = b.max.z - b.min.z;
            assertTrue(thinX < 0.3f, "folha aberta é fina no X (" + thinX + ")");
            assertTrue(deep > 1.3f, "folha aberta ocupa ~1,5 m em Z (" + deep + ")");
            assertTrue(b.max.z > WALL_Z + 0.5f, "folha abre para dentro da muralha (lado +Z)");
        }
    }

    @Test
    void folhaFechadaFicaNoPlanoDaJanela() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        for (int i = 0; i < 2; i++) {
            com.badlogic.gdx.math.collision.BoundingBox b = w.leafBounds(i);
            assertTrue(b.max.x - b.min.x > 1.3f, "fechada: a folha cobre a metade da janela no X");
            assertTrue(Math.abs(b.max.z - b.min.z) < 0.2f, "fechada: a folha é fina em Z");
        }
    }

    @Test
    void jogadorNaoAtravessaAMuralhaNemComJanelaAberta() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.toggleWindow();
        for (int i = 0; i < 30; i++) w.update(0.05f);
        CircleMover mover = new CircleMover(0.45f);
        Vector3 pos = new Vector3(0f, 0f, -20f);         // frente da muralha (-Z)
        mover.move(pos, 0f, 10f, c);                     // tenta atravessar pela janela aberta, para dentro (+Z)
        float frontFace = WALL_Z - MedievalWall.DEPTH_M / 2f;
        assertTrue(pos.z < frontFace, "o jogador não passa da muralha (z=" + pos.z + ")");
    }

    @Test
    void interacaoSoPerto() {
        MedievalWall w = new MedievalWall(0f, WALL_Z);
        assertTrue(w.inInteractRange(0f, WALL_Z + 3f));
        assertFalse(w.inInteractRange(0f, WALL_Z + 8f));
    }
}
