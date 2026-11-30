package com.semlimites.camera;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThirdPersonRigTest {
    @Test
    void inclinacaoFicaNosLimites() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(0f, 500f);
        assertEquals(ThirdPersonRig.MAX_PITCH_DEG, rig.pitchDeg(), 1e-4f);
        rig.rotate(0f, -1000f);
        assertEquals(ThirdPersonRig.MIN_PITCH_DEG, rig.pitchDeg(), 1e-4f);
    }

    @Test
    void cameraNuncaFicaAbaixoDoChaoNaDistanciaMaxima() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(0f, -500f);                              // inclinação mínima
        rig.zoom(100f);                                     // distância máxima
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        float y = rig.cameraPosition(pivot, new Vector3()).y;
        assertTrue(y > 0.3f, "a câmera tem que ficar acima do chão: y=" + y);
    }

    @Test
    void guinadaDandoVoltaSemEstourar() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(370f, 0f);
        assertEquals(10f, rig.yawDeg(), 1e-3f);
        rig.rotate(-30f, 0f);
        assertEquals(340f, rig.yawDeg(), 1e-3f);
    }

    @Test
    void cameraFicaAtrasDoPivoNaDistanciaConfigurada() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(123f, 25f);
        Vector3 pivot = new Vector3(4f, 1.5f, -2f);
        Vector3 forward = rig.forward(new Vector3());
        Vector3 cam = rig.cameraPosition(pivot, new Vector3());
        assertEquals(1f, forward.len(), 1e-4f);
        assertEquals(rig.distanceM(), cam.dst(pivot), 1e-4f);
        assertTrue(new Vector3(pivot).sub(cam).dot(forward) > 0f, "a câmera olha para o pivô");
    }

    @Test
    void zoomRespeitaOsLimites() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.zoom(-100f);
        assertEquals(ThirdPersonRig.MIN_DISTANCE_M, rig.distanceM(), 1e-4f);
        rig.zoom(100f);
        assertEquals(ThirdPersonRig.MAX_DISTANCE_M, rig.distanceM(), 1e-4f);
    }

    @Test
    void direitaEFrenteHorizontaisSaoPerpendiculares() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(57f, 0f);
        Vector3 f = rig.forwardFlat(new Vector3());
        Vector3 r = rig.rightFlat(new Vector3());
        assertEquals(0f, f.dot(r), 1e-5f);
        assertEquals(1f, r.len(), 1e-5f);
    }

    /**
     * Matriz de visão da câmera do rig (mesma posição e direção que o jogo usa). Não usa {@code Camera.update()}:
     * a projeção do libGDX depende de código nativo, indisponível em teste unitário.
     */
    private static Matrix4 viewOf(ThirdPersonRig rig, Vector3 pivot) {
        Vector3 eye = rig.cameraPosition(pivot, new Vector3());
        Vector3 target = new Vector3(eye).add(rig.forward(new Vector3()));
        return new Matrix4().setToLookAt(eye, target, new Vector3(0f, 1f, 0f));
    }

    @Test
    void direitaDaCameraAparecePaDireitaDaTelaEmQualquerYaw() {
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        for (float yaw : new float[]{0f, 37f, 90f, 200f, 300f}) {
            ThirdPersonRig rig = new ThirdPersonRig();
            rig.rotate(yaw, 0f);
            Matrix4 view = viewOf(rig, pivot);
            Vector3 onRight = new Vector3(pivot).mulAdd(rig.rightFlat(new Vector3()), 3f);
            Vector3 onLeft = new Vector3(pivot).mulAdd(rig.rightFlat(new Vector3()), -3f);
            // no espaço da câmera, x positivo é o lado direito da tela
            float xr = new Vector3(onRight).mul(view).x;
            float xl = new Vector3(onLeft).mul(view).x;
            assertTrue(xr > 0f && xl < 0f, "yaw " + yaw + ": direita=" + xr + " esquerda=" + xl);
        }
    }

    @Test
    void direitaEhFrenteCruzadoComCima() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(123f, 0f);
        Vector3 cross = rig.forwardFlat(new Vector3()).crs(0f, 1f, 0f);
        assertEquals(0f, cross.dst(rig.rightFlat(new Vector3())), 1e-5f);
    }

    @Test
    void arrastarParaDireitaFazAVisaoIrParaADireita() {
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(40f, 0f);
        Vector3 rightBefore = rig.rightFlat(new Vector3());
        rig.rotate(-30f, 0f);                                 // o que LookDrag faz com um arrasto para a direita
        Vector3 newForward = rig.forwardFlat(new Vector3());
        assertTrue(newForward.dot(rightBefore) > 0f, "a nova direção olha para o lado direito de antes");
    }

    @Test
    void arrastarParaCimaSobeACameraEOlhaParaBaixo() {
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        ThirdPersonRig rig = new ThirdPersonRig();
        float yBefore = rig.cameraPosition(pivot, new Vector3()).y;
        rig.rotate(0f, 20f);                                  // o que LookDrag faz com um arrasto para cima
        Vector3 cam = rig.cameraPosition(pivot, new Vector3());
        assertTrue(cam.y > yBefore, "a câmera sobe: " + yBefore + " -> " + cam.y);
        assertTrue(rig.forward(new Vector3()).y < 0f, "e olha para baixo, para o personagem");
    }

    @Test
    void limitesVerticaisPermitemOlharMuitoParaCimaEParaBaixo() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(0f, 1000f);
        assertEquals(ThirdPersonRig.MAX_PITCH_DEG, rig.pitchDeg(), 1e-4f);
        assertTrue(ThirdPersonRig.MAX_PITCH_DEG >= 75f, "olha bem para baixo (pés e terreno)");
        rig.rotate(0f, -1000f);
        assertEquals(ThirdPersonRig.MIN_PITCH_DEG, rig.pitchDeg(), 1e-4f);
        assertTrue(ThirdPersonRig.MIN_PITCH_DEG <= -25f, "olha bastante para cima (horizonte e céu)");
    }

    @Test
    void cameraNuncaFicaAbaixoDoChaoEmNenhumPitch() {
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        for (float p = ThirdPersonRig.MIN_PITCH_DEG; p <= ThirdPersonRig.MAX_PITCH_DEG; p += 2f) {
            ThirdPersonRig rig = new ThirdPersonRig();
            rig.rotate(0f, p);
            rig.zoom(100f);                               // distância máxima
            float y = rig.cameraPosition(pivot, new Vector3()).y;
            assertTrue(y >= ThirdPersonRig.FLOOR_CLEARANCE_M - 1e-3f, "pitch " + p + ": câmera em y=" + y);
        }
    }

    @Test
    void olharParaCimaAproximaACameraSemPassarDoPivo() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(0f, -30f);
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        Vector3 cam = rig.cameraPosition(pivot, new Vector3());
        assertTrue(cam.dst(pivot) < rig.distanceM(), "a distância foi reduzida pelo chão");
        assertTrue(new Vector3(pivot).sub(cam).dot(rig.forward(new Vector3())) > 0f, "continua olhando para o pivô");
    }

    @Test
    void varredura360EmYawNaoInverteOsEixos() {
        ThirdPersonRig rig = new ThirdPersonRig();
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        for (int i = 0; i < 36; i++) {
            Vector3 right = rig.rightFlat(new Vector3());
            Vector3 f = rig.forwardFlat(new Vector3());
            assertEquals(0f, f.dot(right), 1e-4f);
            assertEquals(0f, f.crs(0f, 1f, 0f).dst(right), 1e-4f, "direita = frente × cima em todo yaw");
            rig.rotate(10f, 0f);
        }
        assertEquals(0f, rig.yawDeg(), 1e-3f, "volta ao início depois de 360°");
    }

    @Test
    void ombroDireitoDeslocaAOrigemParaADireitaDoCorpo() {
        ThirdPersonRig rig = new ThirdPersonRig();
        Vector3 pivot = new Vector3(2f, 1.5f, -3f);
        Vector3 right = new Vector3(-1f, 0f, 0f);       // corpo olhando para +Z: direita = -X
        Vector3 origem = rig.aimOrigin(pivot, right, new Vector3());
        assertEquals(rig.shoulderOffsetM(), origem.dst(pivot), 1e-5f);
        assertTrue(origem.x < pivot.x, "deslocado para a direita (-X) do corpo");
        assertEquals(pivot.y, origem.y, 1e-6f);
    }

    @Test
    void origemDaCameraSoMudaComOGiroDaCamera() {
        // Regressão: o ombro usa a direita da CÂMERA. Com a câmera parada, a origem não muda (o corpo girar não entra aqui).
        ThirdPersonRig rig = new ThirdPersonRig();
        Vector3 pivot = new Vector3(0f, 1.5f, 0f);
        Vector3 right = new Vector3();
        rig.rightFlat(right);
        Vector3 antes = rig.aimOrigin(pivot, right, new Vector3());
        Vector3 depois = rig.aimOrigin(pivot, right, new Vector3());
        assertEquals(0f, antes.dst(depois), 1e-6f, "mesma câmera, mesma origem");

        rig.rotate(90f, 0f);
        rig.rightFlat(right);
        Vector3 girada = rig.aimOrigin(pivot, right, new Vector3());
        assertEquals(rig.shoulderOffsetM(), girada.dst(pivot), 1e-5f, "distância do ombro ao pivô é constante");
        assertTrue(antes.dst(girada) > 0.1f, "girar a câmera muda a origem");

        rig.rotate(270f, 0f);
        rig.rightFlat(right);
        Vector3 volta = rig.aimOrigin(pivot, right, new Vector3());
        assertEquals(0f, antes.dst(volta), 1e-4f, "360° de giro volta à mesma origem");
    }

    @Test
    void deslocamentoDoOmbroTemLimite() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.setShoulderOffsetM(5f);
        assertEquals(ThirdPersonRig.SHOULDER_OFFSET_MAX_M, rig.shoulderOffsetM(), 1e-6f);
        rig.setShoulderOffsetM(-1f);
        assertEquals(0f, rig.shoulderOffsetM(), 1e-6f);
    }

    @Test
    void coiceDoDisparoSobeAVisaoSemMexerNoMovimento() {
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(30f, 0f);
        Vector3 fwdAntes = rig.forward(new Vector3());
        Vector3 flatAntes = rig.forwardFlat(new Vector3());
        rig.setKick(2f, 0f);
        assertTrue(rig.forward(new Vector3()).dst(fwdAntes) > 1e-4f, "o coice muda a visão");
        assertEquals(flatAntes.x, rig.forwardFlat(new Vector3()).x, 1e-6f, "o movimento não muda");
        rig.setKick(0f, 0f);
        assertEquals(fwdAntes.dst(rig.forward(new Vector3())), 0f, 1e-6f, "sem coice, a visão volta");
    }
}
