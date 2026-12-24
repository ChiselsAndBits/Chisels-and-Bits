package mod.chiselsandbits.client.clipboard;

import java.lang.reflect.Method;

import mod.chiselsandbits.api.client.clipboard.ICreativeClipboardManager;
import mod.chiselsandbits.api.config.IClientConfiguration;
import mod.chiselsandbits.api.item.multistate.IMultiStateItemStack;
import mod.chiselsandbits.registrars.ModCreativeTabs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.HolderLookup;

public final class CreativeClipboardUtils {
	private CreativeClipboardUtils() {
		throw new IllegalStateException("Can not instantiate an instance of: CreativeClipboardUtils.This is a utility class");
	}

	public static void addPickedBlock(final IMultiStateItemStack multiStateItemStack, HolderLookup.Provider provider) {
		if (IClientConfiguration.getInstance().getShouldPickedBlocksBeAddedToClipboard().get()) {
			ICreativeClipboardManager.getInstance().addEntry(multiStateItemStack, provider);
		}
	}

	public static void addBrokenBlock(final IMultiStateItemStack multiStateItemStack, HolderLookup.Provider provider) {
		if (IClientConfiguration.getInstance().getShouldBrokenBlocksBeAddedToClipboard().get()) {
			ICreativeClipboardManager.getInstance().addEntry(multiStateItemStack, provider);
		}
	}

	public static void deleteHoveredClipboardEntry(final Minecraft minecraft, final CreativeModeInventoryScreen screen) {
		if (CreativeModeInventoryScreen.selectedTab != ModCreativeTabs.CLIPBOARD.get()) {
			return;
		}

		final SlotWidget hoveredSlotWidget = getHoveredSlot(screen);

		if (hoveredSlotWidget == null) {
			return;
		}

		if (minecraft.level == null) {
			return;
		}

		if (isCreativeSlot(screen, hoveredSlotWidget)) {
			ICreativeClipboardManager.getInstance().removeEntry(hoveredSlotWidget.slot().index, minecraft.level.registryAccess());
		}
	}

	private static SlotWidget getHoveredSlot(final CreativeModeInventoryScreen screen) {
		try {
			final Method getHoveredSlot = AbstractContainerScreen.class.getDeclaredMethod("getHoveredSlot");
			getHoveredSlot.setAccessible(true);
			return (SlotWidget) getHoveredSlot.invoke(screen);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not access the hovered slot of the creative inventory screen", e);
		}
	}

	private static boolean isCreativeSlot(final CreativeModeInventoryScreen screen, final SlotWidget slotWidget) {
		try {
			final Method isCreativeSlot = CreativeModeInventoryScreen.class.getDeclaredMethod("isCreativeSlot", SlotWidget.class);
			isCreativeSlot.setAccessible(true);
			return (boolean) isCreativeSlot.invoke(screen, slotWidget);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not check whether a slot is a creative slot", e);
		}
	}

	public static void clearClipboard(final Minecraft minecraft) {
		if (CreativeModeInventoryScreen.selectedTab != ModCreativeTabs.CLIPBOARD.get()) {
			return;
		}

		if (minecraft.level == null) {
			return;
		}

		ICreativeClipboardManager.getInstance().clear(minecraft.level.registryAccess());
	}
}
