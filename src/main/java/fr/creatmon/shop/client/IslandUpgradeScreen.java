package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandUpgradeDataPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket.UpgradeEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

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
    private static final int COLS     = 2;
    private static final int CARD_W   = 160;
    private static final int CARD_H   = 56;
    private static final int CGAP     = 8;
    private static final int PAD      = 12;
    private static final int HEADER_H = 38;
    private static final int W        = COLS * CARD_W + (COLS - 1) * CGAP + 2 * PAD; // 352

    private final List<UpgradeEntry> upgrades;
    private final int[] levels;
    private final int balance;
    private final int rows;
    private final int H;

    public IslandUpgradeScreen(IslandUpgradeDataPacket pkt) {
        super(Component.literal("Améliorations"));
        this.upgrades = pkt.upgrades();
        this.balance  = pkt.balance();
        this.levels   = new int[upgrades.size()];
        for (int i = 0; i < upgrades.size(); i++) levels[i] = upgrades.get(i).currentLevel();
        this.rows = (int) Math.ceil(upgrades.size() / (double) COLS);
        this.H    = HEADER_H + PAD + rows * CARD_H + (rows - 1) * CGAP + PAD;
    }

    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();

        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);
        border(g, x, y, W, H, GOLD);
        corners(g, x, y, W, H);

        // Titre
        String title = "AMÉLIORATIONS";
        g.drawString(font, title, x + W / 2 - font.width(title) / 2, y + (HEADER_H - 8) / 2, GOLD, false);

        // Bouton X
        int cx = x + W - PAD - 16, cy = y + (HEADER_H - 16) / 2;
        boolean hClose = inside(mx, my, cx, cy, 16, 16);
        g.fill(cx, cy, cx + 16, cy + 16, hClose ? 0xFF3A1515 : CELL);
        border(g, cx, cy, 16, 16, hClose ? RED_DIM : GOLD_DIM);
        g.drawString(font, "✕", cx + 4, cy + 4, hClose ? RED_DIM : GRAY, false);

        // Cartes catégories
        int startY = y + HEADER_H + PAD;
        for (int i = 0; i < upgrades.size(); i++) {
            int col = i % COLS, row = i / COLS;
            int cardX = x + PAD + col * (CARD_W + CGAP);
            int cardY = startY + row * (CARD_H + CGAP);
            renderCard(g, mx, my, cardX, cardY, i);
        }
    }

    private void renderCard(GuiGraphics g, int mx, int my, int cx, int cy, int i) {
        UpgradeEntry e  = upgrades.get(i);
        int lvl         = levels[i];
        boolean maxed   = lvl >= e.maxLevel();
        boolean hov     = inside(mx, my, cx, cy, CARD_W, CARD_H);

        int bg  = maxed ? GREEN_BG  : (hov ? 0xFF1A2E42 : CELL);
        int bor = maxed ? GREEN_BOR : (hov ? GOLD : GOLD_DIM);
        g.fill(cx, cy, cx + CARD_W, cy + CARD_H, bg);
        border(g, cx, cy, CARD_W, CARD_H, bor);

        // Icône
        ResourceLocation rl = ResourceLocation.tryParse(e.iconId());
        if (rl != null) g.renderFakeItem(new ItemStack(BuiltInRegistries.ITEM.get(rl)), cx + 8, cy + (CARD_H - 16) / 2);

        // Nom
        int nameColor = maxed ? GREEN : WHITE;
        g.drawString(font, e.name(), cx + 28, cy + 10, nameColor, false);

        // Niveau
        String lvlStr = maxed ? "MAX" : "Nv." + lvl + " / " + e.maxLevel();
        g.drawString(font, lvlStr, cx + 28, cy + 24, maxed ? GREEN : GRAY, false);

        // Barre de progression
        int barX = cx + 28, barY = cy + CARD_H - 10;
        int barW = CARD_W - 36;
        g.fill(barX, barY, barX + barW, barY + 4, 0xFF0A1520);
        int filled = e.maxLevel() == 0 ? barW : (int) ((float) lvl / e.maxLevel() * barW);
        if (filled > 0) g.fill(barX, barY, barX + filled, barY + 4, maxed ? GREEN_BOR : GOLD_DIM);

        // Flèche →
        if (!maxed) g.drawString(font, "→", cx + CARD_W - 14, cy + (CARD_H - 8) / 2, hov ? GOLD : GRAY, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();

        // Bouton X
        int cx = x + W - PAD - 16, cy = y + (HEADER_H - 16) / 2;
        if (inside(mx, my, cx, cy, 16, 16)) { click(); onClose(); return true; }

        // Clic sur une carte
        int startY = y + HEADER_H + PAD;
        for (int i = 0; i < upgrades.size(); i++) {
            int col = i % COLS, row = i / COLS;
            int cardX = x + PAD + col * (CARD_W + CGAP);
            int cardY = startY + row * (CARD_H + CGAP);
            if (inside(mx, my, cardX, cardY, CARD_W, CARD_H)) {
                click();
                minecraft.setScreen(new IslandUpgradeLevelScreen(upgrades.get(i), levels[i], balance));
                return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0x80000000);
    }

    @Override public boolean isPauseScreen() { return false; }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);         g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);         g.fill(x + w - 1, y, x + w, y + h, c);
    }

    static void corners(GuiGraphics g, int x, int y, int w, int h) {
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d, 0xFFD49E2A);
        g.fill(x + w - 2 - d, y + 2,         x + w - 2, y + 2 + d, 0xFFD49E2A);
        g.fill(x + 2,         y + h - 2 - d, x + 2 + d, y + h - 2, 0xFFD49E2A);
        g.fill(x + w - 2 - d, y + h - 2 - d, x + w - 2, y + h - 2, 0xFFD49E2A);
    }

    static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
