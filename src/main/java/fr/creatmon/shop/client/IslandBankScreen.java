package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandBankActionPacket;
import fr.creatmon.shop.network.IslandBankDataPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

public class IslandBankScreen extends Screen {

    // ── Palette ───────────────────────────────────────────────────────────
    private static final int BG       = 0xFF0E1626;
    private static final int DARK     = 0xFF0A1520;
    private static final int CELL     = 0xFF152235;
    private static final int CELL_HOV = 0xFF1E3450;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;
    private static final int GRAY     = 0xFF8899AA;
    private static final int GREEN    = 0xFF44BB44;
    private static final int RED_DIM  = 0xFF663333;

    // ── Layout ────────────────────────────────────────────────────────────
    private static final int W = 380;
    private static final int H = 190;
    private static final int HEADER_H = 42;

    // ── State ─────────────────────────────────────────────────────────────
    private int personalBalance;
    private int bankBalance;
    private final boolean isOwner;
    private int mode = 0;           // 0 = déposer, 1 = retirer
    private int selectedAmount = 100;

    private static final int[] PRESETS = {100, 1000, 10000, 100000};

    public IslandBankScreen(IslandBankDataPacket pkt) {
        super(Component.literal("Banque de l'île"));
        this.personalBalance = pkt.personalBalance();
        this.bankBalance     = pkt.bankBalance();
        this.isOwner         = pkt.isOwner();
    }

    public void onSync(IslandBankDataPacket pkt) {
        this.personalBalance = pkt.personalBalance();
        this.bankBalance     = pkt.bankBalance();
    }

    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();

        // Background
        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);
        border(g, x, y, W, H, GOLD);
        corners(g, x, y, W, H);

        // Title
        g.drawString(font, Component.literal("BANQUE DE L'ÎLE").withStyle(s -> s.withBold(true)),
            x + 10, y + 8, GOLD, false);

        // Balances
        String persoStr = "Votre solde : " + formatAmount(personalBalance) + "€";
        String bankStr  = "Banque : " + formatAmount(bankBalance) + "€";
        g.drawString(font, persoStr, x + 10, y + 24, WHITE, false);
        g.drawString(font, bankStr,  x + W - font.width(bankStr) - 10, y + 24, GOLD, false);

        int bodyY = y + HEADER_H + 10;

        // Mode buttons: [DÉPOSER] [RETIRER]
        int modeW = 110, modeH = 18;
        int modeX0 = x + W/2 - modeW - 4;
        int modeX1 = x + W/2 + 4;

        renderModeBtn(g, mx, my, modeX0, bodyY, modeW, modeH, "DÉPOSER", 0);
        renderModeBtn(g, mx, my, modeX1, bodyY, modeW, modeH, "RETIRER", 1);

        // Amount buttons row
        int amtY   = bodyY + modeH + 12;
        int amtBtnW = 60;
        int totalAmtW = PRESETS.length * amtBtnW + 50 + (PRESETS.length) * 4; // presets + "Tout" + gaps
        int amtX   = x + (W - totalAmtW) / 2;
        int bx     = amtX;
        for (int preset : PRESETS) {
            renderAmtBtn(g, mx, my, bx, amtY, amtBtnW, 16, formatAmount(preset), preset);
            bx += amtBtnW + 4;
        }
        renderAmtBtn(g, mx, my, bx, amtY, 50, 16, "Tout", getTout());

        // Confirm button
        int confirmW = 120, confirmH = 20;
        int confirmX = x + (W - confirmW) / 2;
        int confirmY = amtY + 16 + 14;
        boolean canConfirm = effectiveAmount() > 0;
        boolean hovConf = inside(mx, my, confirmX, confirmY, confirmW, confirmH);
        int confirmBg = !canConfirm ? RED_DIM : (hovConf ? CELL_HOV : CELL);
        g.fill(confirmX, confirmY, confirmX + confirmW, confirmY + confirmH, confirmBg);
        border(g, confirmX, confirmY, confirmW, confirmH, canConfirm ? (hovConf ? GOLD : GOLD_DIM) : 0xFF442222);
        String confirmLabel = "Confirmer";
        g.drawString(font, confirmLabel,
            confirmX + (confirmW - font.width(confirmLabel)) / 2,
            confirmY + (confirmH - 8) / 2,
            canConfirm ? (hovConf ? GOLD : WHITE) : GRAY, false);

        // Amount preview below buttons
        String preview = (mode == 0 ? "Déposer " : "Retirer ") + formatAmount(effectiveAmount()) + "€";
        g.drawString(font, preview, x + (W - font.width(preview)) / 2, amtY + 20, GRAY, false);
    }

    private void renderModeBtn(GuiGraphics g, int mx, int my, int bx, int by, int bw, int bh, String label, int m) {
        boolean active = mode == m;
        boolean hov    = inside(mx, my, bx, by, bw, bh);
        g.fill(bx, by, bx + bw, by + bh, active ? 0xFF1A2E48 : (hov ? CELL_HOV : CELL));
        border(g, bx, by, bw, bh, active ? GOLD : (hov ? GOLD_DIM : 0xFF334455));
        g.drawString(font, label, bx + (bw - font.width(label)) / 2, by + (bh - 8) / 2, active ? GOLD : GRAY, false);
    }

    private void renderAmtBtn(GuiGraphics g, int mx, int my, int bx, int by, int bw, int bh, String label, int value) {
        boolean selected = selectedAmount == value || (value == getTout() && selectedAmount == getTout());
        boolean hov      = inside(mx, my, bx, by, bw, bh);
        g.fill(bx, by, bx + bw, by + bh, selected ? 0xFF1A2E18 : (hov ? CELL_HOV : CELL));
        border(g, bx, by, bw, bh, selected ? GREEN : (hov ? GOLD_DIM : 0xFF334455));
        g.drawString(font, label, bx + (bw - font.width(label)) / 2, by + (bh - 8) / 2, selected ? GREEN : WHITE, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();
        int bodyY = y + HEADER_H + 10;
        int modeW = 110, modeH = 18;
        int modeX0 = x + W/2 - modeW - 4;
        int modeX1 = x + W/2 + 4;

        // Mode toggle
        if (inside(mx, my, modeX0, bodyY, modeW, modeH)) { mode = 0; click(); return true; }
        if (inside(mx, my, modeX1, bodyY, modeW, modeH)) { mode = 1; click(); return true; }

        // Amount buttons
        int amtY   = bodyY + modeH + 12;
        int amtBtnW = 60;
        int totalAmtW = PRESETS.length * amtBtnW + 50 + PRESETS.length * 4;
        int bx = x + (W - totalAmtW) / 2;
        for (int preset : PRESETS) {
            if (inside(mx, my, bx, amtY, amtBtnW, 16)) { selectedAmount = preset; click(); return true; }
            bx += amtBtnW + 4;
        }
        if (inside(mx, my, bx, amtY, 50, 16)) { selectedAmount = getTout(); click(); return true; }

        // Confirm
        int confirmW = 120, confirmH = 20;
        int confirmX = x + (W - confirmW) / 2;
        int confirmY = amtY + 16 + 14;
        if (inside(mx, my, confirmX, confirmY, confirmW, confirmH) && effectiveAmount() > 0) {
            PacketDistributor.sendToServer(new IslandBankActionPacket(mode == 0, effectiveAmount()));
            click();
            return true;
        }

        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { minecraft.setScreen(new IslandScreen()); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private int getTout() {
        return mode == 0 ? personalBalance : bankBalance;
    }

    private int effectiveAmount() {
        int raw = selectedAmount;
        // If selectedAmount is a "tout" value that matches current context, recalculate
        if (raw == getTout() || (raw != 100 && raw != 1000 && raw != 10000 && raw != 100000)) {
            raw = getTout();
        }
        if (mode == 0) return Math.min(raw, personalBalance);
        else           return Math.min(raw, bankBalance);
    }

    private static String formatAmount(int amount) {
        return String.format("%,d", amount).replace(',', ' ');
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static void corners(GuiGraphics g, int x, int y, int w, int h) {
        int d = 3;
        g.fill(x + 2,         y + 2,         x + 2 + d, y + 2 + d,     0xFFD49E2A);
        g.fill(x + w - 2 - d, y + 2,         x + w - 2, y + 2 + d,     0xFFD49E2A);
        g.fill(x + 2,         y + h - 2 - d, x + 2 + d, y + h - 2,     0xFFD49E2A);
        g.fill(x + w - 2 - d, y + h - 2 - d, x + w - 2, y + h - 2,     0xFFD49E2A);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean isPauseScreen() { return false; }
}
