package mod.chiselsandbits.slots;

import mod.chiselsandbits.api.item.pattern.IPatternItem;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class PatternSlot extends Slot {
	public PatternSlot(
			final Container inventoryIn,
			final int index,
			final int xPosition,
			final int yPosition,
			final Slot.Section section) {
		super(inventoryIn, index, xPosition, yPosition, section);
	}

	@Override
	public boolean mayPlace(final ItemStack itemStack) {
		return itemStack.getItem() instanceof IPatternItem;
	}
}
