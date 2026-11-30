package com.semlimites.camera;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.weapons.Sight;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes das funções puras da ponte (sem PerspectiveCamera: criar uma câmera exige o libGDX nativo, que não carrega
 * em testes headless). A câmera em si é verificada no roteiro de câmera do desktop.
 */
class ShoulderCameraRigTest {
    private static final float EPS = 1e-4f;

    @Test
    void frenteEDireitaBatemComOIgualDoRigAtual() {
        // o pacote usa yaw 0 = -Z; a ponte converte para o jogo. Mesma direção que ThirdPersonRig para o mesmo ângulo.
        for (float yaw : new float[]{0f, 45f, 90f, 180f, 270f, 333f}) {
            for (float pitch : new float[]{-30f, 0f, 20f, 60f}) {
                ThirdPersonRig b = new ThirdPersonRig();
                b.setOrientation(yaw, pitch);
                Vector3 fa = ShoulderCameraRig.forwardOf(yaw, pitch, new Vector3());
                assertEquals(0f, fa.dst(b.forward(new Vector3())), EPS, "frente yaw=" + yaw + " pitch=" + pitch);
                Vector3 ra = ShoulderCameraRig.rightFlatOf(yaw, new Vector3());
                assertEquals(0f, ra.dst(b.rightFlat(new Vector3())), EPS, "direita yaw=" + yaw);
            }
        }
    }

    @Test
    void conversaoDeYawEIdaEVolta() {
        for (float yawPacote : new float[]{0f, 30f, 123f, 270f}) {
            float jogo = ShoulderCameraRig.toGame(yawPacote);
            // mesmo ângulo módulo 360 (o jogo normaliza para 0..360)
            assertEquals(ThirdPersonRig.wrap(yawPacote), ThirdPersonRig.wrap(ShoulderCameraRig.toPkg(jogo)), 1e-3f);
        }
        // yaw do pacote 0 (-Z) equivale a yaw do jogo 180 (-Z também: o jogo com 180 olha para -Z)
        assertEquals(180f, ShoulderCameraRig.toGame(0f), 1e-4f);
    }

    @Test
    void semCaixaOBracoTemADistanciaDesejada() {
        float d = ShoulderCameraRig.safeArmLength(new Colliders(), new Vector3(0f, 0f, 0f),
                new Vector3(0f, 0f, 3.55f), 3.55f, 0.25f, 0.16f);
        assertEquals(3.55f, d, EPS);
    }

    @Test
    void paredeAtrasDoPersonagemEncurtaOBraco() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.4f, 2f, 4f, 4f, 0.2f);          // parede a 2 m, entre o personagem e a câmera
        float d = ShoulderCameraRig.safeArmLength(c, new Vector3(0f, 0f, 0f),
                new Vector3(0f, 0f, 3.55f), 3.55f, 0.25f, 0.16f);
        // a parede está a ~1,9 m (face da caixa); desconta margem e raio da sonda
        assertTrue(d < 2.0f && d > 1.0f, "distância segura: " + d);
    }

    @Test
    void perfilDeMiraVemDaMiraDoJogo() {
        assertEquals(CameraAimProfile.GENERAL, ShoulderCameraRig.profileFor(Sight.NONE));
        assertEquals(CameraAimProfile.RED_DOT, ShoulderCameraRig.profileFor(Sight.RED_DOT));
        assertEquals(CameraAimProfile.RED_DOT, ShoulderCameraRig.profileFor(Sight.HOLO));
        assertEquals(CameraAimProfile.SCOPE_2X, ShoulderCameraRig.profileFor(Sight.X2));
        assertEquals(CameraAimProfile.SCOPE_4X, ShoulderCameraRig.profileFor(Sight.X4));
        assertEquals(CameraAimProfile.SNIPER, ShoulderCameraRig.profileFor(Sight.SNIPER));
    }
}
