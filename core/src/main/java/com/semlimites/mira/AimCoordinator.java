package com.semlimites.mira;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;

import java.util.ArrayList;
import java.util.List;

/**
 * Ligação entre o AimAssist existente (sem alterações) e os três comportamentos de mira configuráveis:
 *
 * PADRAO: a assistência ajuda a alinhar o alvo dentro da região configurada (AimTuning), com preferência pelo
 *   torso, e acompanhamento limitado. Vale enquanto ATIRAR está pressionado.
 * PRECISO_AO_MIRAR: igual ao PADRÃO fora da mira; com mira óptica aberta, o acompanhamento automático é desligado e o
 *   jogador controla o alvo com a mão.
 * CONTROLE_TOTAL: sem assistência. A câmera é só o que o jogador arrasta.
 *
 * A assistência não é reimplementada: quem corrige a mira é {@link AimAssist#update}. Este objeto só escolhe, a cada
 * quadro, se ela age, e converte os ângulos (o AimAssist usa radianos com o mesmo sinal de yaw e pitch do rig).
 */
public final class AimCoordinator {
    public enum Mode { PADRAO, PRECISO_AO_MIRAR, CONTROLE_TOTAL }

    /** Resultado do quadro: orientação final da mira (graus) e se a assistência agiu. */
    public static final class Result {
        public float yawDeg, pitchDeg;
        public boolean assisted;
        public boolean locked;
    }

    private final AimAssist assist = new AimAssist();
    private final AimAssistLink.BotCandidate bot = new AimAssistLink.BotCandidate();
    private final List<AimAssistLink.BotCandidate> pool = new ArrayList<>();
    private final List<AimAssist.Candidato> candidatos = new ArrayList<>();
    private final Result out = new Result();

    public void reset() {
        assist.reset();
    }

    /**
     * Um quadro, com um alvo (o personagem de treino).
     *
     * @param yaw0Deg,pitch0Deg orientação da câmera antes do arrasto deste quadro
     * @param manYawDeg,manPitchDeg arrasto deste quadro (graus), já com a sensibilidade
     * @param aimingOptic mira óptica aberta neste quadro
     * @param firing ATIRAR pressionado
     * @param pressed ATIRAR foi apertado neste quadro (aquisição do alvo)
     * @param torso posição mundial do torso do alvo
     * @param origin origem da câmera (de onde saem os raios); o AimAssist usa como pivô
     * @param magnification ampliação da mira (reduz o raio do FOV de assistência)
     */
    public Result update(float dt, Mode mode, boolean aimingOptic, float yaw0Deg, float pitch0Deg,
                         float manYawDeg, float manPitchDeg, boolean firing, boolean pressed,
                         Vector3 torso, boolean alive, Colliders colliders, Vector3 origin, float rangeM,
                         float magnification) {
        bot.set(torso, alive);
        candidatos.clear();
        candidatos.add(bot);
        return run(dt, mode, aimingOptic, yaw0Deg, pitch0Deg, manYawDeg, manPitchDeg, firing, pressed,
                colliders, origin, rangeM, magnification);
    }

    /**
     * Um quadro, com vários alvos (a arena de mira). {@code torsos[i]} e {@code vivos[i]} para i &lt; n. Sem alvo
     * vivo, a mira é só a do jogador.
     */
    public Result updateAlvos(float dt, Mode mode, boolean aimingOptic, float yaw0Deg, float pitch0Deg,
                              float manYawDeg, float manPitchDeg, boolean firing, boolean pressed,
                              Vector3[] torsos, boolean[] vivos, int n, Colliders colliders, Vector3 origin,
                              float rangeM, float magnification) {
        while (pool.size() < n) pool.add(new AimAssistLink.BotCandidate());
        candidatos.clear();
        for (int i = 0; i < n; i++) {
            pool.get(i).set(torsos[i], vivos[i]);
            if (vivos[i]) candidatos.add(pool.get(i));
        }
        return run(dt, mode, aimingOptic, yaw0Deg, pitch0Deg, manYawDeg, manPitchDeg, firing, pressed,
                colliders, origin, rangeM, magnification);
    }

    private Result run(float dt, Mode mode, boolean aimingOptic, float yaw0Deg, float pitch0Deg,
                       float manYawDeg, float manPitchDeg, boolean firing, boolean pressed,
                       Colliders colliders, Vector3 origin, float rangeM, float magnification) {
        boolean assistOn = mode == Mode.PADRAO || (mode == Mode.PRECISO_AO_MIRAR && !aimingOptic);
        out.assisted = false;
        out.locked = false;
        if (!assistOn || candidatos.isEmpty()) {
            assist.reset();
            out.yawDeg = yaw0Deg + manYawDeg;
            out.pitchDeg = pitch0Deg + manPitchDeg;
            return out;
        }
        float fovGrau = AimTuning.fovBaseGrau / (float) Math.sqrt(Math.max(1f, magnification));
        AimAssist.Saida s = assist.update(dt,
                yaw0Deg * MathUtilsRad, pitch0Deg * MathUtilsRad,
                manYawDeg * MathUtilsRad, manPitchDeg * MathUtilsRad,
                firing, pressed, candidatos,
                AimAssistLink.visaoPelasParedes(colliders),
                AimAssistLink.pivoDaCamera(origin),
                fovGrau, rangeM, origin);
        out.yawDeg = s.yaw / MathUtilsRad;
        out.pitchDeg = s.pitch / MathUtilsRad;
        out.assisted = s.snap || s.ativa;
        out.locked = s.ativa;
        return out;
    }

    private static final float MathUtilsRad = (float) (Math.PI / 180.0);
}
