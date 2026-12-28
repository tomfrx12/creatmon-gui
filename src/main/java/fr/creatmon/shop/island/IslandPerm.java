package fr.creatmon.shop.island;

public enum IslandPerm {
    COFFRES          ("coffres",           "Accès aux coffres",        "Ouvrir et utiliser les coffres, tonneaux et inventaires.",         IslandRole.MEMBRE),
    BANNIR_MEMBRES   ("bannir_membres",    "Bannir des membres",       "Expulser définitivement un membre de l'île.",                      IslandRole.CO_FONDATEUR),
    BANNIR_VISITEURS ("bannir_visiteurs",  "Bannir des visiteurs",     "Expulser un visiteur de la zone d'île.",                           IslandRole.CONTRIBUTEUR),
    EXCLURE_VISITEURS("exclure_visiteurs", "Exclure des visiteurs",    "Empêcher un visiteur de revenir temporairement.",                  IslandRole.MEMBRE),
    CASSER           ("casser",            "Casser blocs/entités",     "Détruire des blocs et attaquer les créatures.",                    IslandRole.MEMBRE),
    CONSTRUIRE       ("construire",        "Construire",               "Poser des blocs sur l'île.",                                       IslandRole.MEMBRE),
    WARP             ("warp",              "Warps de l'île",           "Créer et supprimer des warps sur l'île.",                          IslandRole.CO_FONDATEUR),
    DOMMAGES_CREATURES("dommages_creatures","Dommages créatures",      "Infliger des dégâts aux créatures (animaux, monstres).",           IslandRole.VISITEUR),
    GESTION_PERMS    ("gestion_perms",     "Gestion des permissions",  "Modifier les permissions de rôle de l'île.",                       IslandRole.CO_FONDATEUR),
    GESTION_ROLES    ("gestion_roles",     "Gestion des rôles",        "Changer le rôle des membres de l'île.",                            IslandRole.CO_FONDATEUR),
    INVITER          ("inviter",           "Inviter des membres",      "Envoyer des invitations à rejoindre l'île.",                       IslandRole.CONTRIBUTEUR),
    JETER            ("jeter",             "Jeter des objets",         "Lâcher des items au sol sur l'île.",                               IslandRole.VISITEUR),
    NOM_ILE          ("nom_ile",           "Nom de l'île",             "Renommer l'île.",                                                  IslandRole.FONDATEUR),
    PARAMETRES       ("parametres",        "Paramètres d'île",         "Accéder aux paramètres avancés de l'île.",                         IslandRole.CO_FONDATEUR),
    SPAWN_ILE        ("spawn_ile",         "Point d'apparition",       "Définir le point d'apparition de l'île.",                          IslandRole.CO_FONDATEUR),
    RAMASSER         ("ramasser",          "Ramasser des objets",      "Ramasser les items au sol sur l'île.",                             IslandRole.VISITEUR),
    UTILISATION      ("utilisation",       "Utilisation d'items",      "Utiliser des outils, blocs interactifs et items.",                 IslandRole.MEMBRE);

    public final String id;
    public final String displayName;
    public final String description;
    public final IslandRole defaultMinRole;

    IslandPerm(String id, String displayName, String description, IslandRole defaultMinRole) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.defaultMinRole = defaultMinRole;
    }

    public static IslandPerm fromId(String id) {
        for (IslandPerm p : values()) if (p.id.equals(id)) return p;
        return null;
    }
}
