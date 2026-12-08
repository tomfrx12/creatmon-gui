package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandUpgradeActionPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket.UpgradeEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class IslandUpgradeScreen extends Screen {

    // ── Palette ───────────────────────────────────────────────────────
    private static final int BG        = 0xFF0E1626;
    private static final int DARK      = 0xFF0A1520;
    private static final int CELL      = 0xFF152235;
    private static final int GOLD      = 0xFFD49E2A;
    private static final int GOLD_DIM  = 0xFF7A5A18;
    private static final int WHITE     = 0xFFFFFFFF;
    private static final int GRAY      = 0xFF8899AA;
    private static final int GREEN     = 0xFF44FF88;
    private static final int GREEN_BG  = 0xFF0D2318;
    private static final int GREEN_BOR = 0xFF2A8A50;
    private static final int RED_DIM   = 0xFFCC4444;

    // ── Layout ────────────────────────────────────────────────────────
    private static final int W          = 420;
    private static final int HEADER_H   = 40;
    private static final int INFO_H     = 52;
    private static final int SECT_H     = 20;
    private static final int COLS       = 3;
    private static final int PAD        = 10;
    private static final int CGAP       = 6;   // gap entre colonnes/lignes
    private static final int CARD_W     = (W - 2 * PAD - (COLS - 1) * CGAP) / COLS; // 128
    private static final int CARD_H     = 90;
    private static final int ROWS       = 2;
    private static final int GRID_H     = ROWS * CARD_H + (ROWS - 1) * CGAP;
    private static final int H          = HEADER_H + INFO_H + SECT_H + GRID_H + PAD;

    // Dans chaque carte
    private static final int C_PAD  = 7;
    private static final int BTN_H  = 18;

    private final List<UpgradeEntry> upgrades;
    private final int[] levels;
    private int balance;

    public IslandUpgradeScreen(IslandUpgradeDataPacket pkt) {
        super(Component.literal("Améliorations"));
        this.upgrades = pkt.upgrades();
        this.balance  = pkt.balance();
        this.levels   = new int[upgrades.size()];
        for (int i = 0; i < upgrades.size(); i++) levels[i] = upgrades.get(i).currentLevel();
    }

    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();

        // ── Fond général ─────────────────────────────────────────────
        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        border(g, x, y, W, H, GOLD);
        corners(g, x, y, W, H);

        // ── Header ───────────────────────────────────────────────────
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);
        String title = "AMÉLIORATIONS";
        g.drawString(font, title, x + W / 2 - font.width(title) / 2, y + (HEADER_H - 8) / 2, GOLD, false);

        // Bouton < MON ÎLE
        int backW = font.width("< MON ÎLE") + 14;
        int backX = x + PAD, backY = y + (HEADER_H - 18) / 2;
        boolean hBack = inside(mx, my, backX, backY, backW, 18);
        g.fill(backX, backY, backX + backW, backY + 18, hBack ? 0xFF1C3348 : CELL);
        border(g, backX, backY, backW, 18, hBack ? GOLD : GOLD_DIM);
        g.drawString(font, "< MON ÎLE", backX + 7, backY + 5, WHITE, false);

        // Bouton X
        int closeX = x + W - PAD - 18, closeY = backY;
        boolean hClose = inside(mx, my, closeX, closeY, 18, 18);
        g.fill(closeX, closeY, closeX + 18, closeY + 18, hClose ? 0xFF3A1515 : CELL);
        border(g, closeX, closeY, 18, 18, hClose ? RED_DIM : GOLD_DIM);
        g.drawString(font, "✕", closeX + 5, closeY + 5, hClose ? RED_DIM : GRAY, false);

        // ── Info band ─────────────────────────────────────────────────
        int iy = y + HEADER_H;
        g.fill(x + 1, iy, x + W - 1, iy + INFO_H, 0xFF0C1824);

        Minecraft mc = Minecraft.getInstance();
        int islandLevel = mc.player != null ? mc.player.getPersistentData().getInt("island_level") : 0;
        int islandSize  = mc.player != null ? mc.player.getPersistentData().getInt("island_size")  : 0;
        String owner    = ClientBalance.islandOwner;

        String lineA = "ÎLE" + (owner.isEmpty() ? "" : " DE " + owner.toUpperCase());
        if (islandLevel > 0) lineA += "  •  NIVEAU " + islandLevel;
        if (islandSize  > 0) lineA += "  •  " + islandSize + "×" + islandSize;
        String lineB = "Solde : " + formatCost(balance);

        g.drawString(font, lineA, x + PAD + 2, iy + 12, GOLD, false);
        g.drawString(font, lineB, x + PAD + 2, iy + 28, WHITE, false);
        g.fill(x + 1, iy + INFO_H - 1, x + W - 1, iy + INFO_H, GOLD_DIM);

        // ── Section label ─────────────────────────────────────────────
        int sy = y + HEADER_H + INFO_H;
        g.drawString(font, "↑  CATÉGORIES", x + PAD + 2, sy + 6, GRAY, false);

        // ── Grille de cartes ─────────────────────────────────────────
        int gridY = sy + SECT_H;
        for (int i = 0; i < upgrades.size(); i++) {
            int col = i % COLS, row = i / COLS;
            int cx = x + PAD + col * (CARD_W + CGAP);
            int cy = gridY + row * (CARD_H + CGAP);
            renderCard(g, mx, my, cx, cy, i);
        }
    }

    private void renderCard(GuiGraphics g, int mx, int my, int cx, int cy, int i) {
        UpgradeEntry e = upgrades.get(i);
        int lvl      = levels[i];
        boolean maxed      = lvl >= e.maxLevel();
        boolean canAfford  = !maxed && balance >= e.cost();
        boolean hov        = inside(mx, my, cx, cy, CARD_W, CARD_H);

        // Fond et bordure selon statut
        int cardBg, cardBor;
        if (maxed) {
            cardBg  = GREEN_BG;
            cardBor = GREEN_BOR;
        } else if (canAfford) {
            cardBg  = hov ? 0xFF1A2E42 : CELL;
            cardBor = hov ? GOLD : GOLD_DIM;
        } else {
            cardBg  = 0xFF0C1420;
            cardBor = 0xFF1A2535;
        }
        g.fill(cx, cy, cx + CARD_W, cy + CARD_H, cardBg);
        border(g, cx, cy, CARD_W, CARD_H, cardBor);

        // ── Icon + nom ────────────────────────────────────────────────
        ResourceLocation rl = ResourceLocation.tryParse(e.iconId());
        if (rl != null) {
            var item = BuiltInRegistries.ITEM.get(rl);
            g.renderFakeItem(new ItemStack(item), cx + C_PAD, cy + C_PAD);
        }
        int nameColor = maxed ? GREEN : (canAfford ? WHITE : GRAY);
        g.drawString(font, e.name(), cx + C_PAD + 18, cy + C_PAD + 4, nameColor, false);

        // ── Badge FAIT ou niveau ──────────────────────────────────────
        if (maxed) {
            String badge = "FAIT";
            int bw = font.width(badge) + 8;
            int bx = cx + CARD_W - C_PAD - bw;
            g.fill(bx, cy + C_PAD, bx + bw, cy + C_PAD + 12, GREEN_BOR);
            g.drawString(font, badge, bx + 4, cy + C_PAD + 2, GREEN, false);
        } else {
            String lvlStr = lvl + " / " + e.maxLevel();
            g.drawString(font, lvlStr, cx + CARD_W - C_PAD - font.width(lvlStr), cy + C_PAD + 4, GRAY, false);
        }

        // ── Barre de progression ──────────────────────────────────────
        int barY = cy + C_PAD + 18;
        int barW = CARD_W - 2 * C_PAD;
        g.fill(cx + C_PAD, barY, cx + C_PAD + barW, barY + 4, 0xFF0A1520);
        int filled = e.maxLevel() == 0 ? barW : (int) ((float) lvl / e.maxLevel() * barW);
        if (filled > 0) g.fill(cx + C_PAD, barY, cx + C_PAD + filled, barY + 4, maxed ? GREEN_BOR : GOLD_DIM);

        // ── Séparateur ────────────────────────────────────────────────
        int sepY = cy + CARD_H - BTN_H - C_PAD - 5;
        g.fill(cx + C_PAD, sepY, cx + CARD_W - C_PAD, sepY + 1, 0xFF131F2F);

        // ── Coût + bouton ─────────────────────────────────────────────
        int btnY = cy + CARD_H - BTN_H - C_PAD + 2;
        if (maxed) {
            String s = "Niveau max";
            g.drawString(font, s, cx + CARD_W / 2 - font.width(s) / 2, btnY + (BTN_H - 8) / 2, GREEN, false);
        } else {
            // Coût à gauche
            int costColor = canAfford ? GOLD : RED_DIM;
            g.drawString(font, formatCost(e.cost()), cx + C_PAD, btnY + (BTN_H - 8) / 2, costColor, false);

            // Bouton [+] à droite
            int bw = 28;
            int bx = cx + CARD_W - C_PAD - bw;
            boolean hBtn = inside(mx, my, bx, btnY, bw, BTN_H);
            g.fill(bx, btnY, bx + bw, btnY + BTN_H, canAfford ? (hBtn ? 0xFF22435A : 0xFF1A3045) : 0xFF131E2A);
            border(g, bx, btnY, bw, BTN_H, canAfford ? (hBtn ? GOLD : GOLD_DIM) : 0xFF2A3445);
            String plus = canAfford ? "+" : "—";
            int plusColor = canAfford ? (hBtn ? GREEN : WHITE) : GRAY;
            g.drawString(font, plus, bx + bw / 2 - font.width(plus) / 2, btnY + (BTN_H - 8) / 2, plusColor, false);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();

        // Bouton < MON ÎLE
        int backW = font.width("< MON ÎLE") + 14;
        int backX = x + PAD, backY = y + (HEADER_H - 18) / 2;
        if (inside(mx, my, backX, backY, backW, 18)) {
            click(); minecraft.setScreen(new IslandScreen()); return true;
        }

        // Bouton X
        int closeX = x + W - PAD - 18, closeY = backY;
        if (inside(mx, my, closeX, closeY, 18, 18)) {
            click(); onClose(); return true;
        }

        // Boutons [+] dans les cartes
        int gridY = y + HEADER_H + INFO_H + SECT_H;
        for (int i = 0; i < upgrades.size(); i++) {
            int lvl = levels[i];
            UpgradeEntry e = upgrades.get(i);
            if (lvl >= e.maxLevel() || balance < e.cost()) continue;

            int col = i % COLS, row = i / COLS;
            int cx = x + PAD + col * (CARD_W + CGAP);
            int cy = gridY + row * (CARD_H + CGAP);

            int bw  = 28;
            int bx  = cx + CARD_W - C_PAD - bw;
            int btnY = cy + CARD_H - BTN_H - C_PAD + 2;
            if (!inside(mx, my, bx, btnY, bw, BTN_H)) continue;

            click();
            levels[i]++;
            balance -= e.cost();
            PacketDistributor.sendToServer(new IslandUpgradeActionPacket(e.id()));
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) { minecraft.setScreen(new IslandScreen()); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0x80000000);
    }
    @Override public boolean isPauseScreen() { return false; }

    // ── Helpers ──────────────────────────────────────────────────────

    private static String formatCost(int cost) {
        if (cost >= 1_000_000) return (cost / 1_000_000) + " " + String.format("%03d", (cost % 1_000_000) / 1000) + " €";
        if (cost >= 1_000)     return (cost / 1_000) + " " + String.format("%03d", cost % 1_000) + " €";
        return cost + " €";
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);         g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);         g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static void corners(GuiGraphics g, int x, int y, int w, int h) {
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d, GOLD);
        g.fill(x + w - 2 - d, y + 2,         x + w - 2, y + 2 + d, GOLD);
        g.fill(x + 2,         y + h - 2 - d, x + 2 + d, y + h - 2, GOLD);
        g.fill(x + w - 2 - d, y + h - 2 - d, x + w - 2, y + h - 2, GOLD);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
