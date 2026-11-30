package dev.lockout;

import com.terraformersmc.modmenu.api.*;
import java.util.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class Menu implements ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory() { return Options::new; }

    private static final class Options extends PanelScreen {
        private record Row(Button button, Component label, int labelOffset, Component value, int valueWidth,
                           Settings setting, int fill, boolean selected) {}
        private record HelpLine(Component text, int y) {}
        private final List<HelpLine> helpLines=new ArrayList<>();
        private Settings wrappedDetail;
        private static final Settings[] SETTINGS=Settings.values();
        private final Screen parent;
        private final List<Row> rows = new ArrayList<>();
        private final Set<String> collapsed = new HashSet<>();
        private final ArrayDeque<Runnable> history = new ArrayDeque<>();
        private final int[] draft = Arrays.stream(SETTINGS).mapToInt(s -> s.value).toArray();
        private final Component[] hexLabels=new Component[SETTINGS.length];
        private String tab = "General", query = "";
        private Settings detail = Settings.ENABLED;
        private EditBox search;
        private int split;
        private static final int OLIVE=1, DARK=0xFF191919, BORDER=0xFF444444, WHITE=0xFFF4F4F4;
        private static final int TOGGLE_SIZE=11;
        private Settings editingColor=Settings.BACKGROUND;
        private EditBox hexField;
        private Button undo, apply;
        private int rgb(Settings s) { return draft[s.ordinal()]; }
        private static int contrast(int rgb) {
            int light=299*((rgb>>16)&255)+587*((rgb>>8)&255)+114*(rgb&255);
            return light>145000 ? 0xFF111111 : WHITE;
        }
        Options(Screen parent) { this.parent=parent; }

        private Button row(String label, String value, Settings s, int x, int y, int w, int h,
                           int fill, boolean selected, Runnable action) {
            String accessible = label + (value.isEmpty() ? "" : " " + value);
            Button b=addWidget(Button.builder(Component.literal(accessible), ignored -> action.run()).bounds(x,y,w,h).build());
            int offset=4, valueWidth=0;
            if (value.isEmpty()) offset=(w-font.width(label))/2;
            else if (s!=null && s.toggle) label=font.plainSubstrByWidth(label,w-TOGGLE_SIZE-12);
            else {
                valueWidth=font.width(value);
                label=font.plainSubstrByWidth(label,Math.max(1,w-valueWidth-9));
            }
            rows.add(new Row(b,Component.literal(label),offset,value.isEmpty() ? null : Component.literal(value),
                    valueWidth,s,fill,selected));
            return b;
        }
        private void change(Settings s, int v) {
            if (draft[s.ordinal()] == v) return;
            recordValue(s,v);
            detail=s;
            rebuildWidgets();
        }
        private void recordValue(Settings s,int value) {
            if (draft[s.ordinal()]==value) return;
            int index=s.ordinal(), previous=draft[index];
            history.push(() -> draft[index]=previous);
            draft[index]=value;
            if (s.isColor()) hexLabels[index]=Component.literal(Settings.hex(value));
            if (undo!=null) undo.active=true;
            updateApplyButton();
        }
        private void updateApplyButton() {
            if (apply==null) return;
            for (Settings s : SETTINGS) {
                if (rgb(s)!=s.value) { apply.active=true; return; }
            }
            apply.active=false;
        }
        private final List<IntegerSlider> tracks=new ArrayList<>();
        private final List<EditBox> themedFields=new ArrayList<>();
        private ColorWheel wheel;
        private IntegerSlider shade;
        private boolean pickerUpdate;
        private EditBox field(int x,int y,int width,String label) {
            EditBox field=new EditBox(font,x+5,y+5,width-10,12,Component.literal(label));
            field.setBordered(false);
            themedFields.add(field);
            return addRenderableWidget(field);
        }
        private IntegerSlider track(int x,int y,int w,String label,int min,int max,int value,java.util.function.IntConsumer listener) {
            IntegerSlider slider=addWidget(new IntegerSlider(x,y,w,label,min,max,value,listener));
            tracks.add(slider);
            return slider;
        }
        private void spacing(int y) {
            int value=rgb(Settings.GAP)+1;
            EditBox field=field(split-56,y+5,28,"Spacing in ticks");
            field.setValue(Integer.toString(value));
            IntegerSlider slider=track(5,y,split-65,"Attack spacing",1,3,value,n -> {
                detail=Settings.GAP;
                recordValue(Settings.GAP,n-1);
                if (!field.getValue().equals(Integer.toString(n))) field.setValue(Integer.toString(n));
            });
            field.setResponder(v -> {
                if (v.isEmpty()) return;
                if (!v.matches("[1-3]")) { field.setValue(Integer.toString(rgb(Settings.GAP)+1)); return; }
                int n=Integer.parseInt(v);
                if (n!=rgb(Settings.GAP)+1) {
                    slider.sync(n);
                    recordValue(Settings.GAP,n-1);
                }
                detail=Settings.GAP;
            });
        }
        private void colorPicker(int y) {
            int size=Math.min(Math.min(100,split/2-8),Math.max(32,height-y-6));
            int x=size+12,w=split-x-6;
            wheel=addWidget(new ColorWheel(6,y,size,rgb(editingColor),result -> {
                recordValue(editingColor,result);
                pickerUpdate=true;
                hexField.setValue(hexLabels[editingColor.ordinal()].getString());
                pickerUpdate=false;
                if (shade!=null && wheel.brightness()!=shade.number())
                    shade.sync(wheel.brightness());
            }));
            hexField=field(x,y,w,editingColor.label+" hex");
            hexField.setMaxLength(7);
            hexField.setValue(Settings.hex(rgb(editingColor)));
            shade=track(x,y+23,w,"Brightness",0,100,wheel.brightness(),wheel::shade);
            hexField.setResponder(v -> {
                String digits=v.startsWith("#") ? v.substring(1) : v;
                boolean valid=digits.matches("[a-fA-F0-9]{6}");
                hexField.setTextColor(valid ? WHITE : 0xFFFFAA77);
                if (!valid || pickerUpdate) return;
                int result=Integer.parseInt(digits,16);
                recordValue(editingColor,result);
                wheel.sync(result);
                shade.sync(wheel.brightness());
            });
        }
        @Override protected void init() {
            rows.clear();
            wrappedDetail=null;
            if (tab.equals("Appearance")) {
                hexLabels[Settings.ACCENT.ordinal()]=Component.literal(Settings.hex(rgb(Settings.ACCENT)));
                hexLabels[Settings.BACKGROUND.ordinal()]=Component.literal(Settings.hex(rgb(Settings.BACKGROUND)));
            }
            tracks.clear(); themedFields.clear(); wheel=null; shade=null;
            split=width*2/3;
            int half=(width-12)/3;
            int tabX=6;
            for(String name : List.of("General","Timing","Appearance")) {
                row(name,"",null,tabX,1,half,20,DARK,tab.equals(name),() -> {
                    tab=name; query=""; detail=name.equals("General") ? Settings.ENABLED : name.equals("Timing") ? Settings.QUEUE : editingColor; rebuildWidgets();
                });
                tabX+=half;
            }
            int y=25;
            String group="";
            String term=query.strip().toLowerCase(Locale.ROOT);
            for(Settings s : SETTINGS) {
                if (!s.tab.equals(tab) || !(s.label+" "+s.group).toLowerCase(Locale.ROOT).contains(term)) continue;
                if (!s.group.equals(group)) {
                    group=s.group;
                    row((collapsed.contains(group) && term.isEmpty() ? "▸  " : "▾  ")+group,"",null,5,y,split-10,15,0x48212B13,false,() -> {
                        if (!collapsed.remove(s.group)) collapsed.add(s.group);
                        rebuildWidgets();
                    });
                    y+=17;
                }
                if (collapsed.contains(group) && term.isEmpty()) continue;
                int index=s.ordinal();
                if (s==Settings.GAP) spacing(y);
                else if (s==Settings.OPACITY) track(5,y,split-31,s.label,0,100,rgb(s),v -> {
                    detail=s; recordValue(s,v);
                });
                else if (s.isColor()) {
                    row(s.label,hexLabels[index].getString(),s,5,y,split-31,19,OLIVE,editingColor==s,() -> {
                        editingColor=s; detail=s; rebuildWidgets(); setFocused(hexField);
                        hexField.setCursorPosition(0); hexField.setHighlightPos(hexField.getValue().length());
                    });
                }
                else row(s.label,s.choices[draft[index]],s,5,y,split-31,19,OLIVE,false,
                        () -> change(s,(draft[index]+1)%s.choices.length));
                row("↻","",s,split-25,y,20,19,DARK,false,() -> change(s,s.defaultValue()))
                        .setMessage(Component.literal("Reset "+s.label));
                y+=(s==Settings.GAP || s==Settings.OPACITY) ? IntegerSlider.HEIGHT+2 : 21;
            }
            if (tab.equals("Appearance") && y>25 && (!collapsed.contains("Colors") || !term.isEmpty())) colorPicker(y+3);
            int x=split+6, w=width-x-6;
            search=addRenderableWidget(new EditBox(font,x,height-83,w,17,Component.literal("Search settings")));
            search.setHint(Component.literal("Search tab…"));
            search.setValue(query);
            search.setResponder(v -> { query=v; rebuildWidgets(); setFocused(search); });
            row("Reset","",null,x,height-63,w/2-1,18,OLIVE,false,() -> {
                int[] previous=draft.clone();
                history.push(() -> System.arraycopy(previous,0,draft,0,draft.length));
                for(Settings s : SETTINGS) draft[s.ordinal()]=s.defaultValue();
                rebuildWidgets();
            });
            undo=row("Undo","",null,x+w/2+1,height-63,w-w/2-1,18,OLIVE,false,() -> {
                history.pop().run(); rebuildWidgets();
            });
            undo.active=!history.isEmpty();
            apply=row("Apply","",null,x,height-43,w,18,OLIVE,false,this::applyChanges);
            updateApplyButton();
            row("Done","",null,x,height-23,w,18,OLIVE,false,this::onClose);
        }
        @Override void paint(int mx,int my) {
            int background=rgb(Settings.BACKGROUND), accent=rgb(Settings.ACCENT);
            int alpha=Math.round(rgb(Settings.OPACITY)*2.55f);
            if (alpha>0) box(0,0,width,height,(alpha<<24)|background);
            box(split,22,1,height-22,BORDER);
            if (wheel!=null) wheel.paint(this);
            for(EditBox field : themedFields) {
                int x=field.getX()-5,y=field.getY()-5,w=field.getWidth()+10;
                box(x,y,w,19,field.isFocused() ? WHITE : BORDER);
                box(x+1,y+1,w-2,17,DARK);
                box(x+1,y+16,w-2,2,0xFF000000|accent);
            }
            for(IntegerSlider slider : tracks) {
                int x=slider.getX(), y=slider.getY(), w=slider.getWidth();
                boolean hover=mx>=x && mx<x+w && my>=y && my<y+slider.getHeight();
                box(x,y,w,slider.getHeight(),slider.isFocused() || hover ? WHITE : BORDER);
                box(x+1,y+1,w-2,slider.getHeight()-2,DARK);
                ink(slider.displayLabel(),x+5,y+3,WHITE);
                int start=x+IntegerSlider.END_MARGIN, length=w-2*IntegerSlider.END_MARGIN;
                int thumb=(int)Math.round(slider.position()*length);
                box(start,y+17,length,7,BORDER);
                box(start,y+17,thumb,7,accent|0xFF000000);
                box(start+thumb-8,y+14,16,13,WHITE);
                box(start+thumb-7,y+15,14,11,accent|0xFF000000);
                box(start+thumb-2,y+17,1,7,contrast(accent));
                box(start+thumb+1,y+17,1,7,contrast(accent));
            }
            for(Row r : rows) {
                Button b=r.button;
                int x=b.getX(), y=b.getY(), w=b.getWidth(), h=b.getHeight();
                boolean hover=mx>=x && mx<x+w && my>=y && my<y+h;
                boolean highlight=hover || b.isFocused();
                if ((hover || b.isFocused()) && r.setting!=null) detail=r.setting;
                box(x,y,w,h,highlight || r.selected ? WHITE : BORDER);
                int fill=!b.active ? DARK : r.fill==OLIVE ? (0xFF000000|accent) : r.fill==DARK ? DARK : 0xFF101010;
                box(x+1,y+1,w-2,h-2,fill);
                int foreground=contrast(fill);
                int baseline=y+(h-8)/2;
                if(r.value==null) ink(r.label,x+r.labelOffset,baseline,b.active ? foreground : 0xFF999999);
                else if (r.setting!=null && r.setting.toggle) {
                    int size=TOGGLE_SIZE, left=x+w-size-4, top=y+(h-size)/2;
                    ink(r.label,x+4,baseline,foreground);
                    box(left,top,size,size,foreground);
                    box(left+1,top+1,size-2,size-2,fill);
                    if (draft[r.setting.ordinal()]==0) box(left+2,top+2,size-4,size-4,foreground);
                }
                else {
                    int vw=r.valueWidth;
                    ink(r.label,x+4,baseline,foreground);
                    Component shown=r.setting!=null && r.setting.isColor() ? hexLabels[r.setting.ordinal()] : r.value;
                    if (r.setting!=null && r.setting.isColor()) {
                        box(x+w-vw-19,y+4,11,11,BORDER);
                        box(x+w-vw-18,y+5,9,9,0xFF000000|rgb(r.setting));
                    }
                    ink(shown,x+w-vw-4,baseline,foreground);
                }
            }
            int x=split+7;
            if (wrappedDetail!=detail) wrapHelp(width-x-6);
            int textColor=alpha<128 ? WHITE : contrast(background);
            for (HelpLine line : helpLines) ink(line.text,x,line.y,textColor);
        }
        private void wrapHelp(int w) {
            wrappedDetail=detail;
            helpLines.clear();
            int y=30;
            for(String paragraph : List.of(detail.label,detail.help)) {
                String rest=paragraph;
                while (!rest.isEmpty() && y+9<search.getY()-3) {
                    String line=font.plainSubstrByWidth(rest,w);
                    if(line.isEmpty()) break;
                    if(line.length()<rest.length() && line.lastIndexOf(' ')>0) line=line.substring(0,line.lastIndexOf(' '));
                    helpLines.add(new HelpLine(Component.literal(line),y));
                    y+=10; rest=rest.substring(line.length()).stripLeading();
                }
                y+=4;
            }
        }
        private void applyChanges() {
            for(Settings s : Settings.values()) s.value=draft[s.ordinal()];
            Input.clear();
            Settings.save();
            updateApplyButton();
        }
        @Override public void onClose() {
            applyChanges();
            Port.open(parent);
        }
    }
}
