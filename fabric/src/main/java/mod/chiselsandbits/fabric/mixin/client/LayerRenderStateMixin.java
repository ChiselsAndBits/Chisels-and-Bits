package mod.chiselsandbits.fabric.mixin.client;

import mod.chiselsandbits.client.access.LayerRenderStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface LayerRenderStateMixin extends LayerRenderStateAccess {
	@Override
	@Accessor("quads")
	ItemQuads getQuads();
}
