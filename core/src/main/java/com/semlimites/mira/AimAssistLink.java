package com.semlimites.mira;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.semlimites.world.Colliders;

/**
 * Ligação PREPARADA entre a mira fornecida (AimAssist, sem alterações) e a sala de treinamento: câmera, jogador,
 * bot, pontos de mira e paredes. Fica no mesmo pacote de AimAssist (ele é package-private) e não cria lógica de
 * assistência: só traduz os dados do jogo para os contratos {@code AimAssist.Candidato}, {@code AimAssist.Visao} e
 * {@code AimAssist.Pivo}. Desligada por padrão: o sistema de mira não é chamado enquanto isso não for decidido.
 */
public final class AimAssistLink {
    /** Chave de ativação. Não ligar sem validar a mira no personagem real. */
    public boolean enabled = false;

    /** Alvo = o bot. O abdômen é o ponto de mira do tronco (mundo), que acompanha a animação. */
    public static final class BotCandidate implements AimAssist.Candidato {
        private final Vector3 abdomen = new Vector3();
        private boolean alive = true;

        public void set(Vector3 torsoWorld, boolean alive) {
            abdomen.set(torsoWorld);
            this.alive = alive;
        }

        @Override public boolean vivo() { return alive; }
        @Override public Vector3 abdomen() { return abdomen; }
    }

    /** Linha de visão: a origem vê o destino se nenhuma parede do cenário estiver no caminho. */
    public static AimAssist.Visao visaoPelasParedes(final Colliders colliders) {
        return (origem, destino) -> {
            Vector3 dir = new Vector3(destino).sub(origem);
            float len = dir.len();
            if (len <= 1e-6f) return true;
            dir.scl(1f / len);
            return colliders.raycast(new Ray(origem, dir), len) >= len;
        };
    }

    /** Pivô da câmera para um yaw: o ponto pelo qual a mira passa (cabeça do jogador). */
    public static AimAssist.Pivo pivoDaCamera(final Vector3 playerHead) {
        return (yawDeg, out) -> out.set(playerHead);
    }
}
