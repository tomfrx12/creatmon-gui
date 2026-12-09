package fr.creatmon.shop.client;

import fr.creatmon.shop.network.IslandPlayerPermsPacket;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// This screen is superseded by IslandPermsScreen (PAR JOUEUR tab).
// Kept as stub so the packet handler still compiles.
public class IslandPlayerPermsScreen extends Screen {

    public IslandPlayerPermsScreen(IslandPlayerPermsPacket pkt) {
        super(Component.literal("Permissions joueur"));
    }

    @Override
    public void init() {
        if (IslandPermsScreen.lastPacket != null)
            minecraft.setScreen(new IslandPermsScreen(IslandPermsScreen.lastPacket));
        else
            minecraft.setScreen(new IslandScreen());
    }

    @Override public boolean isPauseScreen() { return false; }
}
