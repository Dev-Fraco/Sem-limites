package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeployedWallsTest {
    private static final float ARENA = 28f;

    @Test
    void paredeImplantadaBloqueiaOCaminho() {
        Colliders c = new Colliders();
        DeployedWalls w = new DeployedWalls(c, ARENA);
        Vector3 player = new Vector3(0f, 0f, 0f);
        Vector3 centro = DeployedWalls.spot(player, 0f, 1f, new Vector3());   // frente em +Z
        assertTrue(w.placeAt(centro, 0f, 1f, player));
        assertEquals(1, w.count());
        assertTrue(c.raycast(new com.badlogic.gdx.math.collision.Ray(new Vector3(0f, 0.8f, 0f), new Vector3(0f, 0f, 1f)), 10f)
                < DeployedWalls.REACH_M + 1f, "a parede está no caminho do tiro");
    }

    @Test
    void eixoSegueAFrenteDoCorpo() {
        Vector3 player = new Vector3(0f, 0f, 0f);
        Colliders c1 = new Colliders();
        DeployedWalls w1 = new DeployedWalls(c1, ARENA);
        Vector3 centroZ = DeployedWalls.spot(player, 0f, 1f, new Vector3());
        w1.placeAt(centroZ, 0f, 1f, player);
        // frente em Z: parede estendida em X (2,6 m de largura)
        assertEquals(DeployedWalls.WIDTH_M, c1.boxes().get(0).getWidth(), 1e-4f);

        Colliders c2 = new Colliders();
        DeployedWalls w2 = new DeployedWalls(c2, ARENA);
        Vector3 centroX = DeployedWalls.spot(player, 1f, 0f, new Vector3());
        w2.placeAt(centroX, 1f, 0f, player);
        assertEquals(DeployedWalls.DEPTH_M, c2.boxes().get(0).getWidth(), 1e-4f);
        assertEquals(DeployedWalls.WIDTH_M, c2.boxes().get(0).getDepth(), 1e-4f);
    }

    @Test
    void naoImplantaSobreObstaculoNemSobreOJogador() {
        Colliders c = new Colliders();
        c.addBox(0f, 0.6f, 2f, 2.4f, 1.2f, 0.7f);                  // cobertura à frente
        DeployedWalls w = new DeployedWalls(c, ARENA);
        Vector3 player = new Vector3(0f, 0f, 0f);
        Vector3 centro = DeployedWalls.spot(player, 0f, 1f, new Vector3());
        assertFalse(w.canPlace(centro, 0f, 1f, player), "em cima da cobertura");
        Vector3 perto = new Vector3(0f, 0f, 0.2f);                  // muito perto do jogador
        assertFalse(w.canPlace(perto, 0f, 1f, player));
    }

    @Test
    void naoImplantaForaDaArena() {
        DeployedWalls w = new DeployedWalls(new Colliders(), ARENA);
        Vector3 player = new Vector3(27f, 0f, 0f);
        Vector3 centro = DeployedWalls.spot(player, 1f, 0f, new Vector3());
        assertFalse(w.canPlace(centro, 1f, 0f, player));
    }

    @Test
    void limiteDeParedesNaSala() {
        Colliders c = new Colliders();
        DeployedWalls w = new DeployedWalls(c, ARENA);
        for (int i = 0; i < DeployedWalls.MAX_ACTIVE; i++) {
            Vector3 player = new Vector3(-20f + i * 10f, 0f, -20f);
            Vector3 centro = DeployedWalls.spot(player, 0f, 1f, new Vector3());
            assertTrue(w.placeAt(centro, 0f, 1f, player), "parede " + i);
        }
        Vector3 player = new Vector3(0f, 0f, 20f);
        assertFalse(w.canPlace(DeployedWalls.spot(player, 0f, 1f, new Vector3()), 0f, 1f, player), "limite atingido");
    }
}
