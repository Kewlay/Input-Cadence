package dev.lockout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
public final class Port {
    public static boolean inGame(Minecraft mc) { return mc.gui.screen() == null; }
    public static void open(Screen screen) { Minecraft.getInstance().gui.setScreen(screen); }
}
