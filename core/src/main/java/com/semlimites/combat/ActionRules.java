package com.semlimites.combat;

/**
 * Regras de prioridade entre as ações do personagem (combate e movimento). Centralizadas aqui para serem testadas e
 * para a tela não decidir isso em condições espalhadas.
 *
 * Prioridade (da mais alta para a mais baixa):
 *   1. Incapacitação e cura: morto não age; curando não atira, não corre, não pula e não recarrega.
 *   2. Painel da mochila aberto: nenhuma ação de jogo.
 *   3. MIRAR: não corre; anda devagar, só para frente (ver GroundMovement).
 *   4. ATIRAR: não corre (a arma baixa para o tiro); mira e tiro podem ser usados juntos.
 *   5. CORRER: só em pé, parado de mira e de tiro, com movimento real (ver GroundMovement).
 *   6. PULAR: só no chão, em pé e sem cura. Não repete no ar.
 *
 * Mirar e atirar juntos é permitido (tiro com a mira aberta). Correr é a única ação que cede aos outros.
 */
public final class ActionRules {
    private ActionRules() {}

    /** ATIRAR vale: vivo, sem cura e sem painel aberto. A munição e a recarga são validadas pela arma. */
    public static boolean canFire(boolean alive, boolean healing, boolean modal) {
        return alive && !healing && !modal;
    }

    /** CORRER vale: vivo, em pé, não mirando, não atirando, sem cura, sem painel e sem sair de uma ação. */
    public static boolean canRun(boolean alive, boolean standing, boolean aiming, boolean firing, boolean healing,
                                 boolean modal) {
        return alive && standing && !aiming && !firing && !healing && !modal;
    }

    /** PULAR vale: no chão, em pé, sem cura, sem painel e vivo. Não repete no ar. */
    public static boolean canJump(boolean alive, boolean grounded, boolean standing, boolean healing, boolean modal) {
        return alive && grounded && standing && !healing && !modal;
    }

    /** MIRAR vale: vivo, sem painel. Mirar não cancela a cura (é só postura). */
    public static boolean canAim(boolean alive, boolean modal) {
        return alive && !modal;
    }

    /** RECARREGAR vale: vivo, sem painel. A recarga em andamento e a munição são validadas pela arma. */
    public static boolean canReload(boolean alive, boolean modal) {
        return alive && !modal;
    }
}
