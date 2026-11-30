package dev.lockout.checks.mixin;
import dev.lockout.checks.ClientCheck;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Minecraft.class)
abstract class ObserveAttack {
    @Inject(method="startAttack", at=@At("HEAD"))
    private void observe(CallbackInfoReturnable<Boolean> ci) {
        ClientCheck.swings.add(Minecraft.getInstance().player.getInventory().getSelectedSlot());
    }
}
