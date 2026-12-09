package fr.creatmon.shop.island;

public enum IslandPerm {
    COFFRES          ("coffres",           "Accès aux coffres",        IslandRole.MEMBRE),
    BANNIR_MEMBRES   ("bannir_membres",    "Bannir des membres",       IslandRole.CO_FONDATEUR),
    BANNIR_VISITEURS ("bannir_visiteurs",  "Bannir des visiteurs",     IslandRole.CONTRIBUTEUR),
    EXCLURE_VISITEURS("exclure_visiteurs", "Exclure des visiteurs",    IslandRole.MEMBRE),
    CASSER           ("casser",            "Casser blocs/entités",     IslandRole.MEMBRE),
    CONSTRUIRE       ("construire",        "Construire",               IslandRole.MEMBRE),
    WARP             ("warp",              "Warps de l'île",           IslandRole.CO_FONDATEUR),
    DOMMAGES_CREATURES("dommages_creatures","Dommages créatures",      IslandRole.VISITEUR),
    GESTION_PERMS    ("gestion_perms",     "Gestion des permissions",  IslandRole.CO_FONDATEUR),
    GESTION_ROLES    ("gestion_roles",     "Gestion des rôles",        IslandRole.CO_FONDATEUR),
    INVITER          ("inviter",           "Inviter des membres",      IslandRole.CONTRIBUTEUR),
    JETER            ("jeter",             "Jeter des objets",         IslandRole.VISITEUR),
    NOM_ILE          ("nom_ile",           "Nom de l'île",             IslandRole.FONDATEUR),
    PARAMETRES       ("parametres",        "Paramètres d'île",         IslandRole.CO_FONDATEUR),
    SPAWN_ILE        ("spawn_ile",         "Point d'apparition",       IslandRole.CO_FONDATEUR),
    RAMASSER         ("ramasser",          "Ramasser des objets",      IslandRole.VISITEUR),
    UTILISATION      ("utilisation",       "Utilisation d'items",      IslandRole.VISITEUR);

    public final String id;
    public final String displayName;
    public final IslandRole defaultMinRole;

    IslandPerm(String id, String displayName, IslandRole defaultMinRole) {
        this.id = id;
        this.displayName = displayName;
        this.defaultMinRole = defaultMinRole;
    }

    public static IslandPerm fromId(String id) {
        for (IslandPerm p : values()) if (p.id.equals(id)) return p;
        return null;
    }
}
