package mod.chiselsandbits.fabric.mixin.client;

import mod.chiselsandbits.client.access.ItemStackRenderStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.renderer.item.ItemStackRenderState;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateMixin extends ItemStackRenderStateAccess {
	@Override
	@Accessor("layers")
	ItemStackRenderState.LayerRenderState[] getLayers();
}
