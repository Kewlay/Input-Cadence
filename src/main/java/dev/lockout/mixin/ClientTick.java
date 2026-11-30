package dev.lockout.mixin;
import dev.lockout.Input;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
abstract class ClientTick {
    @Shadow protected int missTime;
    @Inject(method="handleKeybinds", at=@At("HEAD"))
    private void prepare(CallbackInfo ci) { Input.prepare(missTime); }
    @Inject(method="handleKeybinds", at=@At("RETURN"))
    private void finish(CallbackInfo ci) { Input.finish(); }
    @Inject(method="tick", at=@At("HEAD"))
    private void validate(CallbackInfo ci) { Input.active(); }
}
