package dev.lockout.mixin;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(KeyMapping.class)
public interface KeyAccess {
    @Accessor("key") InputConstants.Key lockout$key();
    @Accessor("clickCount") int lockout$count();
    @Accessor("clickCount") void lockout$count(int value);
}
