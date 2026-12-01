package dev.lockout.checks;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import dev.lockout.Menu;
import dev.lockout.mixin.KeyAccess;

public final class ClientCheck implements FabricClientGameTest {
    public static int stabs;
    public static final java.util.List<Integer> swings = new java.util.ArrayList<>();
    public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().create()) {
            ctx.waitFor(mc -> mc.player != null && mc.screen == null);
            ctx.runOnClient(mc -> {
                Screen menu = new Menu().getModConfigScreenFactory().create(null);
                mc.setScreen(menu);
                if (button(menu,"Apply").active) throw new AssertionError("Clean menu has pending changes");
                button(menu,"Timing").onPress(null);
                var number=field(menu,"Spacing in ticks");
                number.setValue("2");
                var slider=menu.children().stream().filter(net.minecraft.client.gui.components.AbstractSliderButton.class::isInstance)
                        .map(net.minecraft.client.gui.components.AbstractSliderButton.class::cast).findFirst().orElseThrow();
                if (!slider.getMessage().getString().equals("Attack Spacing: 2 Ticks")) throw new AssertionError("Slider sync");
                number.setValue("4");
                if (!number.getValue().equals("2")) throw new AssertionError("Invalid spacing");
                slider.onClick(new net.minecraft.client.input.MouseButtonEvent(slider.getX()+slider.getWidth()-2,
                        slider.getY()+5,new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                if (!number.getValue().equals("3")) throw new AssertionError("Number sync");
                if (!slider.getMessage().getString().equals("Attack Spacing: 3 Ticks")) throw new AssertionError("Plural label");
                button(menu,"Undo").onPress(null);
                button(menu,"Reset Attack spacing").onPress(null);
                if (menu.children().stream().noneMatch(c -> c instanceof net.minecraft.client.gui.components.AbstractSliderButton s
                        && s.getMessage().getString().equals("Attack Spacing: 1 Tick"))) throw new AssertionError("Singular label");
                var search = field(menu,"Search settings");
                search.setValue("reselect");
                button(menu,"Ignore slot reselect Enabled");
                if (menu.children().stream().anyMatch(child -> child instanceof net.minecraft.client.gui.components.Button b
                        && b.getMessage().getString().startsWith("Attack spacing"))) throw new AssertionError("Search filter");
                field(menu,"Search settings").setValue("");
                button(menu,"Appearance").onPress(null);
                field(menu,"Background hex").setValue("#232323");
                button(menu,"Accent #51682F").onPress(null);
                var hex=field(menu,"Accent hex");
                hex.setValue("#398BC2");
                var wheel=menu.children().stream().filter(net.minecraft.client.gui.components.AbstractSliderButton.class::isInstance)
                        .map(net.minecraft.client.gui.components.AbstractSliderButton.class::cast)
                        .filter(b -> b.getMessage().getString().equals("Color wheel")).findFirst().orElseThrow();
                wheel.onClick(new net.minecraft.client.input.MouseButtonEvent(wheel.getX()+wheel.getWidth()/2.0,wheel.getY()+wheel.getHeight()/2.0,
                        new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                if (!hex.getValue().equals("#C2C2C2")) throw new AssertionError("Color picker sync: "+hex.getValue());
                var opacity=menu.children().stream().filter(net.minecraft.client.gui.components.AbstractSliderButton.class::isInstance)
                        .map(net.minecraft.client.gui.components.AbstractSliderButton.class::cast)
                        .filter(b -> b.getMessage().getString().equals("Opacity 100")).findFirst().orElseThrow();
                opacity.onClick(new net.minecraft.client.input.MouseButtonEvent(opacity.getX()+2,opacity.getY()+5,
                        new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                if (!opacity.getMessage().getString().equals("Opacity 0") || !hex.getValue().equals("#C2C2C2"))
                    throw new AssertionError("Opacity must be independent of RGB");
                button(menu,"Reset").onPress(null);
                if (PerfAudit.ENABLED) PerfAudit.menu(mc,menu,"appearance");
            });
            ctx.waitTicks(2);
            ctx.takeScreenshot("lockout-appearance");
            ctx.runOnClient(mc -> button(mc.screen,"Timing").onPress(null));
            ctx.waitTicks(2);
            ctx.takeScreenshot("lockout-slider");
            if (PerfAudit.ENABLED) ctx.runOnClient(mc -> PerfAudit.menu(mc,mc.screen,"timing"));
            ctx.runOnClient(mc -> {
                Screen menu=mc.screen;
                button(menu,"Improved Spear Handling Enabled").onPress(null);
                var apply=button(menu,"Apply");
                if (!apply.active) throw new AssertionError("Edit should enable Apply");
                apply.onPress(null);
                if (mc.screen!=menu || button(menu,"Apply").active) throw new AssertionError("Apply should keep the clean menu open");
                var saved=new java.util.Properties();
                var path=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("attack-lockout-fixer.properties");
                try (var reader=java.nio.file.Files.newBufferedReader(path)) {
                    saved.load(reader);
                } catch (java.io.IOException e) { throw new AssertionError(e); }
                if (!"false".equals(saved.getProperty("improvedSpearHandling"))) throw new AssertionError("Apply did not save");
            });
            ctx.waitTicks(2);
            ctx.takeScreenshot("lockout-toggle-states");
            ctx.runOnClient(mc -> {
                button(mc.screen,"Undo").onPress(null);
                button(mc.screen,"Improved Spear Handling Enabled");
                if (!button(mc.screen,"Apply").active) throw new AssertionError("Undo after Apply should mark changes");
                button(mc.screen,"Done").onPress(null);
                mc.setScreen(null);
                mc.setWindowActive(true);
            });
            ctx.waitTicks(5);
            ctx.runOnClient(mc -> {
                if (!dev.lockout.Input.active()) throw new AssertionError("Inactive gameplay input");
                if (PerfAudit.ENABLED) PerfAudit.input();
                if (mc.hitResult == null) throw new AssertionError("Crosshair missing");
                mc.player.getInventory().setSelectedSlot(0);
                press(mc.options.keyHotbarSlots[0]);
                press(mc.options.keyHotbarSlots[3]);
                press(mc.options.keyAttack);
                press(mc.options.keyHotbarSlots[1]);
                press(mc.options.keyAttack);
            });
            ctx.waitTick();
            ctx.runOnClient(mc -> {
                if (!swings.equals(java.util.List.of(3))) throw new AssertionError("First tick attacks " + swings);
                if (mc.player.getInventory().getSelectedSlot() != 1) throw new AssertionError("Late swap");
            });
            ctx.waitTick();
            ctx.runOnClient(mc -> {
                if (mc.player.getInventory().getSelectedSlot() != 1) throw new AssertionError("Second slot");
                if (!swings.equals(java.util.List.of(3,1))) throw new AssertionError("Second tick attacks " + swings);
            });
            for (int held : new int[]{1,7}) {
                int tapped=8-held;
                ctx.runOnClient(mc -> {
                    var slot=mc.options.keyHotbarSlots[held];
                    KeyMapping.set(((KeyAccess)slot).lockout$key(),true);
                    press(slot);
                    press(mc.options.keyHotbarSlots[tapped]);
                    press(slot); // OS repeat while the first key is still down
                });
                ctx.waitTick();
                ctx.runOnClient(mc -> {
                    if(mc.player.getInventory().getSelectedSlot()!=tapped) throw new AssertionError("Held key reclaimed slot "+held);
                    var slot=mc.options.keyHotbarSlots[held];
                    var key=((KeyAccess)slot).lockout$key();
                    KeyMapping.set(key,false);
                    KeyMapping.set(key,true);
                    press(slot);
                    KeyMapping.set(key,false);
                });
                ctx.waitTick();
                ctx.runOnClient(mc -> {
                    if(mc.player.getInventory().getSelectedSlot()!=held) throw new AssertionError("Fresh press ignored");
                });
            }
            for (boolean improved : new boolean[]{true,false}) {
                if (!improved) ctx.runOnClient(mc -> {
                    Screen menu=new Menu().getModConfigScreenFactory().create(null);
                    mc.setScreen(menu);
                    button(menu,"Timing").onPress(null);
                    button(menu,"Improved Spear Handling Enabled").onPress(null);
                    button(menu,"Done").onPress(null);
                    mc.setWindowActive(true);
                });
                for (boolean attackFirst : new boolean[]{true,false}) {
                ctx.runOnClient(mc -> {
                    var inv=mc.player.getInventory();
                    var spear=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SPEAR);
                    spear.enchant(mc.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                            .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LUNGE),1);
                    inv.setItem(4,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_HOE));
                    inv.setItem(5,spear);
                    inv.setSelectedSlot(4);
                });
                ctx.waitTicks(4);
                ctx.runOnClient(mc -> mc.player.resetAttackStrengthTicker());
                ctx.waitTicks(6);
                ctx.runOnClient(mc -> {
                    stabs=0;
                    if(attackFirst) press(mc.options.keyAttack);
                    press(mc.options.keyHotbarSlots[5]);
                    if(!attackFirst) press(mc.options.keyAttack);
                    int expected=improved ? 0 : 1;
                    if (((KeyAccess)mc.options.keyAttack).lockout$count()!=expected ||
                        ((KeyAccess)mc.options.keyHotbarSlots[5]).lockout$count()!=expected)
                        throw new AssertionError("Wrong input path, improved="+improved);
                });
                ctx.waitTick();
                ctx.runOnClient(mc -> { if(stabs!=1) throw new AssertionError("Expected one spear stab, got "+stabs); });
                }
            }
            ctx.runOnClient(mc -> {
                Screen menu=new Menu().getModConfigScreenFactory().create(null);
                mc.setScreen(menu);
                button(menu,"Timing").onPress(null);
                button(menu,"Improved Spear Handling Disabled").onPress(null);
                field(menu,"Spacing in ticks").setValue("3");
                button(menu,"Done").onPress(null);
                mc.setWindowActive(true);
                mc.player.getInventory().setSelectedSlot(0);
                var attack=mc.options.keyAttack;
                press(attack);
                dev.lockout.Input.prepare(0);
                if (!attack.consumeClick()) throw new AssertionError("Missing first click");
                dev.lockout.Input.finish();
                dev.lockout.Input.prepare(0); // One empty tick inside the three-tick gap.
                dev.lockout.Input.finish();
                press(attack);
                dev.lockout.Input.prepare(0);
                if (attack.consumeClick()) throw new AssertionError("Gap ended too early");
                dev.lockout.Input.finish();
                dev.lockout.Input.prepare(0);
                if (!attack.consumeClick()) throw new AssertionError("Idle tick failed to advance the gap");
                dev.lockout.Input.finish();
                menu=new Menu().getModConfigScreenFactory().create(null);
                mc.setScreen(menu);
                button(menu,"Timing").onPress(null);
                field(menu,"Spacing in ticks").setValue("1");
                button(menu,"Done").onPress(null);
            });
            checkBreachSwaps(ctx,world.getServer());
            System.out.println("LOCKOUT GAME CHECK PASSED");
        }
    }
    private static void checkBreachSwaps(ClientGameTestContext ctx,
            net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server) {
        server.runCommand("gamemode survival @a");
        server.runOnServer(game -> {
            var player=game.getPlayerList().getPlayers().getFirst();
            var breach=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MACE);
            breach.enchant(game.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                    .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.BREACH),4);
            player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
            player.getInventory().setItem(6,breach);
            player.inventoryMenu.broadcastChanges();
        });
        ctx.waitFor(mc -> mc.player.getInventory().getItem(6).is(net.minecraft.world.item.Items.MACE));
        float[] vanillaDamage=new float[2];
        for (boolean queued : new boolean[]{false,true}) {
            ctx.runOnClient(mc -> {
                var menu=new Menu().getModConfigScreenFactory().create(null);
                mc.setScreen(menu);
                button(menu,queued ? "Mod enabled Disabled" : "Mod enabled Enabled").onPress(null);
                button(menu,"Done").onPress(null);
                mc.setWindowActive(true);
            });
            for (boolean clickFirst : new boolean[]{false,true}) {
                ctx.runOnClient(mc -> {
                    mc.player.getInventory().setSelectedSlot(2);
                    mc.player.setYRot(0);
                    mc.player.setXRot(20);
                });
                ctx.waitTicks(22);
                int targetId=server.computeOnServer(game -> {
                    var player=game.getPlayerList().getPlayers().getFirst();
                    var level=game.overworld();
                    var cow=net.minecraft.world.entity.EntityType.COW.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    cow.setNoAi(true);
                    cow.setNoGravity(true);
                    cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(20);
                    cow.snapTo(player.getX(),player.getY(),player.getZ()+2);
                    level.addFreshEntity(cow);
                    return cow.getId();
                });
                ctx.waitFor(mc -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity().getId()==targetId);
                ctx.runOnClient(mc -> {
                    swings.clear();
                    if (clickFirst) press(mc.options.keyAttack);
                    press(mc.options.keyHotbarSlots[6]);
                    if (!clickFirst) press(mc.options.keyAttack);
                });
                ctx.waitTick();
                ctx.runOnClient(mc -> {
                    if (!swings.equals(java.util.List.of(6))) throw new AssertionError(
                            "Breach swap: queued="+queued+", clickFirst="+clickFirst+", attack slots="+swings);
                });
                ctx.waitTicks(3);
                float damage=server.computeOnServer(game -> {
                    var target=(net.minecraft.world.entity.LivingEntity)game.overworld().getEntity(targetId);
                    float loss=target.getMaxHealth()-target.getHealth();
                    target.discard();
                    return loss;
                });
                int order=clickFirst ? 1 : 0;
                if (!(damage>0)) throw new AssertionError("Breach swap missed test target");
                if (!queued) vanillaDamage[order]=damage;
                else if (Math.abs(damage-vanillaDamage[order])>0.001f)
                    throw new AssertionError("Breach damage: expected="+vanillaDamage[order]+", actual="+damage);
                System.out.println("Breach swap queued="+queued+" clickFirst="+clickFirst+" damage="+damage);
            }
        }
    }

    private static void press(KeyMapping mapping) {
        InputConstants.Key key = ((KeyAccess) mapping).lockout$key();
        KeyMapping.click(key);
    }
    private static net.minecraft.client.gui.components.EditBox field(Screen menu,String label) {
        return menu.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                .map(net.minecraft.client.gui.components.EditBox.class::cast)
                .filter(b -> b.getMessage().getString().equals(label)).findFirst().orElseThrow();
    }
    private static net.minecraft.client.gui.components.Button button(Screen menu,String label) {
        return menu.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance)
                .map(net.minecraft.client.gui.components.Button.class::cast)
                .filter(b -> b.getMessage().getString().equals(label)).findFirst()
                .orElseThrow(() -> new AssertionError("Missing control: "+label));
    }
}
