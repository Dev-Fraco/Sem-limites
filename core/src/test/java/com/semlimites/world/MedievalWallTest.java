package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MedievalWallTest {
    /** Muralha no vértice (0,0), ao longo de X, pontas voltadas para -Z (o jogador fica em -Z). */
    private static MedievalWall wall(Colliders c) {
        MedievalWall w = new MedievalWall(0f, 0f, 1f, 0f, 0f, -1f);
        w.registerColliders(c);
        return w;
    }

    /** Tiro de (x, y, -10) para +Z: distância até o primeiro obstáculo, até 20 m. */
    private static float shot(Colliders c, float x, float y) {
        return c.raycast(new Ray(new Vector3(x, y, -10f), new Vector3(0f, 0f, 1f)), 20f);
    }

    private static void openAll(MedievalWall w) {
        w.toggleWindow();
        for (int i = 0; i < 40; i++) w.update(0.05f);   // 2 s: as duas folhas chegam a 90 graus
    }

    @Test
    void janelaFechadaBloqueiaOTiro() {
        Colliders c = new Colliders();
        wall(c);
        assertTrue(shot(c, 0f, 1.5f) < 20f, "tiro pela janela fechada tem que parar na muralha");
    }

    @Test
    void janelaAbertaDeixaOTiroPassar() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        openAll(w);
        assertTrue(w.windowOpen());
        assertEquals(20f, shot(c, 0f, 1.5f), 1e-4f, "janela aberta tem que deixar o tiro passar");
    }

    @Test
    void peitorilBloqueiaMesmoComJanelaAberta() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        openAll(w);
        assertTrue(shot(c, 0f, 0.5f) < 20f, "abaixo do peitoril a muralha é sólida");
    }

    @Test
    void pontasDaMuralhaSempreBloqueiam() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        openAll(w);
        assertTrue(shot(c, 2.6f, 1.5f) < 20f, "as pontas curvadas são sólidas, aberta ou não");
    }

    @Test
    void curvaEmUNasPontas() {
        assertEquals(0f, MedievalWall.offset(0f), 1e-6f, "centro reto");
        assertEquals(0f, MedievalWall.offset(MedievalWall.WINDOW_W_M / 2f), 1e-6f, "reto até o batente da janela");
        assertEquals(MedievalWall.DEPTH_M, MedievalWall.offset(MedievalWall.WIDTH_M / 2f), 1e-5f, "a ponta avança DEPTH");
        assertTrue(MedievalWall.offset(2.5f) > MedievalWall.offset(2.0f), "curva cresce nas pontas");
    }

    @Test
    void portinholasSaoIndependentes() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        w.leaves().get(0).setOpen(true);
        for (int i = 0; i < 10; i++) w.update(0.05f);
        assertTrue(w.leaves().get(0).progress() > 0.5f, "a folha comandada abre");
        assertEquals(0f, w.leaves().get(1).progress(), 1e-6f, "a outra folha continua fechada");
        assertFalse(w.windowOpen());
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
    void folhaAbertaFicaFinaEEntraNaMuralha() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        openAll(w);
        for (int i = 0; i < 2; i++) {
            BoundingBox b = w.leafBounds(i);
            assertTrue(b.max.x - b.min.x < 0.3f, "folha aberta é fina no X");
            assertTrue(b.max.z - b.min.z > 1.0f, "folha aberta ocupa ~1,1 m em Z");
            assertTrue(b.max.z > 0.5f, "folha abre para dentro (+Z, longe do jogador)");
        }
    }

    @Test
    void folhaFechadaFicaNoPlanoDaJanela() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        for (int i = 0; i < 2; i++) {
            BoundingBox b = w.leafBounds(i);
            assertTrue(b.max.x - b.min.x > 1.0f, "fechada: a folha cobre a metade da janela no X");
            assertTrue(Math.abs(b.max.z - b.min.z) < 0.2f, "fechada: a folha é fina em Z");
        }
    }

    @Test
    void jogadorNaoAtravessaAMuralhaNemComJanelaAberta() {
        Colliders c = new Colliders();
        MedievalWall w = wall(c);
        openAll(w);
        CircleMover mover = new CircleMover(0.45f);
        Vector3 pos = new Vector3(0f, 0f, -10f);     // lado do jogador (-Z)
        mover.move(pos, 0f, 10f, c);                  // tenta passar pela janela aberta
        assertTrue(pos.z < -0.5f, "o jogador não passa da muralha (z=" + pos.z + ")");
    }

    @Test
    void implantaNaFrenteDoJogadorComPontasParaEle() {
        MedievalWall w = MedievalWall.forPlayer(0f, -4f, 0f, 1f);   // jogador olha para +Z
        assertEquals(-1f, w.centerZ(), 1e-5f, "vértice a REACH_M na frente");
        assertTrue(w.towardZ() < 0f, "pontas voltadas para o jogador (-Z)");
    }

    @Test
    void distanciaDaMuralhaEConfiguravel() {
        MedievalWall perto = MedievalWall.forPlayer(0f, -4f, 0f, 1f, 2f);
        MedievalWall longe = MedievalWall.forPlayer(0f, -4f, 0f, 1f, 6f);
        assertEquals(-2f, perto.centerZ(), 1e-5f, "vértice a 2 m na frente");
        assertEquals(2f, longe.centerZ(), 1e-5f, "vértice a 6 m na frente");
    }

    @Test
    void naoImplantaSobreObstaculoNemSobreOJogador() {
        Colliders empty = new Colliders();
        MedievalWall w = MedievalWall.forPlayer(0f, -4f, 0f, 1f);
        assertTrue(w.canPlace(empty, 28f, 0f, -4f, 0.45f), "lugar livre pode");
        Colliders blocked = new Colliders();
        blocked.addBox(0f, 1f, -1f, 2f, 2f, 2f);
        assertFalse(w.canPlace(blocked, 28f, 0f, -4f, 0.45f), "não encosta em obstáculo");
        assertFalse(w.canPlace(empty, 0.5f, 0f, -4f, 0.45f), "não sai da arena");
    }

    @Test
    void interacaoSoPerto() {
        MedievalWall w = new MedievalWall(0f, 0f, 1f, 0f, 0f, -1f);
        assertTrue(w.inInteractRange(0f, -2f));
        assertFalse(w.inInteractRange(0f, 8f));
    }
}
