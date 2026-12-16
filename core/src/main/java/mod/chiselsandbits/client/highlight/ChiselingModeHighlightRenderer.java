package mod.chiselsandbits.client.highlight;

import java.util.Optional;

import com.communi.suggestu.scena.core.client.event.IExtractLevelRenderStateEvent;
import com.communi.suggestu.scena.core.client.event.ISubmitCustomGeometryEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import mod.chiselsandbits.api.chiseling.ChiselingOperation;
import mod.chiselsandbits.api.chiseling.IChiselingContext;
import mod.chiselsandbits.api.chiseling.IChiselingManager;
import mod.chiselsandbits.api.chiseling.ILocalChiselingContextCache;
import mod.chiselsandbits.api.chiseling.mode.IChiselMode;
import mod.chiselsandbits.api.client.highlight.IItemBasedHighlightRenderer;
import mod.chiselsandbits.api.client.render.preview.chiseling.IChiselContextPreviewRenderer;
import mod.chiselsandbits.api.item.bit.IBitItem;
import mod.chiselsandbits.api.item.chisel.IChiselingItem;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.client.chiseling.preview.render.ChiselContextPreviewRendererRegistry;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ChiselingModeHighlightRenderer implements IItemBasedHighlightRenderer {
	private static final Identifier CHISELING_PREVIEW_STATE = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "chiseling_preview_state");
	private static final Identifier BIT_PLACEMENT_PREVIEW_STATE = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "bit_placement_preview_state");

	private interface IChiselingAction {
		void applyAction(
				IChiselMode mode,
				Player playerEntity,
				IChiselingContext context
		);
	}

	@Nullable
	private IChiselingContext createChiselingContextFor(
			Player playerEntity,
			ItemStack itemStack,
			ChiselingOperation operation,
			IChiselingAction action
	) {
		if (itemStack.isEmpty() || !(itemStack.getItem() instanceof IChiselingItem chiselingItem)) {
			return null;
		}

		final IChiselMode chiselMode = chiselingItem.getMode(itemStack);

		final Optional<IChiselingContext> potentiallyExistingContext =
				IChiselingManager.getInstance().get(playerEntity, chiselMode, operation);

		if (potentiallyExistingContext.isPresent() && potentiallyExistingContext.get().getMode() == chiselMode) {
			final IChiselingContext context = potentiallyExistingContext.get();

			if (context.getMutator().isPresent()) {
				return context;
			}

			final IChiselingContext currentContextSnapshot = context.createSnapshot();
			action.applyAction(chiselMode, playerEntity, currentContextSnapshot);

			return currentContextSnapshot;
		}

		final Optional<IChiselingContext> localCachedContext = ILocalChiselingContextCache
				.getInstance()
				.get(operation);

		if (localCachedContext.isPresent()) {
			final IChiselingContext context = localCachedContext.get();

			if (context.getMode() == chiselMode && context.getMode().isStillValid(playerEntity, context, operation)) {
				return context;
			}

			ILocalChiselingContextCache.getInstance().clear(operation);
		}

		final IChiselingContext context = IChiselingManager.getInstance().create(
				playerEntity,
				chiselMode,
				operation,
				true,
				itemStack);

		action.applyAction(chiselMode, playerEntity, context);

		//Store it in the local cache.
		if (!context.isComplete() && context.getMutator().isPresent()) {
			ILocalChiselingContextCache.getInstance().set(operation, context);
		}

		return context;
	}

	@Override
	public boolean shouldDrawDefaultHighlight(Player playerEntity, ItemStack itemStack) {
		final IChiselingContext context = createChiselingContextFor(
				playerEntity,
				itemStack,
				ChiselingOperation.CHISELING,
				IChiselMode::onLeftClickBy
		);

		if (context == null || context.getMutator().isEmpty()) {
			if (itemStack.getItem() instanceof IBitItem) {
				final IChiselingContext rightClickContext = createChiselingContextFor(
						playerEntity,
						itemStack,
						ChiselingOperation.PLACING,
						IChiselMode::onRightClickBy
				);

				if (rightClickContext == null) {
					return true;
				}

				return rightClickContext.getMutator().isEmpty();
			}

			return true;
		}

		return context.getMutator().isEmpty();
	}

	@Override
	public void extractState(LevelRenderState levelRenderState, ClientLevel clientLevel, Camera camera, DeltaTracker deltaTracker, IExtractLevelRenderStateEvent.IRenderStateStore store) {
		final IChiselContextPreviewRenderer<?> renderer = ChiselContextPreviewRendererRegistry.getInstance().getCurrent();
		final ItemStack heldChiselingItemStack = ItemBasedHighlightRendererRegistry.getItemWithCustomHighlightsFromHandsFor(Minecraft.getInstance().player);

		if (heldChiselingItemStack.isEmpty()) {
			return;
		}

		if (heldChiselingItemStack.getItem() instanceof IChiselingItem) {
			final IChiselingContext chiselingContext = createChiselingContextFor(
					Minecraft.getInstance().player,
					heldChiselingItemStack,
					ChiselingOperation.CHISELING,
					IChiselMode::onLeftClickBy
			);

			if (chiselingContext != null && chiselingContext.getMutator().isPresent() && chiselingContext.getError().isEmpty()) {
				final Object state = renderer.extractState(
						chiselingContext,
						levelRenderState,
						clientLevel,
						camera,
						deltaTracker
				);

				store.write(CHISELING_PREVIEW_STATE, state);
			}
		}

		if (heldChiselingItemStack.getItem() instanceof IBitItem) {
			final IChiselingContext chiselingContext = createChiselingContextFor(
					Minecraft.getInstance().player,
					heldChiselingItemStack,
					ChiselingOperation.PLACING,
					IChiselMode::onRightClickBy
			);

			if (chiselingContext != null && chiselingContext.getMutator().isPresent() && chiselingContext.getError().isEmpty()) {
				final Object state = renderer.extractState(
						chiselingContext,
						levelRenderState,
						clientLevel,
						camera,
						deltaTracker
				);

				store.write(BIT_PLACEMENT_PREVIEW_STATE, state);
			}
		}
	}

	@Override
	public void submitHighlightGeometry(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, LevelRenderState levelRenderState, ISubmitCustomGeometryEvent.IRenderStateStore store) {
		final IChiselContextPreviewRenderer<?> renderer = ChiselContextPreviewRendererRegistry.getInstance().getCurrent();

		submitHighlightGeometryForState(
				submitNodeCollector,
				poseStack,
				levelRenderState,
				store,
				renderer,
				store.read(CHISELING_PREVIEW_STATE)
		);

		submitHighlightGeometryForState(
				submitNodeCollector,
				poseStack,
				levelRenderState,
				store,
				renderer,
				store.read(BIT_PLACEMENT_PREVIEW_STATE)
		);
	}

	private <T> void submitHighlightGeometryForState(
			SubmitNodeCollector submitNodeCollector,
			PoseStack poseStack,
			LevelRenderState levelRenderState,
			ISubmitCustomGeometryEvent.IRenderStateStore store,
			IChiselContextPreviewRenderer<T> renderer,
			@Nullable T renderState
	) {
		if (renderState == null) {
			return;
		}

		renderer.submit(
				renderState,
				submitNodeCollector,
				poseStack,
				levelRenderState,
				store
		);
	}
}
