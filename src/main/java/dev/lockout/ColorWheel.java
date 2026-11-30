package dev.lockout;

import java.awt.Color;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class ColorWheel extends AbstractSliderButton {
    private final IntConsumer changed;
    private float hue, saturation, brightness;
    ColorWheel(int x,int y,int size,int rgb,IntConsumer changed) {
        super(x,y,size,size,Component.literal("Color wheel"),0);
        this.changed=changed;
        sync(rgb);
    }
    void sync(int rgb) {
        float[] hsv=Color.RGBtoHSB(rgb>>16,(rgb>>8)&255,rgb&255,null);
        if (hsv[1]>0) hue=hsv[0];
        saturation=hsv[1];
        brightness=hsv[2];
    }
    private void emit() { changed.accept(Color.HSBtoRGB(hue,saturation,brightness)&0xFFFFFF); }
    int brightness() { return Math.round(brightness*100); }
    void shade(int percent) { brightness=percent/100f; emit(); }
    private void pick(MouseButtonEvent event) {
        double radius=getWidth()/2.0;
        double x=(event.x()-getX()-radius)/radius,y=(getY()+radius-event.y())/radius;
        hue=(float)(Math.atan2(y,x)/(2*Math.PI));
        saturation=(float)Math.min(1,Math.hypot(x,y));
        if (brightness==0) brightness=1;
        emit();
    }
    @Override public void onClick(MouseButtonEvent e,boolean twice) { pick(e); }
    @Override protected void onDrag(MouseButtonEvent e,double dx,double dy) { pick(e); }
    @Override public boolean keyPressed(KeyEvent key) {
        if (key.isLeft() || key.isRight()) hue+=(key.isLeft() ? -1 : 1)/72f;
        else if (key.isUp() || key.isDown()) saturation=Math.clamp(saturation+(key.isUp() ? .05f : -.05f),0f,1f);
        else return false;
        if (brightness==0) brightness=1;
        emit();
        return true;
    }
    void paint(PanelScreen screen) {
        int size=getWidth();
        screen.wheelSprite(getX(),getY(),size);
        double angle=hue*Math.PI*2,r=(size/2.0-1)*saturation;
        int x=getX()+size/2+(int)Math.round(Math.cos(angle)*r);
        int y=getY()+size/2-(int)Math.round(Math.sin(angle)*r);
        screen.box(x-2,y-2,5,5,0xFF171717);
        screen.box(x-1,y-1,3,3,0xFFFFFFFF);
        screen.box(x,y,1,1,Color.HSBtoRGB(hue,saturation,brightness));
    }
    @Override protected void updateMessage() {}
    @Override protected void applyValue() {}
}
