package com.minepilot.mixin;

import com.minepilot.xray.Xray;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
	@Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true, require = 0)
	private void minepilot$xrayShape(CallbackInfoReturnable<RenderShape> cir) {
		if (Xray.hide((BlockState) (Object) this)) {
			cir.setReturnValue(RenderShape.INVISIBLE);
		}
	}

	@Inject(method = "canOcclude", at = @At("HEAD"), cancellable = true, require = 0)
	private void minepilot$xrayOcclude(CallbackInfoReturnable<Boolean> cir) {
		if (Xray.hide((BlockState) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
