package dev.lockout;
import com.mojang.blaze3d.platform.InputConstants;
import dev.lockout.mixin.KeyAccess;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class Input {
    private static InputQueue queue = new InputQueue();
    private static InputQueue fresh = new InputQueue();
    private static boolean vanillaPass;
    private static LocalPlayer owner;
    private static Object world;
    private static int remainingGap;
    private static final java.util.Set<InputConstants.Key> heldSlots = new java.util.HashSet<>();
    public static void release(InputConstants.Key key) { heldSlots.remove(key); }
    public static void clear() { queue.clear(); fresh.clear(); vanillaPass=false; heldSlots.clear(); remainingGap = 0; owner = null; world = null; }
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.gameMode == null || mc.level == null || !Settings.ENABLED.on() ||
            !(mc.hasSingleplayerServer() ? Settings.SOLO : Settings.ONLINE).on() ||
            !Port.inGame(mc) || !mc.isWindowActive() || !mc.player.isAlive() || mc.player.isSpectator()) {
            if (owner != null) clear();
            return false;
        }
        if (owner != mc.player || world != mc.level) {
            clear();
            owner = mc.player;
            world = mc.level;
        }
        return true;
    }
    private static boolean matches(KeyMapping binding, InputConstants.Key key) {
        return ((KeyAccess) binding).lockout$key().equals(key);
    }
    public static void capture(InputConstants.Key key) {
        if (!active()) return;
        var mc = Minecraft.getInstance();
        var options = mc.options;
        if (options.keyLoadHotbarActivator.isDown() || options.keySaveHotbarActivator.isDown()) return;
        if (!Settings.SPEAR.on()) {
            boolean spear = isSpear(owner.getInventory().getSelectedSlot());
            for (int i=0; !spear && i<options.keyHotbarSlots.length; i++) {
                spear=matches(options.keyHotbarSlots[i],key) && isSpear(i);
            }
            if (spear || vanillaPass) {
                // Return only this pass's presses, including a click just before the spear key.
                // Older deferred attacks belong to the item the player is leaving.
                fresh.drain(i -> restore(options.keyHotbarSlots[i]), () -> restore(options.keyAttack));
                queue.clear();
                remainingGap=0;
                vanillaPass=true;
                return;
            }
        }
        for (int i = 0; i < options.keyHotbarSlots.length; i++) {
            var slot = options.keyHotbarSlots[i];
            if (!matches(slot,key)) continue;
            if (Settings.QUEUE.on()) {
                if (slot.consumeClick() && (!slot.isDown() || heldSlots.add(key))) fresh.select(i);
            } else if (Settings.SKIP.on() && owner.getInventory().getSelectedSlot() == i) slot.consumeClick();
        }
        if (Settings.QUEUE.on() && matches(options.keyAttack, key) && options.keyAttack.consumeClick()) fresh.attack();
    }
    private static void restore(KeyMapping key) {
        KeyAccess access=(KeyAccess)key;
        access.lockout$count(access.lockout$count()+1);
    }
    private static boolean isSpear(int slot) {
        return owner.getInventory().getItem(slot).has(net.minecraft.core.component.DataComponents.PIERCING_WEAPON);
    }
    private static void select(int slot) {
        var inventory = owner.getInventory();
        if (!Settings.SKIP.on() || inventory.getSelectedSlot() != slot) inventory.setSelectedSlot(slot);
    }
    private static boolean isSwordToBreachMace(int slot) {
        var target = owner.getInventory().getItem(slot);
        if (!target.is(net.minecraft.world.item.Items.MACE) ||
                !owner.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS)) return false;
        for (var enchantment : target.getEnchantments().keySet()) {
            if (enchantment.is(net.minecraft.world.item.enchantment.Enchantments.BREACH)) return true;
        }
        return false;
    }
    public static void finish() {
        vanillaPass=false;
        if (!queue.isEmpty() && active() && Settings.QUEUE.on() && Settings.EARLY.on()) queue.finishEarly(Input::select, Input::chargeGated);
    }
    private static boolean chargeGated(int slot) {
        return owner.getInventory().getItem(slot).getOrDefault(net.minecraft.core.component.DataComponents.MINIMUM_ATTACK_CHARGE,0f)>0f;
    }
    public static void prepare(int missTime) {
        // The tick hook still clears input on world, focus, and player changes.
        if (remainingGap == 0 && queue.isEmpty() && fresh.isEmpty()) return;
        if (!active() || !Settings.QUEUE.on()) return;
        if (!Settings.SPEAR.on()) {
            if (vanillaPass || isSpear(owner.getInventory().getSelectedSlot())) {
                var options=Minecraft.getInstance().options;
                fresh.drain(i -> restore(options.keyHotbarSlots[i]), () -> restore(options.keyAttack));
                queue.clear();
                remainingGap=0;
                return;
            }
        }
        if (!fresh.isEmpty()) {
            if (queue.isEmpty()) {
                fresh.alignSingleSwap(Input::isSwordToBreachMace);
                // Reuse the empty buffer rather than copying the current pass event by event.
                InputQueue empty = queue;
                queue = fresh;
                fresh = empty;
            } else {
                fresh.drain(queue::select,queue::attack);
            }
        }
        if (remainingGap > 0) {
            remainingGap--;
            queue.finishEarly(Input::select,Input::chargeGated);
            return;
        }
        var mc = Minecraft.getInstance();
        if (Settings.SPEAR.on()) queue.alignChargeSwap(Input::select,Input::chargeGated);
        boolean attack = queue.prepare(Input::select, () -> missTime <= 0 && mc.hitResult != null && !owner.isHandsBusy() && !owner.isUsingItem()
                && !owner.cannotAttackWithItem(owner.getMainHandItem(), 0));
        if (attack) {
            remainingGap = Settings.GAP.value;
            KeyAccess binding = (KeyAccess) mc.options.keyAttack;
            binding.lockout$count(binding.lockout$count() + 1);
        }
    }
}
