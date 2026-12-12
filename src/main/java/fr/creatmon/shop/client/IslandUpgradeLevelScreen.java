package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandUpgradeActionPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket.UpgradeEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

public class IslandUpgradeLevelScreen extends Screen {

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

    // ── Layout fixe ───────────────────────────────────────────────────
    private static final int W          = 460;
    private static final int HEADER_H   = 38;
    private static final int TOP_H      = 88;   // deux cartes info
    private static final int SECT_H     = 22;
    private static final int PAD        = 10;
    private static final int GRID_COLS  = 5;
    private static final int CGAP       = 5;
    private static final int CARD_W     = (W - 2 * PAD - (GRID_COLS - 1) * CGAP) / GRID_COLS; // 82
    private static final int CARD_H     = 64;

    private final UpgradeEntry entry;
    private int currentLevel;
    private int balance;

    // nombre de lignes dans la grille
    private final int gridRows;
    private final int H;

    public IslandUpgradeLevelScreen(UpgradeEntry entry, int currentLevel, int balance) {
        super(Component.literal(entry.name()));
        this.entry        = entry;
        this.currentLevel = currentLevel;
        this.balance      = balance;
        this.gridRows     = (int) Math.ceil((double) entry.maxLevel() / GRID_COLS);
        this.H            = HEADER_H + TOP_H + SECT_H + gridRows * CARD_H + (gridRows - 1) * CGAP + PAD;
    }

    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();

        // ── Fond ─────────────────────────────────────────────────────
        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);
        IslandUpgradeScreen.border(g, x, y, W, H, GOLD);
        IslandUpgradeScreen.corners(g, x, y, W, H);

        // ── Header ───────────────────────────────────────────────────
        g.drawString(font, entry.name().toUpperCase(),
            x + W / 2 - font.width(entry.name().toUpperCase()) / 2,
            y + (HEADER_H - 8) / 2, GOLD, false);

        // Bouton < CATÉGORIES
        int backW = font.width("< CATÉGORIES") + 14;
        int backX = x + PAD, backY = y + (HEADER_H - 16) / 2;
        boolean hBack = IslandUpgradeScreen.inside(mx, my, backX, backY, backW, 16);
        g.fill(backX, backY, backX + backW, backY + 16, hBack ? 0xFF1C3348 : CELL);
        IslandUpgradeScreen.border(g, backX, backY, backW, 16, hBack ? GOLD : GOLD_DIM);
        g.drawString(font, "< CATÉGORIES", backX + 7, backY + 4, WHITE, false);

        // Bouton X
        int closeX = x + W - PAD - 16, closeY = backY;
        boolean hClose = IslandUpgradeScreen.inside(mx, my, closeX, closeY, 16, 16);
        g.fill(closeX, closeY, closeX + 16, closeY + 16, hClose ? 0xFF3A1515 : CELL);
        IslandUpgradeScreen.border(g, closeX, closeY, 16, 16, hClose ? RED_DIM : GOLD_DIM);
        g.drawString(font, "✕", closeX + 4, closeY + 4, hClose ? RED_DIM : GRAY, false);

        // ── Carte NIVEAU ACTUEL (gauche) ──────────────────────────────
        int topY   = y + HEADER_H + 8;
        int leftW  = W / 2 - PAD - 4;
        int rightW = W - leftW - 2 * PAD - 4;

        boolean maxed = currentLevel >= entry.maxLevel();

        // fond carte gauche — vert si maxé, gold border sinon
        g.fill(x + PAD, topY, x + PAD + leftW, topY + TOP_H - 16, maxed ? GREEN_BG : DARK);
        IslandUpgradeScreen.border(g, x + PAD, topY, leftW, TOP_H - 16, maxed ? GREEN_BOR : GOLD);

        g.drawString(font, "NIVEAU ACTUEL", x + PAD + 8, topY + 6, GRAY, false);
        String curRoman = toRoman(currentLevel);
        g.pose().pushPose();
        g.pose().translate(x + PAD + 8, topY + 20, 0);
        g.pose().scale(2f, 2f, 1f);
        g.drawString(font, curRoman, 0, 0, maxed ? GREEN : GOLD, false);
        g.pose().popPose();
        String curSize = sizeLabel(currentLevel);
        if (!curSize.isEmpty())
            g.drawString(font, curSize, x + PAD + 8, topY + 42, maxed ? GREEN : GRAY, false);
        String curSub = "Solde : " + formatCost(balance);
        g.drawString(font, curSub, x + PAD + 8, topY + TOP_H - 16 - 14, WHITE, false);

        // ── Carte PROCHAIN NIVEAU (droite) ───────────────────────────
        int rightX = x + PAD + leftW + 4;
        g.fill(rightX, topY, rightX + rightW, topY + TOP_H - 16, DARK);
        IslandUpgradeScreen.border(g, rightX, topY, rightW, TOP_H - 16, GOLD_DIM);

        if (maxed) {
            String s = "Niveau maximum atteint !";
            g.drawString(font, s, rightX + rightW / 2 - font.width(s) / 2,
                topY + (TOP_H - 16) / 2 - 4, GREEN, false);
        } else {
            int nextLevel = currentLevel + 1;
            int nextCost  = (currentLevel - 1) < entry.costs().length ? entry.costs()[currentLevel - 1] : 0;
            boolean canAfford = balance >= nextCost;

            g.drawString(font, "PROCHAIN NIVEAU", rightX + 8, topY + 6, GRAY, false);
            String nextRoman = toRoman(nextLevel);
            g.pose().pushPose();
            g.pose().translate(rightX + 8, topY + 20, 0);
            g.pose().scale(2f, 2f, 1f);
            g.drawString(font, nextRoman, 0, 0, WHITE, false);
            g.pose().popPose();
            String nextSize = sizeLabel(nextLevel);
            if (!nextSize.isEmpty())
                g.drawString(font, nextSize, rightX + 8, topY + 42, GRAY, false);

            String costStr = "Prix : " + formatCost(nextCost);
            g.drawString(font, costStr, rightX + 8, topY + TOP_H - 16 - 14,
                canAfford ? GOLD : RED_DIM, false);

            // Bouton AMÉLIORER
            int btnW = rightW - 16, btnH = 20;
            int btnX = rightX + 8, btnY = topY + TOP_H - 8;
            boolean hBtn = IslandUpgradeScreen.inside(mx, my, btnX, btnY, btnW, btnH);
            int btnBg  = !canAfford ? 0xFF131E2A : (hBtn ? 0xFF22435A : CELL);
            int btnBor = !canAfford ? 0xFF2A3445 : (hBtn ? GOLD : GOLD_DIM);
            g.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
            IslandUpgradeScreen.border(g, btnX, btnY, btnW, btnH, btnBor);
            String btnLabel = canAfford ? "AMÉLIORER" : "FONDS INSUFFISANTS";
            int btnColor = canAfford ? (hBtn ? GREEN : WHITE) : GRAY;
            g.drawString(font, btnLabel,
                btnX + btnW / 2 - font.width(btnLabel) / 2,
                btnY + (btnH - 8) / 2, btnColor, false);
        }

        // ── Section label ─────────────────────────────────────────────
        int sectY = y + HEADER_H + TOP_H + 2;
        g.drawString(font, "↑  TOUS LES NIVEAUX", x + PAD, sectY + 6, GRAY, false);

        // ── Grille des niveaux ────────────────────────────────────────
        int gridY = sectY + SECT_H;
        for (int lvl = 1; lvl <= entry.maxLevel(); lvl++) {
            int col = (lvl - 1) % GRID_COLS;
            int row = (lvl - 1) / GRID_COLS;
            int cx  = x + PAD + col * (CARD_W + CGAP);
            int cy  = gridY + row * (CARD_H + CGAP);
            renderLevelCard(g, mx, my, cx, cy, lvl);
        }
    }

    private void renderLevelCard(GuiGraphics g, int mx, int my, int cx, int cy, int lvl) {
        boolean done    = lvl <= currentLevel;
        boolean current = lvl == currentLevel;
        boolean next    = lvl == currentLevel + 1;
        int cost = (lvl - 1) < entry.costs().length ? entry.costs()[lvl - 1] : 0;
        boolean canAfford = !done && balance >= cost;

        int cardBg, cardBor;
        if (done && !current) {
            cardBg  = GREEN_BG;
            cardBor = GREEN_BOR;
        } else if (current) {
            cardBg  = 0xFF1A2410;
            cardBor = GOLD;
        } else if (next && canAfford) {
            cardBg  = CELL;
            cardBor = GOLD_DIM;
        } else {
            cardBg  = 0xFF0C1420;
            cardBor = 0xFF1A2535;
        }

        g.fill(cx, cy, cx + CARD_W, cy + CARD_H, cardBg);
        IslandUpgradeScreen.border(g, cx, cy, CARD_W, CARD_H, cardBor);

        // Chiffre romain (grand)
        String roman = toRoman(lvl);
        int romanColor = done ? GREEN : (current ? GOLD : (canAfford ? WHITE : GRAY));
        g.pose().pushPose();
        g.pose().translate(cx + 6, cy + 8, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawString(font, roman, 0, 0, romanColor, false);
        g.pose().popPose();

        // Taille de l'île pour ce niveau
        String sizeStr = sizeLabel(lvl);
        if (!sizeStr.isEmpty())
            g.drawString(font, sizeStr, cx + 6, cy + 26, done ? GREEN : (current ? GOLD : GRAY), false);

        // Badge FAIT
        if (done && !current) {
            String badge = "FAIT";
            int bw = font.width(badge) + 6;
            int bx = cx + CARD_W - bw - 3;
            g.fill(bx, cy + 3, bx + bw, cy + 3 + 11, GREEN_BOR);
            g.drawString(font, badge, bx + 3, cy + 5, GREEN, false);
        }

        // Coût (ou "Actuel")
        String sub;
        int subColor;
        if (current) {
            sub = "Actuel";
            subColor = GOLD;
        } else if (done) {
            sub = lvl == 1 && cost == 0 ? "Offert" : formatCost(cost);
            subColor = GREEN;
        } else {
            sub = formatCost(cost);
            subColor = canAfford ? WHITE : GRAY;
        }
        g.drawString(font, sub, cx + 6, cy + CARD_H - 14, subColor, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();

        // < CATÉGORIES
        int backW = font.width("< CATÉGORIES") + 14;
        if (IslandUpgradeScreen.inside(mx, my, x + PAD, y + (HEADER_H - 16) / 2, backW, 16)) {
            click(); minecraft.setScreen(new IslandScreen()); return true;
        }

        // X
        if (IslandUpgradeScreen.inside(mx, my, x + W - PAD - 16, y + (HEADER_H - 16) / 2, 16, 16)) {
            click(); onClose(); return true;
        }

        // Bouton AMÉLIORER
        if (currentLevel < entry.maxLevel()) {
            int nextCost  = (currentLevel - 1) < entry.costs().length ? entry.costs()[currentLevel - 1] : 0;
            if (balance >= nextCost) {
                int topY   = y + HEADER_H + 8;
                int leftW  = W / 2 - PAD - 4;
                int rightX = x + PAD + leftW + 4;
                int rightW = W - leftW - 2 * PAD - 4;
                int btnW   = rightW - 16, btnH = 20;
                int btnX   = rightX + 8, btnY = topY + TOP_H - 8;
                if (IslandUpgradeScreen.inside(mx, my, btnX, btnY, btnW, btnH)) {
                    click();
                    balance      -= nextCost;
                    currentLevel += 1;
                    PacketDistributor.sendToServer(new IslandUpgradeActionPacket(entry.id()));
                    return true;
                }
            }
        }

        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) { minecraft.setScreen(new IslandScreen()); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0x80000000);
    }

    @Override public boolean isPauseScreen() { return false; }

    // ── Helpers ──────────────────────────────────────────────────────

    private static final String[] ROMANS = {
        "", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X",
        "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX"
    };

    private static String toRoman(int n) {
        return (n >= 0 && n < ROMANS.length) ? ROMANS[n] : String.valueOf(n);
    }

    private String sizeLabel(int level) {
        int[] sizes = entry.sizes();
        int idx = level - 1;
        if (sizes == null || idx < 0 || idx >= sizes.length || sizes[idx] == 0) return "";
        return sizes[idx] + "x" + sizes[idx];
    }

    private static String formatCost(int cost) {
        if (cost >= 1_000_000) return (cost / 1_000_000) + " " + String.format("%03d", (cost % 1_000_000) / 1000) + " €";
        if (cost >= 1_000)     return (cost / 1_000) + " " + String.format("%03d", cost % 1_000) + " €";
        return cost + " €";
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }
}
