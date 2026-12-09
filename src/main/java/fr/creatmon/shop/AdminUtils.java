package fr.creatmon.shop;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

public final class AdminUtils {

    private AdminUtils() {}

    /**
     * Retourne true si la source est OP2+ ou membre de l'équipe scoreboard "cg_admin".
     * Utilisé à la place de src.hasPermission(2) pour éviter d'obliger les admins à être /op.
     */
    public static boolean isAdmin(CommandSourceStack src) {
        if (src.hasPermission(2)) return true;
        if (src.getEntity() instanceof ServerPlayer player) {
            var team = player.getServer().getScoreboard()
                .getPlayersTeam(player.getName().getString());
            return team != null && "cg_admin".equals(team.getName());
        }
        return false;
    }
}
