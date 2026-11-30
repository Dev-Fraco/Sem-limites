package com.semlimites.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Efeitos visuais de cada disparo, saindo da ponta do cano (socket "Muzzle"): clarão na boca, traçador da bala até o
 * ponto de mira e impacto no ponto atingido. O impacto depende da superfície: sangue no corpo, poeira no chão e faísca
 * na parede.
 *
 * Nada aqui causa dano: o dano continua no sistema de disparo. Os efeitos só mostram o que o sistema já decidiu.
 */
public final class ShotEffects implements Disposable {
    public enum Impact { NONE, BODY, FLOOR, WALL }

    public static final float FLASH_S = 0.06f;
    public static final float TRACER_S = 0.09f;
    public static final float IMPACT_S = 0.32f;
    private static final float TRACER_RADIUS_M = 0.014f;

    private final SceneManager sm;
    private final Model flashModel, tracerModel, bodyModel, dustModel, sparkModel;
    private final List<Fx> live = new ArrayList<>();
    private final Quaternion q = new Quaternion();
    private final Vector3 mid = new Vector3(), dir = new Vector3(), scale = new Vector3();

    private static final class Fx {
        final Scene scene;
        float leftS;
        Fx(Scene scene, float lifeS) {
            this.scene = scene;
            this.leftS = lifeS;
        }
    }

    public ShotEffects(SceneManager sm) {
        this.sm = sm;
        ModelBuilder mb = new ModelBuilder();
        long attrs = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        flashModel = mb.createSphere(0.13f, 0.13f, 0.13f, 10, 10, emissive(1f, 0.85f, 0.35f), attrs);
        tracerModel = mb.createBox(TRACER_RADIUS_M * 2f, TRACER_RADIUS_M * 2f, 1f, emissive(1f, 0.92f, 0.6f), attrs);
        bodyModel = mb.createSphere(0.14f, 0.14f, 0.14f, 10, 10, emissive(0.7f, 0.05f, 0.04f), attrs);
        dustModel = mb.createSphere(0.16f, 0.16f, 0.16f, 10, 10, emissive(0.62f, 0.58f, 0.5f), attrs);
        sparkModel = mb.createSphere(0.09f, 0.09f, 0.09f, 8, 8, emissive(1f, 0.8f, 0.25f), attrs);
    }

    /** Material PBR emissivo (cor sem sombreamento, para clarão, traçador e impacto). */
    private static Material emissive(float r, float g, float b) {
        return new Material(PBRColorAttribute.createBaseColorFactor(new Color(r, g, b, 1f)),
                PBRFloatAttribute.createMetallic(0f), PBRFloatAttribute.createRoughness(1f));
    }

    /**
     * Um disparo: clarão na boca, traçador de {@code muzzle} até {@code end}, e impacto no fim. Se não houve impacto
     * (tiro para o nada), só o clarão e o traçador até o alcance.
     */
    public void spawn(Vector3 muzzle, Vector3 end, Impact impact) {
        add(new ModelInstance(flashModel, muzzle.x, muzzle.y, muzzle.z), FLASH_S);

        dir.set(end).sub(muzzle);
        float len = dir.len();
        if (len > 1e-4f) {
            dir.scl(1f / len);
            mid.set(muzzle).mulAdd(dir, len * 0.5f);
            q.setFromCross(Vector3.Z, dir);
            scale.set(1f, 1f, len);
            ModelInstance tr = new ModelInstance(tracerModel);
            tr.transform.set(mid, q, scale);
            add(tr, TRACER_S);
        }

        switch (impact) {
            case BODY:
                add(new ModelInstance(bodyModel, end.x, end.y, end.z), IMPACT_S);
                break;
            case FLOOR:
                add(new ModelInstance(dustModel, end.x, Math.max(0.02f, end.y), end.z), IMPACT_S);
                break;
            case WALL:
                add(new ModelInstance(sparkModel, end.x, end.y, end.z), IMPACT_S);
                break;
            default:
                break;
        }
    }

    private void add(ModelInstance mi, float lifeS) {
        Scene s = new Scene(mi);
        sm.addScene(s);
        live.add(new Fx(s, lifeS));
    }

    /** Envelhece os efeitos e remove os que acabaram (clarão, traçador e impacto somem no tempo previsto). */
    public void update(float dt) {
        for (int i = live.size() - 1; i >= 0; i--) {
            Fx f = live.get(i);
            f.leftS -= dt;
            if (f.leftS <= 0f) {
                sm.removeScene(f.scene);
                live.remove(i);
            }
        }
    }

    public int liveCount() {
        return live.size();
    }

    @Override
    public void dispose() {
        for (Fx f : live) sm.removeScene(f.scene);
        live.clear();
        flashModel.dispose();
        tracerModel.dispose();
        bodyModel.dispose();
        dustModel.dispose();
        sparkModel.dispose();
    }
}
