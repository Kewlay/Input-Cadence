package dev.lockout;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class PanelScreen extends Screen {
    private GuiGraphics graphics;
    PanelScreen() { super(Component.literal("Attack Lockout Fixer")); }
    abstract void paint(int mouseX, int mouseY);
    private static final net.minecraft.resources.Identifier WHEEL =
            net.minecraft.resources.Identifier.fromNamespaceAndPath("attack_lockout_fixer","wheel");
    void wheelSprite(int x,int y,int size) {
        graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,WHEEL,x,y,size,size);
    }
    @Override public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int x,int y,float delta) {
        if (net.minecraft.client.Minecraft.getInstance().level==null) super.renderBackground(g,x,y,delta);
    }
    void box(int x, int y, int w, int h, int color) { graphics.fill(x,y,x+w,y+h,color); }
    void ink(Component text, int x, int y, int color) { graphics.drawString(font,text.getVisualOrderText(),x,y,color); }
    @Override public void render(GuiGraphics g, int x, int y, float delta) {
        graphics=g;
        paint(x,y);
        super.render(g,x,y,delta);
        graphics=null;
    }
}
