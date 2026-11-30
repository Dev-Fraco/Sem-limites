package com.semlimites.combat;

import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShotResolverTest {
    private static final Vector3 BOT = new Vector3(0f, 0f, 20f);
    private static final Ray SHOT = new Ray(new Vector3(0f, 1.5f, 0f), new Vector3(0f, 0f, 1f));

    @Test
    void tiroLivreAcertaORegiaoDoAlvo() {
        ShotResolver.Result r = ShotResolver.resolve(SHOT, 150f, new Colliders(), HitboxSet.trainingProxy(), BOT);
        assertEquals(ShotResolver.Kind.BODY, r.kind);
        assertEquals(BodyRegion.TORSO, r.region);
    }

    @Test
    void paredeNoCaminhoImpedeOAcerto() {
        Colliders world = new Colliders();
        world.addBox(0f, 1.5f, 10f, 4f, 3f, 0.5f);
        ShotResolver.Result r = ShotResolver.resolve(SHOT, 150f, world, HitboxSet.trainingProxy(), BOT);
        assertEquals(ShotResolver.Kind.WORLD, r.kind);
        assertEquals(9.75f, r.distance, 1e-4f);
        assertEquals(null, r.region);
    }

    @Test
    void alvoAlemDoAlcanceNaoAcerta() {
        ShotResolver.Result r = ShotResolver.resolve(SHOT, 10f, new Colliders(), HitboxSet.trainingProxy(), BOT);
        assertEquals(ShotResolver.Kind.MISS, r.kind);
    }
}
