package fr.creatmon.shop.island;

public enum IslandRole {
    VISITEUR(0, "Visiteur"),
    MEMBRE(1, "Membre"),
    CONTRIBUTEUR(2, "Contributeur"),
    CO_FONDATEUR(3, "Co-fondateur"),
    FONDATEUR(4, "Fondateur");

    public final int level;
    public final String displayName;

    IslandRole(int level, String displayName) {
        this.level = level;
        this.displayName = displayName;
    }

    public static IslandRole fromLevel(int lvl) {
        for (IslandRole r : values()) if (r.level == lvl) return r;
        return VISITEUR;
    }

    public IslandRole next() { return fromLevel(Math.min(level + 1, FONDATEUR.level)); }
    public IslandRole prev() { return fromLevel(Math.max(level - 1, VISITEUR.level)); }
}
