package dev.lockout.mixin;
import com.mojang.blaze3d.platform.InputConstants;
import dev.lockout.Input;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
abstract class Clicks {
    @Inject(method="set(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V", at=@At("HEAD"))
    private static void trackRelease(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (!down) Input.release(key);
    }
    @Inject(method="click", at=@At("TAIL"))
    private static void capture(InputConstants.Key key, CallbackInfo ci) { Input.capture(key); }

    @Inject(method="releaseAll", at=@At("HEAD"))
    private static void reset(CallbackInfo ci) { Input.clear(); }
}
