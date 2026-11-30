package com.semlimites.character;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g3d.model.Animation;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.scene.SceneAsset;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cache dos assets do personagem: o modelo Medium é carregado UMA vez (malhas, materiais, texturas na GPU), e os
 * clipes aprovados são lidos uma vez. Jogador e bot são instâncias baseadas neste cache (ver {@link CharacterRig}).
 * Descarte com {@link #dispose()} ao sair do jogo.
 */
public final class CharacterAssets {
    /** Pasta de assets de execução (relativa à raiz de assets do jogo). */
    public static final String DIR = "characters/sem-limites-operador/";
    public static final String MODEL = DIR + "medium_1024.glb";
    /** Clipes aprovados (origem CMU documentada). Nenhum outro é carregado. */
    public static final String[] CLIPS = {"walk", "run", "jump", "strafe_left", "strafe_right"};

    private static CharacterAssets instance;

    public final SceneAsset model;
    private final Map<String, Animation> clips;

    private CharacterAssets(SceneAsset model, Map<String, Animation> clips) {
        this.model = model;
        this.clips = Collections.unmodifiableMap(clips);
    }

    /** Carrega (uma vez) o modelo e os clipes. Lança exceção com a causa se algo faltar. */
    public static synchronized CharacterAssets get() {
        if (instance != null) return instance;
        FileHandle modelFile = Gdx.files.internal(MODEL);
        if (!modelFile.exists()) {
            throw new IllegalStateException("modelo ausente: " + modelFile.path());
        }
        SceneAsset model = new GLBLoader().load(modelFile);
        Map<String, Animation> clips = new LinkedHashMap<>();
        for (String name : CLIPS) {
            FileHandle f = Gdx.files.internal(DIR + "clips/SemLimites_Operador@" + name + ".glb");
            if (!f.exists()) throw new IllegalStateException("clipe ausente: " + f.path());
            SceneAsset c = new GLBLoader().load(f);
            if (c.animations.size == 0) throw new IllegalStateException("clipe sem animação: " + name);
            clips.put(name, c.animations.first());
        }
        instance = new CharacterAssets(model, clips);
        return instance;
    }

    public Animation clip(String name) {
        Animation a = clips.get(name);
        if (a == null) throw new IllegalArgumentException("clipe não aprovado: " + name);
        return a;
    }

    public Iterable<Animation> clips() {
        return clips.values();
    }

    public static synchronized void dispose() {
        if (instance == null) return;
        instance.model.dispose();
        instance = null;
    }
}
