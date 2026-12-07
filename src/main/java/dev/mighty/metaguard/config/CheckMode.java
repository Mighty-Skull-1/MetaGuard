package dev.mighty.metaguard.config;

/** When item caps are enforced. */
public enum CheckMode {
    /** Checked on pickup, inventory click/drag, crafting, hand swap and every few seconds. */
    STRICT,
    /** Only checked when the player is hit by another player (extra items drop then). */
    ON_HIT;

    public CheckMode next() {
        return this == STRICT ? ON_HIT : STRICT;
    }

    public static CheckMode parse(String raw) {
        if (raw != null) {
            for (CheckMode mode : values()) {
                if (mode.name().equalsIgnoreCase(raw.trim().replace('-', '_'))) {
                    return mode;
                }
            }
        }
        return STRICT;
    }
}
