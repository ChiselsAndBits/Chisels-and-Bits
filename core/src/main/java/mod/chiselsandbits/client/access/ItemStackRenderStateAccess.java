package mod.chiselsandbits.client.access;

import net.minecraft.client.renderer.item.ItemStackRenderState;

public interface ItemStackRenderStateAccess {
	ItemStackRenderState.LayerRenderState[] getLayers();
}
