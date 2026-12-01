package com.semlimites.camera;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.semlimites.weapons.Sight;
import com.semlimites.world.Colliders;

/**
 * Ponte entre o jogo e a câmera de ombro do pacote ({@link ThirdPersonCameraController}).
 *
 * Convenção: o jogo usa yaw 0 = +Z (como {@link ThirdPersonRig}); o pacote usa yaw 0 = -Z. A conversão é
 * {@code yawJogo = 180 - yawPacote}, e vale para a frente e para a direita ao mesmo tempo. O pitch tem o mesmo sinal
 * nos dois (positivo = olhando para baixo). Assim o corpo, o movimento e a mira continuam no referencial do jogo.
 *
 * Colisão: a distância segura vem do {@link Colliders} do jogo (a mesma consulta de mundo dos tiros). O personagem
 * não está nesse conjunto, então a câmera não colide com o próprio modelo.
 */
public final class ShoulderCameraRig {
    private final ThirdPersonCameraController controller;
    private final PerspectiveCamera camera;
    private final CameraTuning tuning = new CameraTuning();

    /** Valores de câmera deste rig (podem ser alterados ao vivo pelas configurações). */
    public CameraTuning tuning() { return tuning; }
    private final Vector3 tmp = new Vector3();

    public ShoulderCameraRig(PerspectiveCamera camera, Colliders colliders) {
        this.camera = camera;
        this.controller = new ThirdPersonCameraController(camera, tuning, new ColliderResolver(colliders));
    }

    /** yaw do pacote -> yaw do jogo. */
    static float toGame(float pkgYaw) {
        return ThirdPersonRig.wrap(180f - pkgYaw);
    }

    /** yaw do jogo -> yaw do pacote. */
    static float toPkg(float gameYaw) {
        return 180f - gameYaw;
    }

    /** Yaw da câmera no jogo (graus, 0 a 360). */
    public float yawDeg() { return toGame(controller.getCameraYawDegrees()); }

    /** Pitch da câmera (graus; positivo = olhando para baixo). */
    public float pitchDeg() { return controller.getCameraPitchDegrees(); }

    /** Define a orientação (graus), usada pelo coordenador de mira. */
    public void setOrientation(float yawDeg, float pitchDeg) {
        controller.setLook(toPkg(yawDeg), pitchDeg);
    }

    /** Gira a câmera pelo arrasto ou pela assistência, em graus (mesmo sentido de {@link ThirdPersonRig#rotate}). */
    public void rotate(float dYawDeg, float dPitchDeg) {
        controller.setLook(controller.getCameraYawDegrees() - dYawDeg, controller.getCameraPitchDegrees() + dPitchDeg);
    }

    /** Direção para onde a câmera olha (vetor unitário). */
    public Vector3 forward(Vector3 out) {
        return forwardOf(yawDeg(), pitchDeg(), out);
    }

    /** Horizontal para a frente da câmera (sem inclinação). */
    public Vector3 forwardFlat(Vector3 out) {
        return forwardFlatOf(yawDeg(), out);
    }

    /** Horizontal à direita da câmera (mesma convenção de {@link ThirdPersonRig#rightFlat}). */
    public Vector3 rightFlat(Vector3 out) {
        return rightFlatOf(yawDeg(), out);
    }

    /** Direção de visão para um yaw e pitch do JOGO (função pura, sem câmera). */
    static Vector3 forwardOf(float gameYawDeg, float pitchDeg, Vector3 out) {
        float y = MathUtils.degreesToRadians * gameYawDeg, p = MathUtils.degreesToRadians * pitchDeg;
        return out.set(MathUtils.sin(y) * MathUtils.cos(p), -MathUtils.sin(p), MathUtils.cos(y) * MathUtils.cos(p));
    }

    static Vector3 forwardFlatOf(float gameYawDeg, Vector3 out) {
        float y = MathUtils.degreesToRadians * gameYawDeg;
        return out.set(MathUtils.sin(y), 0f, MathUtils.cos(y));
    }

    static Vector3 rightFlatOf(float gameYawDeg, Vector3 out) {
        float y = MathUtils.degreesToRadians * gameYawDeg;
        return out.set(-MathUtils.cos(y), 0f, MathUtils.sin(y));
    }

    /**
     * Distância segura do braço (pivô até a câmera), descontando a margem. Se não há caixa no caminho, devolve
     * {@code desiredLen}. Função pura, sem câmera.
     */
    static float safeArmLength(Colliders colliders, Vector3 pivot, Vector3 desiredCamera, float desiredLen,
                               float padding, float probeRadius) {
        if (desiredLen <= 1e-4f) return desiredLen;
        Vector3 dir = new Vector3(desiredCamera).sub(pivot).nor();
        float hit = colliders.raycast(new Ray(new Vector3(pivot), dir), desiredLen);
        if (hit >= desiredLen) return desiredLen;
        return Math.max(0f, hit - Math.max(0f, padding + probeRadius));
    }

    /**
     * Um quadro, depois de ler o joystick e antes de renderizar.
     *
     * @param feet         posição dos pés do personagem (raiz)
     * @param bodyYawDeg   yaw do corpo no jogo (usado só na inicialização do pacote)
     * @param joyX,joyY    analógico (balanço sutil de caminhada)
     * @param sprinting    corrida ativa
     */
    public void update(float dt, Vector3 feet, float bodyYawDeg, float joyX, float joyY, boolean sprinting) {
        controller.update(dt, feet, toPkg(bodyYawDeg), joyX, joyY, sprinting);
    }

    /** Perfil de mira: GERAL quando não há mira aberta. */
    public void setAimProfile(CameraAimProfile profile) {
        controller.setAimProfile(profile);
    }

    /** Mapeamento da mira do jogo ({@link Sight}) para o perfil da câmera. */
    public static CameraAimProfile profileFor(Sight sight) {
        switch (sight) {
            case RED_DOT:
            case HOLO: return CameraAimProfile.RED_DOT;
            case X2: return CameraAimProfile.SCOPE_2X;
            case X4: return CameraAimProfile.SCOPE_4X;
            case SNIPER: return CameraAimProfile.SNIPER;
            default: return CameraAimProfile.GENERAL;
        }
    }

    /**
     * Coice de um tiro, em graus: subida (positiva = para cima) e deriva lateral (positiva = para a esquerda do jogo).
     * O pacote é invertido no lateral: o sinal é trocado aqui.
     */
    public void addRecoil(float upDeg, float sideGameDeg) {
        controller.addRecoil(upDeg, -sideGameDeg);
    }

    /** Posição da câmera no mundo. */
    public Vector3 cameraPosition(Vector3 out) {
        return out.set(camera.position);
    }

    /** Campo de visão atual (graus). */
    public float fovDeg() { return camera.fieldOfView; }

    /** Comprimento do braço (pivô até a câmera) depois da colisão, em metros. */
    public float armLengthM() { return controller.getArmLength(); }

    /** Resolve a colisão da câmera com as caixas do mundo, descontando a margem do pacote. */
    private static final class ColliderResolver implements CameraCollisionResolver {
        private final Colliders colliders;

        ColliderResolver(Colliders colliders) {
            this.colliders = colliders;
        }

        @Override
        public float resolveSafeArmLength(Vector3 pivot, Vector3 desiredCameraPosition,
                                          float desiredArmLength, float padding, float probeRadius) {
            return safeArmLength(colliders, pivot, desiredCameraPosition, desiredArmLength, padding, probeRadius);
        }
    }
}
