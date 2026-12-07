package dev.mighty.metaguard.config;

/** What happens to items over a cap. */
public enum ExcessAction {
    /** Drop the extra items at the player's feet. */
    DROP,
    /** Remove the extra items completely. */
    DELETE;

    public ExcessAction next() {
        return this == DROP ? DELETE : DROP;
    }

    public static ExcessAction parse(String raw) {
        if (raw != null) {
            for (ExcessAction action : values()) {
                if (action.name().equalsIgnoreCase(raw.trim())) {
                    return action;
                }
            }
        }
        return DROP;
    }
}
