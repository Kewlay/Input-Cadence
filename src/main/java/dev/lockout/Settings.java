package dev.lockout;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

enum Settings {
    ENABLED("enabled", "Mod enabled", "Enable input scheduling and same-slot protection.", "General", "Main", true),
    QUEUE("queue", "Queue attacks", "Schedule each click once, in press order. Blocked clicks expire on their scheduled tick.", "Timing", "Attack scheduling", true),
    GAP("spacing", "Attack spacing", "Minimum client ticks between queued attempts. One tick is fastest. Extra spacing can make moving targets harder to hit.", "Timing", "Attack scheduling", "1 tick", "2 ticks", "3 ticks"),
    SPEAR("improvedSpearHandling", "Improved Spear Handling", "With Queue attacks enabled, resolve a same-tick spear swap before a single attack. Disable to let Minecraft handle spear clicks and swaps directly.", "Timing", "Attack scheduling", true),
    EARLY("earlySwap", "Early hotbar swap", "Select the next requested slot after the current attack on the same tick. Disable to select it during the next input tick.", "Timing", "Hotbar", true),
    SKIP("skipSameSlot", "Ignore slot reselect", "Skip redundant presses of the hotkey for the slot already selected.", "Timing", "Hotbar", true),
    SOLO("singleplayer", "Singleplayer", "Apply your settings in locally hosted worlds.", "General", "Worlds", true),
    ONLINE("multiplayer", "Multiplayer", "Apply your settings when connected to a remote server.", "General", "Worlds", true),
    OPACITY("opacity", "Opacity", "Adjust how much of the world shows through the backdrop. Zero is transparent and 100 is opaque.", "Appearance", "Colors"),
    BACKGROUND("background", "Background", "Choose a hue around the wheel and drag toward the center for softer colors. Brightness controls the shade.", "Appearance", "Colors"),
    ACCENT("accent", "Accent", "Choose the fill color for settings and action buttons.", "Appearance", "Colors");

    final String key, label, help, tab, group;
    final String[] choices;
    boolean toggle;
    int value;
    Settings(String key, String label, String help, String tab, String group, boolean enabled) {
        this(key,label,help,tab,group,"Enabled","Disabled");
        toggle=true;
    }
    Settings(String key, String label, String help, String tab, String group, String... choices) {
        this.key=key; this.label=label; this.help=help; this.tab=tab; this.group=group; this.choices=choices;
    }
    boolean on() { return value == 0; }
    boolean isColor() { return this == BACKGROUND || this == ACCENT; }
    int defaultValue() { return this == OPACITY ? 100 : this == ACCENT ? 0x51682F : 0; }
    private static final java.util.HexFormat HEX=java.util.HexFormat.of().withUpperCase();
    static String hex(int rgb) { return "#"+HEX.toHexDigits(rgb,6); }
    private static final java.nio.file.Path path = FabricLoader.getInstance().getConfigDir().resolve("attack-lockout-fixer.properties");
    static {
        for (Settings s : values()) s.value=s.defaultValue();
        if (Files.isRegularFile(path)) try (var reader = Files.newBufferedReader(path)) {
            Properties p = new Properties();
            p.load(reader);
            for (Settings s : values()) {
                String raw = p.getProperty(s.key, "");
                if (s.isColor()) {
                    if (raw.matches("#[0-9A-Fa-f]{6}")) s.value=Integer.parseInt(raw.substring(1),16);
                } else if (s == OPACITY) {
                    if (raw.matches("[0-9]{1,3}")) s.value=Math.min(100,Integer.parseInt(raw));
                } else if (s == GAP) {
                    for (int i=0;i<s.choices.length;i++) if (raw.equals(Integer.toString(i+1))) s.value=i;
                } else if ("false".equalsIgnoreCase(raw)) s.value=1;
            }
        } catch (IOException | IllegalArgumentException e) { System.err.println("Attack Lockout Fixer config: " + e); }
    }
    static void save() {
        Properties p = new Properties();
        for (Settings s : values()) p.setProperty(s.key,s.isColor() ? hex(s.value) : s == OPACITY ? Integer.toString(s.value) : s == GAP ? Integer.toString(s.value+1) : Boolean.toString(s.on()));
        try (var writer = Files.newBufferedWriter(path)) { p.store(writer,"Attack Lockout Fixer"); }
        catch (IOException e) { System.err.println("Attack Lockout Fixer config: " + e); }
    }
}
