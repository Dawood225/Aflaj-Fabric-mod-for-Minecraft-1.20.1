package dev.aflaj.mixin;

import dev.aflaj.ChannelBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FarmlandBlock.class)
abstract class FarmlandMixin {
    @Inject(method="isWaterNearby",at=@At("RETURN"),cancellable=true)
    private static void aflaj$channelMoisture(WorldView world, BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && ChannelBlock.irrigates(world,pos)) result.setReturnValue(true);
    }
}
