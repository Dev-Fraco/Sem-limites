package com.semlimites.training;

import com.semlimites.combat.BodyRegion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingBotTest {
    @Test
    void danoPelaRegiaoAtingida() {
        TrainingBot bot = new TrainingBot();
        assertEquals(50f, bot.hit(25f, BodyRegion.HEAD), 1e-4f);
        assertEquals(25f, bot.hit(25f, BodyRegion.TORSO), 1e-4f);
        assertEquals(20f, bot.hit(25f, BodyRegion.ARMS), 1e-4f);
        assertEquals(18.75f, bot.hit(25f, BodyRegion.LEGS), 1e-4f);
        assertEquals(4, bot.hits());
        assertEquals(1, bot.headshots());
        assertEquals(113.75f, bot.totalDamage(), 1e-4f);
        assertEquals(BodyRegion.LEGS, bot.lastRegion());
    }

    @Test
    void botNuncaMorreNemPerdeVida() {
        TrainingBot bot = new TrainingBot();
        for (int i = 0; i < 1000; i++) bot.hit(500f, BodyRegion.HEAD);
        assertTrue(bot.isAlive());
        assertEquals(1f, bot.healthFraction(), 0f);
        assertEquals(1000, bot.hits());
    }

    @Test
    void resetZeraContadoresSemAfetarAVida() {
        TrainingBot bot = new TrainingBot();
        bot.hit(25f, BodyRegion.TORSO);
        bot.resetCounters();
        assertEquals(0, bot.hits());
        assertEquals(0f, bot.totalDamage(), 0f);
        assertTrue(bot.isAlive());
    }
}
