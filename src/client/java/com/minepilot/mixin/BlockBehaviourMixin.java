package com.minepilot.mixin;

import com.minepilot.xray.Xray;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourMixin {
	@Inject(
		method = "getRenderShape(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/RenderShape;",
		at = @At("HEAD"),
		cancellable = true,
		require = 0
	)
	private void minepilot$xrayShape(BlockState state, CallbackInfoReturnable<RenderShape> cir) {
		if (Xray.hide(state)) {
			cir.setReturnValue(RenderShape.INVISIBLE);
		}
	}

	@Inject(
		method = "skipRendering(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
		at = @At("HEAD"),
		cancellable = true,
		require = 0
	)
	private void minepilot$xraySkip(BlockState state, BlockState neighbor, Direction dir, CallbackInfoReturnable<Boolean> cir) {
		if (Xray.hide(state) || Xray.hide(neighbor)) {
			cir.setReturnValue(false);
		}
	}
}
