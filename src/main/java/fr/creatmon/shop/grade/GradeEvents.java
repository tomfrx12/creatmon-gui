package fr.creatmon.shop.grade;

import fr.creatmon.shop.CreatmonShop;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.util.Set;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class GradeEvents {

    // Le tab trie par nom d'équipe (ordre alphabétique, sans équipe = tout en haut) :
    // garder l'ordre alphabétique = ordre des grades, et toujours donner une équipe aux joueurs.
    public static final String TEAM_ADMIN  = "cg_admin";
    public static final String TEAM_HELPER = "cg_helper";
    public static final String TEAM_PLAYER = "cg_joueur";

    // Joueurs toujours admin, indépendamment de KubeJS
    private static final Set<String> HARDCODED_ADMINS = Set.of("Nattom_1207");

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        setup(event.getServer().getScoreboard());
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        applyTeam(player);
    }

    public static void setup(Scoreboard sc) {
        PlayerTeam admin = sc.getPlayerTeam(TEAM_ADMIN);
        if (admin == null) admin = sc.addPlayerTeam(TEAM_ADMIN);
        admin.setPlayerPrefix(Component.literal("[Admin] ").withStyle(s -> s.withColor(ChatFormatting.RED)));
        admin.setColor(ChatFormatting.RED);

        PlayerTeam helper = sc.getPlayerTeam(TEAM_HELPER);
        if (helper == null) helper = sc.addPlayerTeam(TEAM_HELPER);
        helper.setPlayerPrefix(Component.literal("[Helper] ").withStyle(s -> s.withColor(ChatFormatting.YELLOW)));
        helper.setColor(ChatFormatting.YELLOW);

        // Joueurs sans grade : aucun préfixe ni couleur, l'équipe ne sert qu'au tri du tab
        PlayerTeam joueur = sc.getPlayerTeam(TEAM_PLAYER);
        if (joueur == null) joueur = sc.addPlayerTeam(TEAM_PLAYER);
        joueur.setSeeFriendlyInvisibles(false); // sinon les joueurs invisibles se verraient entre eux
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String name = player.getName().getString();
        // Même source que le tab (équipe scoreboard) : le tag "role" peut manquer, ex. après une mort
        PlayerTeam team = player.getServer().getScoreboard().getPlayersTeam(player.getScoreboardName());
        String teamName = team == null ? "" : team.getName();
        boolean hardAdmin = HARDCODED_ADMINS.contains(name);
        String msgText = event.getMessage().getString();

        Component senderName;
        if (TEAM_ADMIN.equals(teamName) || hardAdmin) {
            senderName = Component.literal("[Admin] " + name).withStyle(ChatFormatting.RED);
        } else if (TEAM_HELPER.equals(teamName)) {
            senderName = Component.literal("[Helper] " + name).withStyle(ChatFormatting.YELLOW);
        } else {
            senderName = Component.literal(name).withStyle(ChatFormatting.WHITE);
        }

        Component line = Component.empty()
            .append(senderName)
            .append(Component.literal(": "))
            .append(Component.literal(msgText));

        event.setCanceled(true);
        player.getServer().getPlayerList().broadcastSystemMessage(line, false);
    }

    public static void applyTeam(ServerPlayer player) {
        Scoreboard sc = player.getServer().getScoreboard();
        if (sc.getPlayerTeam(TEAM_ADMIN) == null || sc.getPlayerTeam(TEAM_HELPER) == null
            || sc.getPlayerTeam(TEAM_PLAYER) == null) setup(sc);
        sc.removePlayerFromTeam(player.getScoreboardName());
        String role = player.getPersistentData().getString("role");
        boolean hardAdmin = HARDCODED_ADMINS.contains(player.getName().getString());
        if ("admin".equals(role) || hardAdmin) {
            PlayerTeam t = sc.getPlayerTeam(TEAM_ADMIN);
            if (t != null) sc.addPlayerToTeam(player.getScoreboardName(), t);
        } else if ("helper".equals(role)) {
            PlayerTeam t = sc.getPlayerTeam(TEAM_HELPER);
            if (t != null) sc.addPlayerToTeam(player.getScoreboardName(), t);
        } else {
            PlayerTeam t = sc.getPlayerTeam(TEAM_PLAYER);
            if (t != null) sc.addPlayerToTeam(player.getScoreboardName(), t);
        }
    }
}
