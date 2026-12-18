package site.siredvin.yars.mixins;

import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import site.siredvin.yars.common.block.AutomaticRewardBoxBlockEntity;
import site.siredvin.yars.forge.AutomaticRewardBoxHandler;

@Mixin(BaseContainerBlockEntity.class)
abstract class AutomaticRewardBoxItemHandlerMixin {
    @Inject(
            method = "createUnSidedHandler()Lnet/minecraftforge/items/IItemHandler;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private void yars$createAutomaticRewardBoxHandler(CallbackInfoReturnable<IItemHandler> callback) {
        if ((Object) this instanceof AutomaticRewardBoxBlockEntity box) {
            callback.setReturnValue(new AutomaticRewardBoxHandler(box));
        }
    }
}
