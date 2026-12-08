package fr.creatmon.shop.client;

import fr.creatmon.shop.CreatmonShop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientHudEvents {

    // ── Palette (même style que les screens île) ──────────────────────
    private static final int BG        = 0xCC0E1626;
    private static final int DARK      = 0xDD0A1520;
    private static final int GOLD      = 0xFFD49E2A;
    private static final int GOLD_DIM  = 0xFF7A5A18;
    private static final int WHITE     = 0xFFFFFFFF;
    private static final int GRAY      = 0xFF8899AA;
    // Chips droite (inchangés)
    private static final int CHIP_BG   = 0xBB0A1120;
    private static final int CHIP_BOR  = 0xFF1A6B8A;

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("ClientHudEvents");

    private static boolean pendingPopup = false;

    // ─────────────────────────────────────────────────────────────────
    // POPUP GUIDE À LA CONNEXION
    // ─────────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onPlayerLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        if (!PopupPrefs.isDismissed()) {
            pendingPopup = true;
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // INTERCEPTION MENU PAUSE
    // ─────────────────────────────────────────────────────────────────

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenOpen(ScreenEvent.Opening event) {
        Screen current = event.getNewScreen() != null ? event.getNewScreen() : event.getScreen();
        if (current instanceof PauseScreen || (current != null && current.getClass().getName().toLowerCase().contains("pause"))) {
            event.setNewScreen(new CustomPauseScreen());
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // HUD EN JEU
    // ─────────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (pendingPopup && mc.screen == null) {
            pendingPopup = false;
            mc.setScreen(new GuidePopupScreen());
            return;
        }

        if (mc.screen != null) return;
        drawHud(event.getGuiGraphics(), mc,
            mc.getWindow().getGuiScaledWidth(),
            mc.getWindow().getGuiScaledHeight());
    }

    private static void drawHud(GuiGraphics g, Minecraft mc, int sw, int sh) {
        Font font = mc.font;
        LocalPlayer p = mc.player;

        // ── Données ──────────────────────────────────────────────────
        String name       = regionLabel(mc);
        int    prestige   = ClientTracks.level("prestige");
        String prestStr   = prestige > 0 ? "✦ Prestige " + prestige : "";

        String cobStr = "★ Dresseur Nv." + ClientTracks.level("cobblemon");
        String creStr = "⚙ Ingénieur Nv." + ClientTracks.level("create");
        String balStr = "● " + (ClientBalance.initialized
            ? formatBalance(ClientBalance.value) + " €" : "--- €");
        String pokStr = "◆ " + ClientBalance.caughtPokemon + " Pokémon";

        // ── Calcul de largeur ─────────────────────────────────────────
        int FACE     = 16;
        int PAD      = 7;
        int COL_GAP  = 12; // espace entre les deux colonnes

        int wLeftJ  = font.width(cobStr);
        int wRightJ = font.width(creStr);
        int wLeftS  = font.width(balStr);
        int wRightS = font.width(pokStr);
        int wLeft   = Math.max(wLeftJ, wLeftS);
        int wRight  = Math.max(wRightJ, wRightS);

        // Header: face + name + (prestige)
        int wHeader = FACE + 5 + font.width(name)
            + (prestStr.isEmpty() ? 0 : COL_GAP + font.width(prestStr));

        int W = PAD + Math.max(wHeader, wLeft + COL_GAP + wRight) + PAD;
        W = Math.max(W, 180);

        // ── Hauteurs de lignes ────────────────────────────────────────
        int HEADER_H = 22; // face 16 + 3 top + 3 bottom
        int ROW_H    = 16;
        int SEP      = 1;
        int panelH   = HEADER_H + SEP + ROW_H + SEP + ROW_H;

        int px = sw - W - 2;
        int py = 2;

        // ── Fond ─────────────────────────────────────────────────────
        g.fill(px, py, px + W, py + panelH, BG);
        g.fill(px, py, px + W, py + HEADER_H, DARK);

        // ── Bordure extérieure ────────────────────────────────────────
        border(g, px, py, W, panelH, GOLD_DIM);

        // ── Séparateurs horizontaux ───────────────────────────────────
        g.fill(px + 1, py + HEADER_H,          px + W - 1, py + HEADER_H + SEP,          GOLD_DIM);
        g.fill(px + 1, py + HEADER_H + SEP + ROW_H, px + W - 1, py + HEADER_H + SEP + ROW_H + SEP, GOLD_DIM);

        // ── Séparateur vertical (milieu des 2 lignes de données) ──────
        int midX = px + PAD + wLeft + COL_GAP / 2;
        g.fill(midX, py + HEADER_H + SEP, midX + SEP, py + panelH, GOLD_DIM);

        // ── HEADER : face + nom + prestige ────────────────────────────
        int faceY = py + (HEADER_H - FACE) / 2;
        renderFace(g, p, px + PAD, faceY);

        int nameX = px + PAD + FACE + 5;
        g.drawString(font, name, nameX, py + (HEADER_H - 8) / 2, WHITE, false);

        if (!prestStr.isEmpty()) {
            int prestX = px + W - PAD - font.width(prestStr);
            g.drawString(font, prestStr, prestX, py + (HEADER_H - 8) / 2, GOLD, false);
        }

        // ── LIGNE 1 : niveaux métier ──────────────────────────────────
        int row1Y = py + HEADER_H + SEP + (ROW_H - 8) / 2;
        g.drawString(font, cobStr, px + PAD, row1Y, 0xFFFFD700, false);
        g.drawString(font, creStr, midX + SEP + COL_GAP / 2, row1Y, 0xFFFF9933, false);

        // ── LIGNE 2 : balance + pokémon ───────────────────────────────
        int row2Y = py + HEADER_H + SEP + ROW_H + SEP + (ROW_H - 8) / 2;
        g.drawString(font, balStr, px + PAD, row2Y, 0xFF44CCBB, false);
        g.drawString(font, pokStr, midX + SEP + COL_GAP / 2, row2Y, 0xFF44FF88, false);

        // ── Dessous du panel : météo + heure ─────────────────────────
        long time    = mc.level.getDayTime() % 24000L;
        int  mins    = (int)((time + 6000L) % 24000L * 1440L / 24000L);
        String timeStr = String.format("%02d:%02d", mins / 60, mins % 60);
        boolean isDay  = time < 12000 || time >= 23000;
        boolean rain   = mc.level.isRaining();
        String weather = rain ? "☁ Pluie" : isDay ? "☀ Clair" : "☽ Nuit";
        int wColor     = rain ? 0xFF8899BB : isDay ? 0xFFFFD700 : 0xFF8899CC;

        int barH     = 16;
        int gap      = 2;
        int chipRowY = py + panelH + 3;
        int wTW      = font.width("○ " + timeStr) + 12;
        int wWW      = font.width(weather) + 12;
        int rx       = sw - 2 - wTW;
        chip(g, font, rx, chipRowY, barH, "○ " + timeStr, 0xFFEEEEEE, CHIP_BG);
        rx -= gap + wWW;
        chip(g, font, rx, chipRowY, barH, weather, wColor, CHIP_BG);
    }

    // ─────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────

    private static String regionLabel(Minecraft mc) {
        if (mc.level == null || mc.player == null) return "?";
        String dim = mc.level.dimension().location().toString();
        return switch (dim) {
            case "kubejs:spawn"       -> "Spawn";
            case "kubejs:islands"     -> {
                String owner = ClientBalance.islandOwner;
                yield owner.isEmpty() ? "Île" : "Île de " + owner;
            }
            case "minecraft:overworld" -> {
                String biome = mc.level.getBiome(mc.player.blockPosition())
                    .unwrapKey()
                    .map(k -> {
                        String p = k.location().getPath();
                        return Character.toUpperCase(p.charAt(0)) + p.substring(1).replace('_', ' ');
                    })
                    .orElse("");
                yield biome.isEmpty() ? "Resource" : "Resource · " + biome;
            }
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end"    -> "End";
            default -> {
                int c = dim.indexOf(':');
                yield c >= 0 ? dim.substring(c + 1).replace('_', ' ') : dim;
            }
        };
    }

    private static void renderFace(GuiGraphics g, LocalPlayer p, int x, int y) {
        ResourceLocation skin = p.getSkin().texture();
        g.blit(skin, x, y, 16, 16, 8.0f, 8.0f, 8, 8, 64, 64);
        g.blit(skin, x - 1, y - 1, 18, 18, 40.0f, 8.0f, 8, 8, 64, 64);
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);         g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);         g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static int chip(GuiGraphics g, Font font, int x, int y, int h,
                            String text, int textColor, int bg) {
        int w = font.width(text) + 12;
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x,         y,         x + w,     y + 1,     CHIP_BOR);
        g.fill(x,         y + h - 1, x + w,     y + h,     CHIP_BOR);
        g.fill(x,         y,         x + 1,     y + h,     CHIP_BOR);
        g.fill(x + w - 1, y,         x + w,     y + h,     CHIP_BOR);
        g.drawString(font, text, x + 6, y + (h - 8) / 2, textColor, false);
        return x + w;
    }

    private static String formatBalance(int n) {
        String s = Integer.toString(n);
        var sb   = new StringBuilder();
        int off  = s.length() % 3;
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (i - off) % 3 == 0) sb.append(' ');
            sb.append(s.charAt(i));
        }
        return sb.toString();
    }
}
