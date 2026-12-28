package fr.creatmon.shop.client;

import fr.creatmon.shop.island.IslandPerm;
import fr.creatmon.shop.island.IslandRole;
import fr.creatmon.shop.network.IslandPermsDataPacket;
import fr.creatmon.shop.network.IslandPermsDataPacket.MemberEntry;
import fr.creatmon.shop.network.IslandPermsDataPacket.PermEntry;
import fr.creatmon.shop.network.IslandPermsTogglePacket;
import fr.creatmon.shop.network.IslandPlayerPermsTogglePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class IslandPermsScreen extends Screen {

    // ── Palette ───────────────────────────────────────────────────────────
    private static final int BG        = 0xFF0E1626;
    private static final int DARK      = 0xFF0A1520;
    private static final int CELL      = 0xFF152235;
    private static final int CELL_ALT  = 0xFF111E30;
    private static final int CELL_HOV  = 0xFF1E3450;
    private static final int GOLD      = 0xFFD49E2A;
    private static final int GOLD_DIM  = 0xFF7A5A18;
    private static final int GOLD_PILL = 0xFF1A2E48;
    private static final int WHITE     = 0xFFFFFFFF;
    private static final int GRAY      = 0xFF8899AA;
    private static final int LOCKED    = 0xFF556677;

    // ── Layout ────────────────────────────────────────────────────────────
    private static final int W        = 540;
    private static final int HEADER_H = 50;
    private static final int ROW_H    = 26;
    private static final int MAX_ROWS = 9;    // visible rows
    private static final int COLS     = 2;
    private static final int COL_W    = W / COLS;
    private static final int PILL_W   = 90;
    private static final int ARR_W    = 14;
    private static final int FACE_SZ  = 18;
    private static final int H        = HEADER_H + MAX_ROWS * ROW_H + 10;

    // ── State ─────────────────────────────────────────────────────────────
    static IslandPermsDataPacket lastPacket;

    private final boolean isOwner;
    private final List<PermEntry>   perms;
    private final List<MemberEntry> members;
    boolean tabRole = true; // package-private pour ClientPacketHandlers
    private int scroll = 0;

    // Tooltip au survol d'une permission
    private String  hoveredPermDesc = null;
    private int     tooltipX, tooltipY;

    public IslandPermsScreen(IslandPermsDataPacket pkt) {
        super(Component.literal("Permissions"));
        lastPacket    = pkt;
        this.isOwner  = pkt.isOwner();
        this.perms    = new ArrayList<>(pkt.perms());
        this.members  = new ArrayList<>(pkt.members());
    }

    /** Met à jour les données sans recréer l'écran (préserve l'onglet actif). */
    public void onSync(IslandPermsDataPacket pkt) {
        lastPacket = pkt;
        this.perms.clear();
        this.perms.addAll(pkt.perms());
        this.members.clear();
        this.members.addAll(pkt.members());
        int total = tabRole ? (int) Math.ceil(perms.size() / (double) COLS) : members.size();
        scroll = Math.max(0, Math.min(scroll, total - MAX_ROWS));
    }

    private int ox() { return (width  - W) / 2; }
    private int oy() { return (height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = ox(), y = oy();
        hoveredPermDesc = null;

        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + HEADER_H, DARK);
        g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, GOLD_DIM);
        border(g, x, y, W, H, GOLD);
        corners(g, x, y, W, H);

        if (tabRole) renderTabRole(g, mx, my, x, y);
        else         renderTabJoueur(g, mx, my, x, y);

        if (hoveredPermDesc != null)
            g.renderTooltip(font,
                Component.literal(hoveredPermDesc).withStyle(s -> s.withColor(0xAABBCC)),
                tooltipX, tooltipY);
    }

    // ── TAB PAR RÔLE ─────────────────────────────────────────────────────

    private void renderTabRole(GuiGraphics g, int mx, int my, int x, int y) {
        // Title
        String title = "PERMISSIONS PAR RÔLE";
        g.drawString(font, Component.literal(title).withStyle(s -> s.withBold(true)),
            x + 10, y + 8, GOLD, false);
        String sub = "Visiteur > Membre > Contributeur > Co-fondateur > Fondateur";
        g.drawString(font, sub, x + 10, y + 22, GRAY, false);

        // Tab button "PAR JOUEUR" top right
        int tabX = x + W - 100 - 8, tabY = y + 8;
        boolean hovTab = inside(mx, my, tabX, tabY, 100, 18);
        g.fill(tabX, tabY, tabX + 100, tabY + 18, hovTab ? CELL_HOV : CELL);
        border(g, tabX, tabY, 100, 18, hovTab ? GOLD : GOLD_DIM);
        String tabLabel = "PAR JOUEUR";
        g.drawString(font, tabLabel, tabX + (100 - font.width(tabLabel)) / 2, tabY + 5, hovTab ? GOLD : GRAY, false);

        // ✕ close
        int cx = x + W - 18, cy = y + 8;
        // (tab button already at right, skip extra close — ESC closes)

        // Grid body
        int totalRows = (int) Math.ceil(perms.size() / (double) COLS);
        int visRows   = Math.min(MAX_ROWS, totalRows);
        int bodyY     = y + HEADER_H;

        for (int row = 0; row < visRows; row++) {
            int dataRow = scroll + row;
            int rowY    = bodyY + row * ROW_H;
            int bg      = (row % 2 == 0) ? CELL : CELL_ALT;
            g.fill(x, rowY, x + W, rowY + ROW_H, bg);
            if (row > 0) g.fill(x + 4, rowY, x + W - 4, rowY + 1, 0xFF131F2F);

            for (int col = 0; col < COLS; col++) {
                int idx = dataRow * COLS + col;
                if (idx >= perms.size()) break;
                renderPermCell(g, mx, my, x + col * COL_W, rowY, COL_W, perms.get(idx), col == 0);
            }
        }

        if (perms.isEmpty()) {
            String msg = "Aucune permission configurée.";
            g.drawString(font, msg, x + (W - font.width(msg)) / 2, bodyY + 40, GRAY, false);
        }

        // Scrollbar
        if (totalRows > MAX_ROWS) {
            int barH  = MAX_ROWS * ROW_H;
            int thumbH = Math.max(16, barH * MAX_ROWS / totalRows);
            int thumbY = bodyY + (barH - thumbH) * scroll / (totalRows - MAX_ROWS);
            g.fill(x + W - 3, bodyY, x + W - 2, bodyY + barH, 0xFF1A2B3A);
            g.fill(x + W - 3, thumbY, x + W - 2, thumbY + thumbH, GOLD_DIM);
        }
    }

    private void renderPermCell(GuiGraphics g, int mx, int my, int cx, int cy, int cw, PermEntry e, boolean leftCol) {
        // Vertical separator between columns
        if (!leftCol) g.fill(cx, cy + 3, cx + 1, cy + ROW_H - 3, GOLD_DIM);

        // ← [ROLENAME] → positions (computed first for label clipping)
        IslandRole role = IslandRole.fromLevel(e.minRole());
        int pillRight  = cx + cw - 18;
        int pillLeft   = pillRight - PILL_W;
        int arrLX      = pillLeft - ARR_W - 2;
        int arrRX      = pillRight + 2;

        // Label clipped to available space before the left arrow
        int px       = cx + (leftCol ? 8 : 10);
        int labelMax = arrLX - px - 6;
        String label = e.name();
        if (font.width(label) > labelMax) {
            while (!label.isEmpty() && font.width(label + "…") > labelMax)
                label = label.substring(0, label.length() - 1);
            label += "…";
        }
        boolean hovLabel = inside(mx, my, cx + (leftCol ? 0 : 1), cy, arrLX - cx - (leftCol ? 0 : 1), ROW_H);
        g.drawString(font, label, px, cy + (ROW_H - 8) / 2, hovLabel ? GOLD : WHITE, false);
        if (hovLabel) {
            IslandPerm perm = IslandPerm.fromId(e.id());
            if (perm != null) { hoveredPermDesc = perm.description; tooltipX = mx; tooltipY = my; }
        }
        int pillY      = cy + (ROW_H - 14) / 2;

        // Pill background
        g.fill(pillLeft, pillY, pillRight, pillY + 14, GOLD_PILL);
        border(g, pillLeft, pillY, PILL_W, 14, GOLD_DIM);
        String roleName = role.displayName;
        g.drawString(font, roleName, pillLeft + (PILL_W - font.width(roleName)) / 2, pillY + 3, GOLD, false);

        if (isOwner) {
            // ← arrow
            boolean hovL = inside(mx, my, arrLX, cy, ARR_W, ROW_H);
            g.fill(arrLX, pillY, arrLX + ARR_W, pillY + 14, hovL ? CELL_HOV : CELL);
            border(g, arrLX, pillY, ARR_W, 14, hovL ? GOLD : GOLD_DIM);
            g.drawString(font, "<", arrLX + (ARR_W - font.width("<")) / 2, pillY + 3, hovL ? GOLD : GRAY, false);
            // → arrow
            boolean hovR = inside(mx, my, arrRX, cy, ARR_W, ROW_H);
            g.fill(arrRX, pillY, arrRX + ARR_W, pillY + 14, hovR ? CELL_HOV : CELL);
            border(g, arrRX, pillY, ARR_W, 14, hovR ? GOLD : GOLD_DIM);
            g.drawString(font, ">", arrRX + (ARR_W - font.width(">")) / 2, pillY + 3, hovR ? GOLD : GRAY, false);
        }
    }

    // ── TAB PAR JOUEUR ────────────────────────────────────────────────────

    private void renderTabJoueur(GuiGraphics g, int mx, int my, int x, int y) {
        String title = "MEMBRES PAR RÔLE";
        g.drawString(font, Component.literal(title).withStyle(s -> s.withBold(true)),
            x + (W - font.width(title)) / 2, y + 8, GOLD, false);
        String sub = "Gérez les rôles des membres de votre île";
        g.drawString(font, sub, x + (W - font.width(sub)) / 2, y + 22, GRAY, false);

        // Tab button "PAR RÔLE"
        int tabX = x + 8, tabY = y + 8;
        boolean hovTab = inside(mx, my, tabX, tabY, 80, 18);
        g.fill(tabX, tabY, tabX + 80, tabY + 18, hovTab ? CELL_HOV : CELL);
        border(g, tabX, tabY, 80, 18, hovTab ? GOLD : GOLD_DIM);
        String tabLabel = "PAR RÔLE";
        g.drawString(font, tabLabel, tabX + (80 - font.width(tabLabel)) / 2, tabY + 5, hovTab ? GOLD : GRAY, false);

        int bodyY   = y + HEADER_H;
        int visRows = Math.min(MAX_ROWS, members.size());

        for (int i = 0; i < visRows; i++) {
            int idx    = scroll + i;
            if (idx >= members.size()) break;
            MemberEntry m   = members.get(idx);
            int rowY        = bodyY + i * ROW_H;
            int bg          = (i % 2 == 0) ? CELL : CELL_ALT;
            g.fill(x, rowY, x + W, rowY + ROW_H, bg);
            if (i > 0) g.fill(x + 4, rowY, x + W - 4, rowY + 1, 0xFF131F2F);
            renderMemberRow(g, mx, my, x, rowY, W, m);
        }

        if (members.isEmpty()) {
            String msg = "Aucun membre sur cette île.";
            g.drawString(font, msg, x + (W - font.width(msg)) / 2, bodyY + 40, GRAY, false);
        }

        if (members.size() > MAX_ROWS) {
            int barH   = MAX_ROWS * ROW_H;
            int thumbH = Math.max(16, barH * MAX_ROWS / members.size());
            int thumbY = bodyY + (barH - thumbH) * scroll / (members.size() - MAX_ROWS);
            g.fill(x + W - 3, bodyY, x + W - 2, bodyY + barH, 0xFF1A2B3A);
            g.fill(x + W - 3, thumbY, x + W - 2, thumbY + thumbH, GOLD_DIM);
        }
    }

    private void renderMemberRow(GuiGraphics g, int mx, int my, int rx, int ry, int rw, MemberEntry m) {
        boolean isFondateur = m.role() >= IslandRole.FONDATEUR.level;
        IslandRole role = IslandRole.fromLevel(m.role());

        // Face
        ResourceLocation skin = findSkin(m.name());
        g.blit(skin, rx + 8, ry + (ROW_H - FACE_SZ) / 2, FACE_SZ, FACE_SZ, 8f, 8f, 8, 8, 64, 64);
        g.blit(skin, rx + 7, ry + (ROW_H - FACE_SZ) / 2 - 1, FACE_SZ + 2, FACE_SZ + 2, 40f, 8f, 8, 8, 64, 64);

        // Name
        g.drawString(font, m.name(), rx + 32, ry + (ROW_H - 8) / 2, WHITE, false);

        // Pill + arrows
        int pillRight = rx + rw - 10;
        int pillLeft  = pillRight - PILL_W;
        int arrLX     = pillLeft - ARR_W - 2;
        int arrRX     = pillRight + 2;
        int pillY     = ry + (ROW_H - 14) / 2;

        int pillColor = isFondateur ? 0xFF2A1A00 : GOLD_PILL;
        int textColor = isFondateur ? LOCKED : GOLD;
        g.fill(pillLeft, pillY, pillRight, pillY + 14, pillColor);
        border(g, pillLeft, pillY, PILL_W, 14, isFondateur ? LOCKED : GOLD_DIM);
        String roleName = role.displayName;
        g.drawString(font, roleName, pillLeft + (PILL_W - font.width(roleName)) / 2, pillY + 3, textColor, false);

        if (isOwner && !isFondateur) {
            boolean hovL = inside(mx, my, arrLX, ry, ARR_W, ROW_H);
            g.fill(arrLX, pillY, arrLX + ARR_W, pillY + 14, hovL ? CELL_HOV : CELL);
            border(g, arrLX, pillY, ARR_W, 14, hovL ? GOLD : GOLD_DIM);
            g.drawString(font, "<", arrLX + (ARR_W - font.width("<")) / 2, pillY + 3, hovL ? GOLD : GRAY, false);

            boolean hovR = inside(mx, my, arrRX, ry, ARR_W, ROW_H);
            g.fill(arrRX, pillY, arrRX + ARR_W, pillY + 14, hovR ? CELL_HOV : CELL);
            border(g, arrRX, pillY, ARR_W, 14, hovR ? GOLD : GOLD_DIM);
            g.drawString(font, ">", arrRX + (ARR_W - font.width(">")) / 2, pillY + 3, hovR ? GOLD : GRAY, false);
        }
    }

    // ── Mouse ─────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = ox(), y = oy();

        if (tabRole) {
            // Tab switch button
            int tabX = x + W - 100 - 8, tabY = y + 8;
            if (inside(mx, my, tabX, tabY, 100, 18)) { click(); tabRole = false; scroll = 0; return true; }

            // Perm arrows
            int bodyY   = y + HEADER_H;
            int totalRows = (int) Math.ceil(perms.size() / (double) COLS);
            int visRows = Math.min(MAX_ROWS, totalRows);
            if (!isOwner) return super.mouseClicked(mx, my, btn);

            for (int row = 0; row < visRows; row++) {
                int dataRow = scroll + row;
                int rowY    = bodyY + row * ROW_H;
                for (int col = 0; col < COLS; col++) {
                    int idx = dataRow * COLS + col;
                    if (idx >= perms.size()) break;
                    PermEntry e = perms.get(idx);
                    int cw     = COL_W;
                    int cx     = x + col * cw;
                    int pillRight = cx + cw - 18;
                    int pillLeft  = pillRight - PILL_W;
                    int arrLX     = pillLeft - ARR_W - 2;
                    int arrRX     = pillRight + 2;

                    if (inside(mx, my, arrLX, rowY, ARR_W, ROW_H)) {
                        int newRole = IslandRole.fromLevel(e.minRole()).prev().level;
                        PacketDistributor.sendToServer(new IslandPermsTogglePacket(e.id(), newRole));
                        click();
                        return true;
                    }
                    if (inside(mx, my, arrRX, rowY, ARR_W, ROW_H)) {
                        int newRole = IslandRole.fromLevel(e.minRole()).next().level;
                        PacketDistributor.sendToServer(new IslandPermsTogglePacket(e.id(), newRole));
                        click();
                        return true;
                    }
                }
            }
        } else {
            // Tab switch button
            int tabX = x + 8, tabY = y + 8;
            if (inside(mx, my, tabX, tabY, 80, 18)) { click(); tabRole = true; scroll = 0; return true; }

            if (!isOwner) return super.mouseClicked(mx, my, btn);

            int bodyY   = y + HEADER_H;
            int visRows = Math.min(MAX_ROWS, members.size());
            for (int i = 0; i < visRows; i++) {
                int idx = scroll + i;
                if (idx >= members.size()) break;
                MemberEntry m = members.get(idx);
                if (m.role() >= IslandRole.FONDATEUR.level) continue;
                int rowY      = bodyY + i * ROW_H;
                int pillRight = x + W - 10;
                int pillLeft  = pillRight - PILL_W;
                int arrLX     = pillLeft - ARR_W - 2;
                int arrRX     = pillRight + 2;

                if (inside(mx, my, arrLX, rowY, ARR_W, ROW_H)) {
                    int newRole = IslandRole.fromLevel(m.role()).prev().level;
                    PacketDistributor.sendToServer(new IslandPlayerPermsTogglePacket(m.name(), newRole));
                    click();
                    return true;
                }
                if (inside(mx, my, arrRX, rowY, ARR_W, ROW_H)) {
                    int newRole = IslandRole.fromLevel(m.role()).next().level;
                    if (newRole >= IslandRole.FONDATEUR.level) newRole = IslandRole.CO_FONDATEUR.level;
                    PacketDistributor.sendToServer(new IslandPlayerPermsTogglePacket(m.name(), newRole));
                    click();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int total = tabRole ? (int) Math.ceil(perms.size() / (double) COLS) : members.size();
        int max   = Math.max(0, total - MAX_ROWS);
        scroll    = (int) Math.max(0, Math.min(max, scroll - dy));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int mods) {
        if (keyCode == 256) { minecraft.setScreen(new IslandScreen()); return true; }
        return super.keyPressed(keyCode, scanCode, mods);
    }

    // ── Utilities ─────────────────────────────────────────────────────────

    private ResourceLocation findSkin(String name) {
        if (minecraft.level == null) return ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
        return minecraft.level.players().stream()
            .filter(p -> p.getName().getString().equalsIgnoreCase(name))
            .findFirst()
            .map(p -> ((AbstractClientPlayer) p).getSkin().texture())
            .orElseGet(() -> ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png"));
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
