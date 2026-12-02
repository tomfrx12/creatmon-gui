package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandUpgradeActionPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket.UpgradeEntry;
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

    // Layout
    private static final int W = 380, ROW_H = 36, N_ROWS = 6;
    private static final int HEADER_H = 46, ROW_START_PAD = 4, FOOTER_H = 24;
    private static final int H = HEADER_H + ROW_START_PAD + N_ROWS * ROW_H + FOOTER_H;

    // Row x offsets (from panel origin x)
    private static final int ICON_OX  = 12;
    private static final int NAME_OX  = 32;
    private static final int LVL_OX   = 142;   // level text "X/Y" and progress bar
    private static final int BAR_W    = 50;
    private static final int COST_OX  = 198;
    private static final int BTN_OX   = 262;
    private static final int BTN_W    = 106;
    private static final int BTN_H    = 22;

    // Colors
    private static final int BG       = 0xFF0E1626;
    private static final int DARK     = 0xFF0A1520;
    private static final int BTN_BG   = 0xFF152235;
    private static final int BTN_HOV  = 0xFF1C3348;
    private static final int BTN_DIM  = 0xFF131E2A;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFF8899AA;
    private static final int GREEN    = 0xFF44FF88;
    private static final int RED_DIM  = 0xFFCC4444;
    private static final int BAR_FILL = 0xFF44CC77;
    private static final int BAR_EMPTY= 0xFF1A2B3A;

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

        // Panel background
        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);

        // Title
        g.drawString(font, Component.literal("AMÉLIORATIONS").withStyle(s -> s.withBold(true)),
            x + (W - font.width("AMÉLIORATIONS")) / 2, y + 12, GOLD, false);
        String sub = "Améliorez votre île pour débloquer de nouvelles capacités";
        g.drawString(font, sub, x + (W - font.width(sub)) / 2, y + 29, GRAY, false);

        // Balance pill (top-right of header)
        String bal = formatCost(balance);
        int pillW = font.width(bal) + 12;
        int pillX = x + W - 12 - pillW;
        g.fill(pillX, y + 8, pillX + pillW, y + 24, 0xFF1A2B1A);
        border(g, pillX, y + 8, pillW, 16, GOLD_DIM);
        g.drawString(font, bal, pillX + 6, y + 12, GOLD, false);

        // Upgrade rows
        int startY = y + HEADER_H + ROW_START_PAD;
        for (int i = 0; i < upgrades.size(); i++) {
            renderRow(g, mx, my, x, startY + i * ROW_H, i);
        }

        // Panel border + corner dots
        border(g, x, y, W, H, GOLD);
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d,     GOLD);
        g.fill(x + W - 2 - d, y + 2,         x + W - 2, y + 2 + d,     GOLD);
        g.fill(x + 2,         y + H - 2 - d, x + 2 + d, y + H - 2,     GOLD);
        g.fill(x + W - 2 - d, y + H - 2 - d, x + W - 2, y + H - 2,     GOLD);
    }

    private void renderRow(GuiGraphics g, int mx, int my, int x, int by, int i) {
        UpgradeEntry e = upgrades.get(i);
        int lvl = levels[i];
        boolean maxed   = lvl >= e.maxLevel();
        boolean canUpgrade = !maxed && balance >= e.cost();

        // Row separator
        if (i > 0) g.fill(x + 12, by, x + W - 12, by + 1, 0xFF131F2F);

        // Item icon (centered vertically)
        ResourceLocation rl = ResourceLocation.tryParse(e.iconId());
        if (rl != null) {
            var item = BuiltInRegistries.ITEM.get(rl);
            g.renderFakeItem(new ItemStack(item), x + ICON_OX, by + (ROW_H - 16) / 2);
        }

        // Name
        g.drawString(font, e.name(), x + NAME_OX, by + (ROW_H - 8) / 2, WHITE, false);

        // Level text
        String lvlText = maxed ? "MAX" : lvl + "/" + e.maxLevel();
        g.drawString(font, lvlText, x + LVL_OX, by + 10, maxed ? GREEN : GRAY, false);

        // Progress bar (below level text)
        float ratio = e.maxLevel() == 0 ? 1f : (float) lvl / e.maxLevel();
        int filled = (int) (BAR_W * ratio);
        g.fill(x + LVL_OX, by + 24, x + LVL_OX + BAR_W, by + 30, BAR_EMPTY);
        if (filled > 0) g.fill(x + LVL_OX, by + 24, x + LVL_OX + filled, by + 30, BAR_FILL);

        // Cost
        if (!maxed) {
            int costColor = canUpgrade ? GOLD : RED_DIM;
            String costStr = formatCost(e.cost());
            g.drawString(font, costStr, x + COST_OX, by + (ROW_H - 8) / 2, costColor, false);
        }

        // Upgrade button
        int bx = x + BTN_OX, bbY = by + (ROW_H - BTN_H) / 2;
        boolean hov = inside(mx, my, bx, bbY, BTN_W, BTN_H);
        int btnBg = maxed ? BTN_DIM : (canUpgrade && hov ? BTN_HOV : BTN_BG);
        g.fill(bx, bbY, bx + BTN_W, bbY + BTN_H, btnBg);
        int borderCol = maxed ? 0xFF2A3445 : (canUpgrade ? (hov ? GOLD : GOLD_DIM) : 0xFF5A2222);
        border(g, bx, bbY, BTN_W, BTN_H, borderCol);

        String btnLabel;
        int    btnColor;
        if (maxed)        { btnLabel = "NIVEAU MAX";  btnColor = GRAY; }
        else if (canUpgrade) { btnLabel = "AMÉLIORER"; btnColor = hov ? GREEN : WHITE; }
        else              { btnLabel = "FONDS INS."; btnColor = RED_DIM; }
        g.drawString(font, btnLabel, bx + (BTN_W - font.width(btnLabel)) / 2, bbY + (BTN_H - 8) / 2, btnColor, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int startY = oy() + HEADER_H + ROW_START_PAD;
        for (int i = 0; i < upgrades.size(); i++) {
            UpgradeEntry e = upgrades.get(i);
            int lvl = levels[i];
            if (lvl >= e.maxLevel() || balance < e.cost()) continue;
            int bx = ox() + BTN_OX, bbY = startY + i * ROW_H + (ROW_H - BTN_H) / 2;
            if (!inside(mx, my, bx, bbY, BTN_W, BTN_H)) continue;
            click();
            // Optimistic update
            levels[i]++;
            balance -= e.cost();
            PacketDistributor.sendToServer(new IslandUpgradeActionPacket(e.id()));
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { minecraft.setScreen(new IslandScreen()); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    private static String formatCost(int cost) {
        if (cost >= 1000) {
            int thousands = cost / 1000;
            int remainder = cost % 1000;
            return thousands + " " + String.format("%03d", remainder) + " €";
        }
        return cost + " €";
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);         g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);         g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean isPauseScreen() { return false; }
}
