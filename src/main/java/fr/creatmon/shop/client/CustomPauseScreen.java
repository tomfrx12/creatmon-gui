package fr.creatmon.shop.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.net.URI;

public class CustomPauseScreen extends Screen {

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("CustomPauseScreen");

    private static final String URL_SITE    = "https://createxcobblemon-launcher.tom-fourneaux.fr/";
    private static final String URL_WIKI    = "https://wiki.creatmon.fr";
    private static final String URL_DISCORD = "https://discord.gg/24Tw9uBNaZ";

    // Palette commune (même que MenuScreen)
    private static final int BG       = 0xFF0E1626;
    private static final int CELL     = 0xFF152235;
    private static final int GOLD     = 0xFFD49E2A;
    private static final int GOLD_DIM = 0xFF7A5A18;
    private static final int WHITE    = 0xFFFFFFFF;

    // Panel
    private static final int PW = 220, PH = 148;
    private static final int BTN_W = 196, BTN_H = 22, BTN_GAP = 5;
    private static final int SMALL_W = (BTN_W - 2 * BTN_GAP) / 3;

    private static final String[] LINK_LABELS = {"SITE", "WIKI", "DISCORD"};
    private static final String[] LINK_URLS   = {URL_SITE, URL_WIKI, URL_DISCORD};

    public CustomPauseScreen() {
        super(Component.literal("Pause"));
        LOGGER.info(">>> CustomPauseScreen instantiated (new version) <<<");
    }

    private int px() { return (width  - PW) / 2; }
    private int py() { return (height - PH) / 2; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // Overlay sombre sans flou — on ne rappelle pas super pour éviter le shader de flou 1.21
        g.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); // renderBackground (le nôtre) + widgets vanilla
        int x = px(), y = py();

        // Fond + bordure dorée
        g.fill(x, y, x + PW, y + PH, BG);
        border(g, x, y, PW, PH, GOLD);
        // Accents de coins
        int d = 3;
        g.fill(x+2,    y+2,    x+2+d,  y+2+d,  GOLD);
        g.fill(x+PW-2-d, y+2,  x+PW-2, y+2+d,  GOLD);
        g.fill(x+2,    y+PH-2-d, x+2+d,  y+PH-2, GOLD);
        g.fill(x+PW-2-d, y+PH-2-d, x+PW-2, y+PH-2, GOLD);

        // Titre
        String title = "CREATMON";
        g.drawString(font, title, x + PW/2 - font.width(title)/2, y + 9, GOLD, false);
        g.fill(x, y + 24, x + PW, y + 25, GOLD_DIM);

        // Boutons
        int bx = x + (PW - BTN_W) / 2;
        int row0 = y + 32;
        int row1 = row0 + BTN_H + BTN_GAP;
        int row2 = row1 + BTN_H + BTN_GAP;
        int row3 = row2 + BTN_H + BTN_GAP;

        btn(g, mx, my, bx, row0, BTN_W, BTN_H, "RETOUR AU JEU");
        for (int i = 0; i < 3; i++)
            btn(g, mx, my, bx + i * (SMALL_W + BTN_GAP), row1, SMALL_W, BTN_H, LINK_LABELS[i]);
        btn(g, mx, my, bx, row2, BTN_W, BTN_H, "OPTIONS");
        btn(g, mx, my, bx, row3, BTN_W, BTN_H, "QUITTER LE JEU");

    }

    private void btn(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label) {
        boolean hov = inside(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, hov ? 0xFF22324A : CELL);
        border(g, x, y, w, h, hov ? GOLD : GOLD_DIM);
        g.drawString(font, label, x + w/2 - font.width(label)/2, y + (h - 8)/2, WHITE, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = px(), y = py();
        int bx = x + (PW - BTN_W) / 2;
        int row0 = y + 32;
        int row1 = row0 + BTN_H + BTN_GAP;
        int row2 = row1 + BTN_H + BTN_GAP;
        int row3 = row2 + BTN_H + BTN_GAP;

        if (inside(mx, my, bx, row0, BTN_W, BTN_H)) { click(); onClose(); return true; }
        for (int i = 0; i < 3; i++) {
            if (inside(mx, my, bx + i*(SMALL_W+BTN_GAP), row1, SMALL_W, BTN_H)) {
                click(); Util.getPlatform().openUri(URI.create(LINK_URLS[i])); return true;
            }
        }
        if (inside(mx, my, bx, row2, BTN_W, BTN_H)) { click(); openOptions(); return true; }
        if (inside(mx, my, bx, row3, BTN_W, BTN_H)) { click(); minecraft.disconnect(); return true; }
        return super.mouseClicked(mx, my, btn);
    }

    private void openOptions() {
        for (String cls : new String[]{
            "net.minecraft.client.gui.screens.OptionsScreen",
            "net.minecraft.client.gui.screens.options.OptionsScreen"
        }) {
            try {
                Screen s = (Screen) Class.forName(cls)
                    .getDeclaredConstructors()[0]
                    .newInstance(this, minecraft.options);
                minecraft.setScreen(s);
                return;
            } catch (Throwable ignored) {}
        }
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x+w, y+1, c);   g.fill(x, y+h-1, x+w, y+h, c);
        g.fill(x, y, x+1, y+h, c);   g.fill(x+w-1, y, x+w, y+h, c);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x+w && my >= y && my < y+h;
    }

    @Override public boolean isPauseScreen()    { return true; }
    @Override public boolean shouldCloseOnEsc() { return true; }
    @Override public void onClose() { minecraft.setScreen(null); }
}
