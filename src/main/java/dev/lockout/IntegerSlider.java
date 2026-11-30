package dev.lockout;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

final class IntegerSlider extends AbstractSliderButton {
    static final int HEIGHT=30, END_MARGIN=10;
    private final String label;
    private final int min, max;
    private final IntConsumer changed;
    private Component displayLabel;
    private int displayedNumber;
    Component displayLabel() { return displayLabel; }

    IntegerSlider(int x,int y,int width,String label,int min,int max,int initial,IntConsumer changed) {
        super(x,y,width,HEIGHT,Component.literal(label),(initial-min)/(double)(max-min));
        this.label=label;
        this.min=min;
        this.max=max;
        this.changed=changed;
        updateMessage();
    }
    int number() {
        return min==1 && max==3 ? 1+Math.min(2,(int)(value*3)) : min+(int)Math.round(value*(max-min));
    }
    double position() { return value; }
    void sync(int number) {
        value=min==1 && max==3 ? (number-.5)/3 : (number-min)/(double)(max-min);
        updateMessage();
    }
    @Override protected void updateMessage() {
        if (label==null) return;
        int n=number();
        if (displayLabel!=null && displayedNumber==n) return;
        displayedNumber=n;
        String message=min==1 && max==3 ? "Attack Spacing: "+n+(n==1 ? " Tick" : " Ticks") : label+" "+n;
        setMessage(Component.literal(message));
        displayLabel=min==1 && max==3 ? getMessage() : Component.literal(message+"%");
    }
    private void moveTo(double x) {
        setValue(Math.clamp((x-getX()-END_MARGIN)/(getWidth()-2.0*END_MARGIN),0.0,1.0));
    }
    @Override public void onClick(net.minecraft.client.input.MouseButtonEvent event,boolean twice) { moveTo(event.x()); }
    @Override protected void onDrag(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy) { moveTo(event.x()); }
    @Override protected void applyValue() {
        int next=number();
        changed.accept(next);
    }
    @Override public boolean keyPressed(KeyEvent key) {
        if (key.isLeft() || key.isRight()) {
            sync(Math.clamp(number()+(key.isLeft() ? -1 : 1),min,max));
            changed.accept(number());
            return true;
        }
        return super.keyPressed(key);
    }
}
