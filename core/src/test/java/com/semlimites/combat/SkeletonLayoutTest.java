package com.semlimites.combat;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hitboxes por região a partir de um esqueleto de referência (mundo, pés em y=0, de frente para +Z). */
class SkeletonLayoutTest {
    /** Pose T do rig exportado (rig.json, mundo, metros). Lado esquerdo em +X, como no rig. */
    private static Map<String, Vector3> skeleton() {
        Map<String, Vector3> b = new HashMap<>();
        b.put("Hips", v(0, 1.058f, 0.005f));
        b.put("Spine", v(0, 1.149f, -0.028f));
        b.put("Spine1", v(0, 1.22f, -0.019f));
        b.put("Spine2", v(0, 1.287f, -0.029f));
        b.put("Neck", v(0, 1.654f, 0.013f));
        b.put("Head", v(0, 1.756f, 0.047f));
        b.put("HeadTop_End", v(0, 1.92f, 0.044f));
        for (String side : new String[]{"Left", "Right"}) {
            float s = side.equals("Left") ? 1f : -1f;
            b.put(side + "Shoulder", v(s * 0.024f, 1.575f, 0.028f));
            b.put(side + "Arm", v(s * 0.209f, 1.545f, 0.02f));
            b.put(side + "ForeArm", v(s * 0.488f, 1.545f, 0.02f));
            b.put(side + "Hand", v(s * 0.773f, 1.545f, 0.02f));
            b.put(side + "UpLeg", v(s * 0.116f, 1.05f, -0.006f));
            b.put(side + "Leg", v(s * 0.159f, 0.589f, 0.03f));
            b.put(side + "Foot", v(s * 0.209f, 0.105f, 0.012f));
        }
        return b;
    }

    private static Vector3 v(float x, float y, float z) {
        return new Vector3(x, y, z);
    }

    private static BodyRegion hit(float x, float y) {
        List<Capsule> caps = new ArrayList<>();
        SkeletonLayout.build(skeleton(), SkeletonLayout.standard(), caps);
        Ray r = new Ray(v(x, y, -3f), v(0, 0, 1));
        ShotResolver.Result res = ShotResolver.resolveCapsules(r, 50f, new Colliders(), caps);
        assertEquals(ShotResolver.Kind.BODY, res.kind, "tiro em (" + x + "," + y + ") deveria acertar");
        return res.region;
    }

    @Test
    void cabecaSoPelaRegiaoDaCabeca() {
        assertEquals(BodyRegion.HEAD, hit(0f, 1.85f));
    }

    @Test
    void pescocoAparecePeloOssoNeckEntreOTroncoEACabeca() {
        // Neck vai de 1,55 a 1,62 m no esqueleto de referência. A ponta do tronco termina em 1,58 m (80% do Spine2)
        // com raio 0,12 m. O pescoço fica acima do topo do tronco e abaixo da base da cabeça (0,25 do Head).
        assertEquals(BodyRegion.NECK, hit(0f, 1.72f));
    }

    @Test
    void peitoAUmMetroEQuarentaENoveNaoEhCabeca() {
        // altura da mira de quem está em pé: 1,49 m. Não pode contar como cabeça.
        BodyRegion r = hit(0f, 1.49f);
        assertEquals(BodyRegion.TORSO, r);
        assertTrue(r != BodyRegion.HEAD);
    }

    @Test
    void bracoEsquerdoEDireitoSaoRegioesDiferentes() {
        assertEquals(BodyRegion.ARM_LEFT, hit(0.35f, 1.545f));
        assertEquals(BodyRegion.ARM_RIGHT, hit(-0.35f, 1.545f));
    }

    @Test
    void pernaEsquerdaEDireitaSaoRegioesDiferentes() {
        assertEquals(BodyRegion.LEG_LEFT, hit(0.14f, 0.8f));
        assertEquals(BodyRegion.LEG_RIGHT, hit(-0.14f, 0.8f));
    }

    @Test
    void ossoAusenteIgnoraOSegmento() {
        Map<String, Vector3> b = skeleton();
        b.remove("Head");
        List<Capsule> caps = new ArrayList<>();
        SkeletonLayout.build(b, SkeletonLayout.standard(), caps);
        assertTrue(caps.stream().noneMatch(c -> c.region == BodyRegion.HEAD), "sem osso Head não há cabeça");
    }

    @Test
    void paredeBloqueiaOTiroNaCabeca() {
        List<Capsule> caps = new ArrayList<>();
        SkeletonLayout.build(skeleton(), SkeletonLayout.standard(), caps);
        Colliders world = new Colliders();
        world.addBox(0f, 1.6f, -1f, 2f, 3f, 0.3f);
        ShotResolver.Result res = ShotResolver.resolveCapsules(new Ray(v(0, 1.85f, -3f), v(0, 0, 1)), 50f, world, caps);
        assertEquals(ShotResolver.Kind.WORLD, res.kind, "a parede está entre o tiro e a cabeça");
    }

    @Test
    void regioesTemMultiplicadorDeDano() {
        assertEquals(2.0f, BodyRegion.HEAD.multiplier, 0f);
        assertEquals(1.5f, BodyRegion.NECK.multiplier, 0f);
        assertNotNull(BodyRegion.LEG_RIGHT.label);
    }
}
