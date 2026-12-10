package ru.vedamirs.exfa.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.vedamirs.exfa.NoclipState;

@Mixin(Entity.class)
public class NoclipMixin {
    @Inject(method = "move", at = @At("HEAD"))
    private void exfaNoclip(MoverType type, Vec3 movement, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player && NoclipState.shouldPass(player)) {
            player.noPhysics = true;
        }
    }
}
