package dev.mighty.metaguard.config;

/** How the combat timer is shown. */
public enum CombatDisplay {
    ACTIONBAR,
    BOSSBAR,
    NONE;

    public CombatDisplay next() {
        CombatDisplay[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static CombatDisplay parse(String raw) {
        if (raw != null) {
            for (CombatDisplay display : values()) {
                if (display.name().equalsIgnoreCase(raw.trim())) {
                    return display;
                }
            }
        }
        return ACTIONBAR;
    }
}
