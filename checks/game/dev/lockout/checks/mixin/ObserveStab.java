package dev.lockout.checks.mixin;
import dev.lockout.checks.ClientCheck;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MultiPlayerGameMode.class)
abstract class ObserveStab {
    @Inject(method="piercingAttack",at=@At("RETURN"))
    private void count(CallbackInfo ci) { ClientCheck.stabs++; }
}
