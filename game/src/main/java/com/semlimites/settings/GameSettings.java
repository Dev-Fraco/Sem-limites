package com.semlimites.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.semlimites.camera.CameraTuning;
import com.semlimites.input.Sensitivity;
import com.semlimites.world.MedievalWall;

/**
 * Configurações editáveis do jogo. Uma única instância, lida por todas as telas: quando um valor muda na tela de
 * configurações, a sala de treino e a arena passam a usar o novo valor no mesmo instante (sem reabrir o jogo).
 *
 * Sensibilidades: os 7 itens de {@link Sensitivity}. Câmera: distância, altura do pivô, lado do ombro e campo de visão.
 */
public final class GameSettings {
    public static final int SENS_COUNT = Sensitivity.NAMES.length;
    public static final String[] CAMERA_NAMES = {"Distancia da camera", "Altura do pivo", "Ombro (lado)", "Campo de visao", "Distancia da muralha"};
    public static final String[] CAMERA_UNITS = {" m", " m", " m", " graus", " m"};
    private static final float[] CAMERA_MIN = {1.0f, 1.8f, 0.0f, 50f, 1.5f};
    private static final float[] CAMERA_MAX = {4.0f, 3.4f, 0.8f, 85f, 8.0f};
    /** Índice do item "Distancia da muralha" (na parte de câmera da tela). */
    public static final int WALL_REACH = 4;
    public static final int CAMERA_COUNT = CAMERA_NAMES.length;
    /** Linhas da tela: sensibilidades primeiro, depois câmera. */
    public static final int ITEM_COUNT = SENS_COUNT + CAMERA_COUNT;

    private static final String CAM_PREFS = "camera_settings_sem_limites_v1";
    private static GameSettings instance;

    private final Sensitivity sensitivity = new Sensitivity();
    private final float[] camera = new float[CAMERA_COUNT];

    private GameSettings() {
        resetCamera();
    }

    /** A instância compartilhada; carrega as preferências na primeira vez. */
    public static GameSettings get() {
        if (instance == null) {
            instance = new GameSettings();
            instance.load();
        }
        return instance;
    }

    public Sensitivity sensitivity() { return sensitivity; }

    /** Distância (m) em que a muralha aparece na frente do jogador. */
    public float wallReach() { return camera[WALL_REACH]; }

    /** Valor real de um item de câmera (metros ou graus). */
    public float camera(int i) { return camera[i]; }

    /** Define um item de câmera, limitado à faixa do item. */
    public void setCamera(int i, float v) {
        camera[i] = Math.max(CAMERA_MIN[i], Math.min(CAMERA_MAX[i], v));
    }

    /** Posição de um item de câmera na barra, de 0 a 200. */
    public int cameraSlider(int i) {
        return Math.round(200f * (camera[i] - CAMERA_MIN[i]) / (CAMERA_MAX[i] - CAMERA_MIN[i]));
    }

    /** Ajusta um item de câmera pela posição da barra (0 a 200). */
    public void setCameraSlider(int i, int s) {
        setCamera(i, CAMERA_MIN[i] + (CAMERA_MAX[i] - CAMERA_MIN[i]) * Math.max(0, Math.min(200, s)) / 200f);
    }

    /** Valores padrão da câmera (os do pacote de câmera). */
    public void resetCamera() {
        CameraTuning d = new CameraTuning();
        camera[0] = d.followDistance;
        camera[1] = d.targetHeight;
        camera[2] = d.shoulderOffset;
        camera[3] = d.normalFieldOfView;
        camera[WALL_REACH] = MedievalWall.REACH_M;
    }

    /** Restaura todas as configurações. */
    public void resetAll() {
        sensitivity.reset();
        resetCamera();
    }

    /** Copia os valores de câmera para o pacote de câmera (chamado a cada quadro pela sala de treino). */
    public void applyTo(CameraTuning t) {
        t.followDistance = camera[0];
        t.targetHeight = camera[1];
        t.aimTargetHeight = camera[1];
        t.shoulderOffset = camera[2];
        t.normalFieldOfView = camera[3];
    }

    public void load() {
        AimSettingsStore.load(sensitivity);
        try {
            Preferences p = Gdx.app.getPreferences(CAM_PREFS);
            for (int i = 0; i < CAMERA_COUNT; i++) {
                float v = p.getFloat("c" + i, Float.NaN);
                if (!Float.isNaN(v)) setCamera(i, v);
            }
        } catch (Throwable t) {
            // sem preferências: padrão
        }
    }

    public void save() {
        AimSettingsStore.save(sensitivity);
        try {
            Preferences p = Gdx.app.getPreferences(CAM_PREFS);
            for (int i = 0; i < CAMERA_COUNT; i++) p.putFloat("c" + i, camera[i]);
            p.flush();
        } catch (Throwable t) {
            // não salvou: vale até fechar o jogo
        }
    }
}
