package mod.chiselsandbits.client.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import mod.chiselsandbits.ChiselsAndBits;
import mod.chiselsandbits.api.util.LocalStrings;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.client.icon.IconManager;
import mod.chiselsandbits.client.screens.widgets.GuiIconButton;
import mod.chiselsandbits.container.BagContainer;
import mod.chiselsandbits.item.BitBagItem;
import mod.chiselsandbits.network.packets.ClearBagGuiPacket;
import mod.chiselsandbits.network.packets.ConvertBagGuiPacket;
import mod.chiselsandbits.network.packets.SortBagGuiPacket;
import mod.chiselsandbits.network.packets.UpdateBagModesPacket;
import mod.chiselsandbits.registrars.ModItems;
import mod.chiselsandbits.slots.BitSlot;
import org.jspecify.annotations.NonNull;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BitBagScreen extends AbstractContainerScreen<BagContainer> {
	private static final Identifier BAG_GUI_TEXTURE = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/container/bitbag.png");

	boolean requireConfirm = true;
	boolean dontThrow = false;
	private GuiIconButton trashBtn;
	private GuiIconButton preferedBtn;
	private GuiIconButton filteredBtn;

	public BitBagScreen(
			final BagContainer container,
			final Inventory playerInventory,
			final Component title
	) {
		super(container, playerInventory, title, 176, 240);
		inventoryLabelY = this.imageHeight - 94;
	}

	@Override
	protected void init() {
		super.init();

		trashBtn = addRenderableWidget(new GuiIconButton(leftPos - 22, topPos + 3, LocalStrings.Trash.getText(), IconManager.getInstance().getTrashIcon(),
				button -> {
					if (requireConfirm) {
						dontThrow = true;

						if (isValidBitItem()) {
							requireConfirm = false;
						}
					} else {
						requireConfirm = true;
						// server side!
						final ClearBagGuiPacket packet = new ClearBagGuiPacket(getInHandItem());
						ChiselsAndBits.getInstance().getNetworkChannel().sendToServer(packet);
						packet.execute(Objects.requireNonNull(Minecraft.getInstance().player));
					}
				}));

		addRenderableWidget(new GuiIconButton(leftPos - 22, topPos + 25, LocalStrings.Sort.getText(), IconManager.getInstance().getSortIcon(),
				_ -> {
					final SortBagGuiPacket packet = new SortBagGuiPacket();
					ChiselsAndBits.getInstance().getNetworkChannel().sendToServer(packet);
					packet.execute(Objects.requireNonNull(Minecraft.getInstance().player));
				},

				Tooltip.create(LocalStrings.Sort.getText())));

		addRenderableWidget(new GuiIconButton(leftPos - 22, topPos + 47, LocalStrings.Convert.getText(), IconManager.getInstance().getPlaceIcon(),
				_ -> {
					final ConvertBagGuiPacket packet = new ConvertBagGuiPacket();
					ChiselsAndBits.getInstance().getNetworkChannel().sendToServer(packet);
					packet.execute(Objects.requireNonNull(Minecraft.getInstance().player));
				},

				Tooltip.create(LocalStrings.Convert.getText())
		));

		preferedBtn = addRenderableWidget(new GuiIconButton(leftPos - 22, topPos + 89, LocalStrings.NonPreferredPickup.getText(), IconManager.getInstance().getBagPicksUpSecondIcon(),
				button -> {
					final UpdateBagModesPacket packet = new UpdateBagModesPacket(
							isCurrentlyFiltered(), !isCurrentlyPreferred()
					);
					ChiselsAndBits.getInstance().getNetworkChannel().sendToServer(packet);
					packet.execute(Objects.requireNonNull(Minecraft.getInstance().player));
					updatePreferredButtonTooltip();
				},

				Tooltip.create(LocalStrings.NonPreferredPickup.getText())) {
					@Override
					protected TextureAtlasSprite getDefaultIcon() {
						if (isCurrentlyPreferred()) {
							return IconManager.getInstance().getBagPicksUpFirstIcon();
						}

						return IconManager.getInstance().getBagPicksUpSecondIcon();
					}
		});

		filteredBtn = addRenderableWidget(new GuiIconButton(leftPos - 22, topPos + 111, LocalStrings.NonFilteredPickup.getText(), IconManager.getInstance().getNormalBagModeIcon(),
				button -> {
					final UpdateBagModesPacket packet = new UpdateBagModesPacket(
							!isCurrentlyFiltered(), isCurrentlyPreferred()
					);
					ChiselsAndBits.getInstance().getNetworkChannel().sendToServer(packet);
					packet.execute(Objects.requireNonNull(Minecraft.getInstance().player));
					updateFilteredButtonTooltip();
				},

				Tooltip.create(LocalStrings.FilteredPickup.getText())) {
					@Override
					protected TextureAtlasSprite getDefaultIcon() {
						if (isCurrentlyFiltered()) {
							return IconManager.getInstance().getFilterBagModeIcon();
						}

						return IconManager.getInstance().getNormalBagModeIcon();
					}
		});

		updateFilteredButtonTooltip();
		updatePreferredButtonTooltip();
	}

	private BagContainer getBagContainer() {
		return menu;
	}

	private void updatePreferredButtonTooltip() {
		final LocalStrings newTooltip = isCurrentlyPreferred()
				? LocalStrings.PreferredPickup : LocalStrings.NonPreferredPickup;

		preferedBtn.setTooltip(Tooltip.create(newTooltip.getText(
				Minecraft.getInstance().options.keyAttack.getTranslatedKeyMessage()
		)));
	}

	private void updateFilteredButtonTooltip() {
		final LocalStrings newTooltip = isCurrentlyFiltered()
				? LocalStrings.FilteredPickup : LocalStrings.NonFilteredPickup;

		filteredBtn.setTooltip(Tooltip.create(newTooltip.getText(
				Minecraft.getInstance().options.keyAttack.getTranslatedKeyMessage()
		)));
	}

	@Override
	protected boolean hasClickedOutside(final double x, final double y) {
		final boolean doThrow = !dontThrow;

		if (requireConfirm && dontThrow) {
			dontThrow = false;
		}

		return doThrow && super.hasClickedOutside(x, y);
	}

	@Override
	public void extractRenderState(final @NonNull GuiGraphicsExtractor graphics) {
		final int mouseX = graphics.mouseX();
		final int mouseY = graphics.mouseY();

		if (trashBtn.isMouseOver(mouseX, mouseY)) {
			if (isValidBitItem()) {
				final Component msgNotConfirm =
						!getInHandItem().isEmpty() ? LocalStrings.TrashItem.getText(getInHandItem().getHoverName().getString()) : LocalStrings.Trash.getText();
				final Component msgConfirm =
						!getInHandItem().isEmpty() ? LocalStrings.ReallyTrashItem.getText(getInHandItem().getHoverName().getString()) : LocalStrings.ReallyTrash.getText();

				this.trashBtn.setTooltip(Tooltip.create(requireConfirm ? msgNotConfirm : msgConfirm));
			} else {
				this.trashBtn.setTooltip(Tooltip.create(LocalStrings.TrashInvalidItem.getText(getInHandItem().getHoverName().getString())));
			}
		} else {
			requireConfirm = true;
		}

		super.extractRenderState(graphics);
	}

	@Override
	protected void updateSlotWidgets() {
		final List<SlotWidget> slotWidgets = new ArrayList<>();

		for (final Slot slot : menu.slots) {
			if (slot instanceof BitSlot bitSlot) {
				slotWidgets.add(new BitSlotWidget(bitSlot, minecraft, imageWidth, leftPos, topPos));
			} else {
				slotWidgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, SlotWidget.defaultTooltip(minecraft)));
			}
		}

		setSlotWidgets(slotWidgets);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics) {
		graphics.blit(
				GuiPipeline.TEXTURED,
				BAG_GUI_TEXTURE,
				this.leftPos,
				this.topPos,
				0.0F,
				0.0F,
				this.imageWidth,
				this.imageHeight,
				256,
				256
		);
	}

	private ItemStack getInHandItem() {
		return getBagContainer().getCarried();
	}

	private boolean isValidBitItem() {
		return getInHandItem().isEmpty() || getInHandItem().getItem() == ModItems.ITEM_BLOCK_BIT.get();
	}

	private boolean isCurrentlyPreferred() {
		return getBagContainer().getBagStack().getItem() instanceof BitBagItem bitBagItem && bitBagItem.isPreferredPickupInventory(getBagContainer().getBagStack());
	}

	private boolean isCurrentlyFiltered() {
		return getBagContainer().getBagStack().getItem() instanceof BitBagItem bitBagItem && bitBagItem.isFilteredPickupInventory(getBagContainer().getBagStack());
	}

	private class BitSlotWidget extends SlotWidget {
		private BitSlotWidget(final Slot slot, final Minecraft minecraft, final int containerWidth, final int x, final int y) {
			super(slot, minecraft, containerWidth, x, y, SlotWidget.defaultTooltip(minecraft));
		}

		@Override
		protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics) {
			final BitSlot bitSlot = (BitSlot) slot();

			final ItemStack currentContents = bitSlot.getItem();
			bitSlot.set(currentContents.copyWithCount(1));

			super.extractWidgetRenderState(graphics);

			bitSlot.set(currentContents);

			if (currentContents.getCount() != 0) {
				graphics.pose().pushMatrix();
				graphics.pose().translate(getX() + 1 - slot().x, getY() + 1 - slot().y);
				graphics.pose().scale(0.5f, 0.5f);

				final String countString = String.valueOf(currentContents.getCount());
				graphics.text(font,
						countString,
						(slot().x + 19 - 3) * 2 - font.width(countString),
						(slot().y + 9 + 3) * 2,
						-1,
						true);

				graphics.pose().popMatrix();
			}
		}
	}
}
