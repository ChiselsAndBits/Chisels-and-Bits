package mod.chiselsandbits.slots;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ReadonlySlot extends Slot {
	public ReadonlySlot(
			final Container inventoryIn,
			final int index,
			final int xPosition,
			final int yPosition,
			final Slot.Section section) {
		super(inventoryIn, index, xPosition, yPosition, section);
	}

	@Override
	public boolean mayPlace(
			final ItemStack stack) {
		return false;
	}

	@Override
	public boolean mayPickup(
			final Player playerIn) {
		return false;
	}
}
