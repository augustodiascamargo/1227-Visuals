package net.m1227.core;

import java.util.Locale;

/**
 * Pure rules used by {@link CombatTracker} to tell that the player you just hit has died, also on
 * minigame servers (Mush, Hypixel-like plugins) that never let players die the vanilla way: they
 * cancel the lethal damage, then respawn the player instantly, hide them as a spectator or move
 * them away, and announce the kill in chat. Read-only: it only looks at what the server already
 * sent (entity state, chat); nothing is sent, delayed or changed.
 */
public final class KillSignals {
    private KillSignals() {}

    /** A kill counts for this long after your last confirmed hit on that player. */
    public static final long KILL_MS = 3000L;
    /** A chat line naming both of you counts for this long (void and fall kills after a knock). */
    public static final long CHAT_KILL_MS = 15000L;

    /** Words that announce a death in kill messages (English and Portuguese servers). */
    private static final String[] DEATH_WORDS = {"killed", "slain", "died", "eliminated", "finished", "void",
            "morreu", "morto", "morta", "matou", "eliminado", "eliminada", "abatido", "abatida", "derrubado",
            "assassinado", "assassinada", "foi de base", "caiu no void", "jogado no void"};

    /**
     * True when a chat line reports the death of victim: it names the victim and either names you
     * (within {@link #CHAT_KILL_MS} of your hit) or, right after your hit (recent), uses a death word.
     */
    public static boolean chatMeansKill(String message, String victim, String me, boolean recent) {
        if (message == null || victim == null || victim.isEmpty()) return false;
        String m = strip(message).toLowerCase(Locale.ROOT);
        if (!hasName(m, victim.toLowerCase(Locale.ROOT))) return false;
        if (me != null && !me.isEmpty() && !me.equalsIgnoreCase(victim) && hasName(m, me.toLowerCase(Locale.ROOT))) return true;
        if (!recent) return false;
        for (String w : DEATH_WORDS) if (m.contains(w)) return true;
        return false;
    }

    /** Removes Minecraft's colour and format codes (section sign + one character). */
    public static String strip(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '§' && i + 1 < s.length()) {
                i++;
                continue;
            }
            b.append(c);
        }
        return b.toString();
    }

    /** The name appears as a whole player name (not inside a longer one: "Bob" is not in "Bobby"). */
    static boolean hasName(String text, String name) {
        int from = 0;
        while (true) {
            int i = text.indexOf(name, from);
            if (i < 0) return false;
            int end = i + name.length();
            boolean startOk = i == 0 || !nameChar(text.charAt(i - 1));
            boolean endOk = end >= text.length() || !nameChar(text.charAt(end));
            if (startOk && endOk) return true;
            from = i + 1;
        }
    }

    private static boolean nameChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
    }
}
