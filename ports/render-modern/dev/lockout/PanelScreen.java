package dev.lockout;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class PanelScreen extends Screen {
    private GuiGraphicsExtractor graphics;
    PanelScreen() { super(Component.literal("Attack Lockout Fixer")); }
    abstract void paint(int mouseX, int mouseY);
    private static final net.minecraft.resources.Identifier WHEEL =
            net.minecraft.resources.Identifier.fromNamespaceAndPath("attack_lockout_fixer","wheel");
    void wheelSprite(int x,int y,int size) {
        graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,WHEEL,x,y,size,size);
    }
    @Override public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,float delta) {
        if (net.minecraft.client.Minecraft.getInstance().level==null) super.extractBackground(g,x,y,delta);
    }
    void box(int x, int y, int w, int h, int color) { graphics.fill(x,y,x+w,y+h,color); }
    void ink(Component text, int x, int y, int color) { graphics.text(font,text.getVisualOrderText(),x,y,color); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        graphics=g;
        paint(x,y);
        super.extractRenderState(g,x,y,delta);
        graphics=null;
    }
}
