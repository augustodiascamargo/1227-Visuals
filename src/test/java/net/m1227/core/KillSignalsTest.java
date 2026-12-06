package net.m1227.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Kill messages from servers that never let players die the vanilla way (1.28.3). */
public class KillSignalsTest {
    @Test
    public void messageNamingBothPlayersIsAKill() {
        assertTrue(KillSignals.chatMeansKill("§cBobPvP §7foi morto por §aAlice", "BobPvP", "Alice", false));
        assertTrue(KillSignals.chatMeansKill("BobPvP was knocked into the void by Alice.", "BobPvP", "Alice", false));
        assertTrue(KillSignals.chatMeansKill("[SkyWars] Alice matou BobPvP!", "BobPvP", "Alice", true));
    }

    @Test
    public void deathWordRightAfterYourHit() {
        assertTrue(KillSignals.chatMeansKill("BobPvP morreu.", "BobPvP", "Alice", true));
        assertTrue(KillSignals.chatMeansKill("BobPvP caiu no void", "BobPvP", "Alice", true));
        // long after the hit, only a message that also names you counts
        assertFalse(KillSignals.chatMeansKill("BobPvP morreu.", "BobPvP", "Alice", false));
    }

    @Test
    public void unrelatedOrPartialNamesAreNot() {
        assertFalse(KillSignals.chatMeansKill("BobPvP: gg", "BobPvP", "Alice", false));
        assertFalse(KillSignals.chatMeansKill("Bob entrou no jogo", "BobPvP", "Alice", true));
        assertFalse(KillSignals.chatMeansKill("BobPvP2 foi morto por Alice", "BobPvP", "Alice", true));
        assertFalse(KillSignals.chatMeansKill("Alice morreu", "BobPvP", "Alice", true));
        assertFalse(KillSignals.chatMeansKill(null, "BobPvP", "Alice", true));
    }

    @Test
    public void stripRemovesColourCodes() {
        assertTrue(KillSignals.strip("§a§lAlice§r!").equals("Alice!"));
    }
}
