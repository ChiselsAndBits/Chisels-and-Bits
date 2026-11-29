package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import io.netty.buffer.Unpooled;
import mod.chiselsandbits.api.change.changes.IChange;
import mod.chiselsandbits.api.change.changes.IllegalChangeAttempt;
import mod.chiselsandbits.api.modification.operation.IModificationOperation;
import mod.chiselsandbits.api.multistate.snapshot.IMultiStateSnapshot;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.change.changes.BitChange;
import mod.chiselsandbits.item.multistate.SingleBlockMultiStateItemStack;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.network.packets.AddMultiStateItemStackToClipboardPacket;
import mod.chiselsandbits.network.packets.BagGuiStackPacket;
import mod.chiselsandbits.network.packets.ChangeTrackerUpdatedPacket;
import mod.chiselsandbits.network.packets.ClearBagGuiPacket;
import mod.chiselsandbits.network.packets.GivePlayerPatternCommandPacket;
import mod.chiselsandbits.network.packets.ModPacket;
import mod.chiselsandbits.network.packets.ModificationRecipesUpdated;
import mod.chiselsandbits.network.packets.NeighborBlockUpdatedPacket;
import mod.chiselsandbits.network.packets.UpdateBlockEntityPacket;
import mod.chiselsandbits.recipe.modificationtable.ModificationTableRecipe;
import mod.chiselsandbits.registrars.ModBlocks;
import mod.chiselsandbits.registrars.ModChangeTypes;
import mod.chiselsandbits.registrars.ModItems;
import mod.chiselsandbits.registrars.ModModificationOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.redstone.Orientation;

/**
 * Codec round-trip tests for the registry-backed C&B packets. Unlike {@code NetworkPacketCodecRoundTripTest} — which
 * drives packet types that never touch a registry map on a plain JVM with {@code RegistryAccess#EMPTY} — these three
 * serialize through {@code Registries.BLOCK}, the item registry and bit-storage components, so they need the booted
 * registries the test world supplies via {@code GameTestHelper#getLevel().registryAccess()}. Each packet is driven
 * directly through {@code writePayload}/{@code readPayload}: none of them declares a {@code streamCodec()}.
 *
 * <p>Registration in {@code GameTestMod} (do not edit that file):
 * <pre>
 * FUNCTIONS.register("net_clear_bag_gui", () -> NetRegistriesGameTest::clearBagGuiPacketRoundTripsItemStack);
 * FUNCTIONS.register("net_neighbor_block_updated", () -> NetRegistriesGameTest::neighborBlockUpdatedPacketRoundTripsFields);
 * FUNCTIONS.register("net_add_multi_state_clipboard", () -> NetRegistriesGameTest::addMultiStateItemStackToClipboardPacketRoundTripsSnapshot);
 * FUNCTIONS.register("net_bag_gui_stack", () -> NetRegistriesGameTest::bagGuiStackPacketRoundTripsIndexAndCount);
 * FUNCTIONS.register("net_change_tracker_updated", () -> NetRegistriesGameTest::changeTrackerUpdatedPacketRoundTripsBitChanges);
 * FUNCTIONS.register("net_give_player_pattern", () -> NetRegistriesGameTest::givePlayerPatternPacketRoundTripsSnapshot);
 * FUNCTIONS.register("net_modification_recipes_updated", () -> NetRegistriesGameTest::modificationRecipesPacketRoundTripsOperations);
 * FUNCTIONS.register("net_update_block_entity", () -> NetRegistriesGameTest::updateBlockEntityPacketRoundTripsBlockPosAndLayout);
 * </pre>
 *
 * <p>Each key is also registered as a scene, in the same order as the functions.
 */
final class NetRegistriesGameTest {
	private NetRegistriesGameTest() {
		throw new IllegalStateException("Can not instantiate an instance of: NetRegistriesGameTest. This is a utility class");
	}

	static void clearBagGuiPacketRoundTripsItemStack(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();

		final ItemStack stack = new ItemStack(ModItems.ITEM_BLOCK_BIT.get(), 1);
		final byte[] original = write(reg, new ClearBagGuiPacket(stack));
		final ClearBagGuiPacket decoded = new ClearBagGuiPacket(buf(reg, original));
		assertRoundTrip(original, decoded, reg);

		assertStacksEqual(stack, readStack(reg, original), "the carried item stack must survive the round trip");

		stack.setCount(64);
		assertFieldChanged(original, write(reg, new ClearBagGuiPacket(stack)));

		helper.succeed();
	}

	static void neighborBlockUpdatedPacketRoundTripsFields(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();
		final BlockPos pos = new BlockPos(1, 2, 3);
		final Orientation orientation = Orientation.fromIndex(0);

		final byte[] stone = write(reg, new NeighborBlockUpdatedPacket(pos, Blocks.STONE, orientation));
		final NeighborBlockUpdatedPacket decodedStone = new NeighborBlockUpdatedPacket(buf(reg, stone));
		assertRoundTrip(stone, decodedStone, reg);

		final Block chiseledBlock = ModBlocks.CHISELED_BLOCK.get().defaultBlockState().getBlock();
		final byte[] chiseled = write(reg, new NeighborBlockUpdatedPacket(pos, chiseledBlock, orientation));
		final NeighborBlockUpdatedPacket decodedChiseled = new NeighborBlockUpdatedPacket(buf(reg, chiseled));
		assertRoundTrip(chiseled, decodedChiseled, reg);

		assertFieldChanged(stone, write(reg, new NeighborBlockUpdatedPacket(pos, Blocks.DIRT, orientation)));
		assertFieldChanged(stone, write(reg, new NeighborBlockUpdatedPacket(pos, Blocks.STONE, null)));

		helper.succeed();
	}

	static void addMultiStateItemStackToClipboardPacketRoundTripsSnapshot(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();

		final ItemStack payload = BitFixtures.full(BitFixtures.stone()).toItemStack().toBlockStack();
		final byte[] original = write(reg, new AddMultiStateItemStackToClipboardPacket(payload));
		final AddMultiStateItemStackToClipboardPacket decoded = new AddMultiStateItemStackToClipboardPacket(buf(reg, original));
		assertRoundTrip(original, decoded, reg);

		assertEquals(
				BitFixtures.occupied(BitFixtures.full(BitFixtures.stone())),
				BitFixtures.occupied(new SingleBlockMultiStateItemStack(readStack(reg, original)).createSnapshot()),
				"the occupied bit set must survive the round trip");

		final ItemStack mutated = BitFixtures.border().toItemStack().toBlockStack();
		assertFieldChanged(original, write(reg, new AddMultiStateItemStackToClipboardPacket(mutated)));

		helper.succeed();
	}

	/** The bag GUI encodes the slot index, a count-normalized stack and the real bit count as separate sections. */
	static void bagGuiStackPacketRoundTripsIndexAndCount(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();

		final ItemStack bitStack = new ItemStack(ModItems.ITEM_BLOCK_BIT.get(), 100);
		final byte[] original = write(reg, new BagGuiStackPacket(5, bitStack));

		final BagGuiStackPacket decoded = new BagGuiStackPacket(buf(reg, original));
		assertRoundTrip(original, decoded, reg);

		final RegistryFriendlyByteBuf reader = buf(reg, original);
		assertEquals(5, reader.readInt(), "the slot index must survive the round trip");
		assertStacksEqual(
				networkStack(bitStack),
				ItemStack.OPTIONAL_STREAM_CODEC.decode(reader),
				"the stack section must survive the round trip"
		);
		assertEquals(100, reader.readVarInt(), "the full bit count must survive as a varint");

		assertFieldChanged(original, write(reg, new BagGuiStackPacket(6, bitStack)));
		assertFieldChanged(original, write(reg, new BagGuiStackPacket(5, new ItemStack(ModItems.ITEM_BLOCK_BIT.get(), 101))));

		helper.succeed();
	}

	/** The change tracker ships an ordered deque of bit changes; the decoded change must apply to a real block. */
	static void changeTrackerUpdatedPacketRoundTripsBitChanges(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();

		final BlockPos pos = new BlockPos(1, 2, 3);
		final BlockPos absolute = helper.absolutePos(pos);
		Levels.placeChiseled(helper, pos, BitFixtures.empty());

		final byte[] original = write(reg, new ChangeTrackerUpdatedPacket(
				changes(absolute, BitFixtures.empty(), BitFixtures.full(BitFixtures.stone()))
		));

		final ChangeTrackerUpdatedPacket decoded = new ChangeTrackerUpdatedPacket(buf(reg, original));
		assertRoundTrip(original, decoded, reg);

		final RegistryFriendlyByteBuf reader = buf(reg, original);
		assertEquals(1, reader.readVarInt(), "the change count must survive the round trip");

		final BitChange change = (BitChange) IChange.STREAM_CODEC.decode(reader);
		assertEquals(ModChangeTypes.BIT.get(), change.getType(), "the change type must survive the round trip");

		final ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.CREATIVE);

		try {
			change.redo(player);
			assertEquals(
					Blocks.STONE,
					helper.getBlockState(pos).getBlock(),
					"the decoded after snapshot must turn the block into full stone"
			);

			change.undo(player);
			assertEquals(
					Blocks.AIR,
					helper.getBlockState(pos).getBlock(),
					"the decoded before snapshot must clear the block"
			);
		} catch (final IllegalChangeAttempt e) {
			helper.fail("the decoded change must be applicable to a real block, got " + e);
		}

		assertFieldChanged(original, write(reg, new ChangeTrackerUpdatedPacket(
				changes(helper.absolutePos(new BlockPos(1, 2, 4)), BitFixtures.empty(), BitFixtures.full(BitFixtures.stone()))
		)));

		helper.succeed();
	}

	/** The pattern command carries a full snapshot, which the client turns into a pattern item stack. */
	static void givePlayerPatternPacketRoundTripsSnapshot(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();

		final SimpleSnapshot pattern = BitFixtures.empty();
		BitFixtures.set(pattern, 3, 4, 5, BitFixtures.stone());

		final byte[] original = write(reg, new GivePlayerPatternCommandPacket(pattern));
		final GivePlayerPatternCommandPacket decoded = new GivePlayerPatternCommandPacket(buf(reg, original));
		assertRoundTrip(original, decoded, reg);

		assertEquals(
				BitFixtures.occupied(pattern),
				BitFixtures.occupied(IMultiStateSnapshot.STREAM_CODEC.decode(buf(reg, original))),
				"the pattern snapshot must survive the round trip"
		);

		final SimpleSnapshot mutated = BitFixtures.empty();
		BitFixtures.set(mutated, 3, 4, 6, BitFixtures.stone());
		assertFieldChanged(original, write(reg, new GivePlayerPatternCommandPacket(mutated)));

		helper.succeed();
	}

	/** Modification table recipes serialize as keyed holders whose payload is the registered operation. */
	static void modificationRecipesPacketRoundTripsOperations(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();

		final RecipeHolder<ModificationTableRecipe> rotateX = recipe(
				"rotate_around_x",
				ModModificationOperation.ROTATE_AROUND_X.get()
		);
		final RecipeHolder<ModificationTableRecipe> mirrorY = recipe(
				"mirror_over_y",
				ModModificationOperation.MIRROR_OVER_Y.get()
		);

		final byte[] original = write(reg, new ModificationRecipesUpdated(List.of(rotateX, mirrorY)));
		final ModificationRecipesUpdated decoded = new ModificationRecipesUpdated(buf(reg, original));
		assertRoundTrip(original, decoded, reg);

		final RegistryFriendlyByteBuf reader = buf(reg, original);
		assertEquals(2, reader.readVarInt(), "the recipe count must survive the round trip");

		final RecipeHolder<ModificationTableRecipe> first =
				(RecipeHolder<ModificationTableRecipe>) RecipeHolder.STREAM_CODEC.decode(reader);
		assertEquals(rotateX.id(), first.id(), "the first recipe key must survive the round trip");
		assertEquals(rotateX.value().operation(), first.value().operation(), "the first operation must survive");

		final RecipeHolder<ModificationTableRecipe> second =
				(RecipeHolder<ModificationTableRecipe>) RecipeHolder.STREAM_CODEC.decode(reader);
		assertEquals(mirrorY.id(), second.id(), "the second recipe key must survive the round trip");
		assertEquals(mirrorY.value().operation(), second.value().operation(), "the second operation must survive");

		assertFieldChanged(original, write(reg, new ModificationRecipesUpdated(List.of(rotateX))));
		assertFieldChanged(original, write(reg, new ModificationRecipesUpdated(List.of(
				recipe("mirror_over_y", ModModificationOperation.MIRROR_OVER_X.get())
		))));

		helper.succeed();
	}

	/** The block entity update packet ships a position plus the encoded chiseled payload, so layout must be visible. */
	static void updateBlockEntityPacketRoundTripsBlockPosAndLayout(GameTestHelper helper) {
		final RegistryAccess reg = helper.getLevel().registryAccess();

		final BlockPos pos = new BlockPos(1, 2, 3);
		final ChiseledBlockEntity entity = Levels.placeChiseled(helper, pos, BitFixtures.single());

		final byte[] original = write(reg, new UpdateBlockEntityPacket(entity));
		final UpdateBlockEntityPacket decoded = new UpdateBlockEntityPacket(buf(reg, original));
		assertRoundTrip(original, decoded, reg);

		final RegistryFriendlyByteBuf reader = buf(reg, original);
		assertEquals(helper.absolutePos(pos), reader.readBlockPos(), "the block position must survive the round trip");

		final ChiseledBlockEntity.Payload payload = ChiseledBlockEntity.Payload.STREAM_CODEC.decode(
				new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(reader.readByteArray()), reg)
		);
		assertEquals(
				Map.of(BitFixtures.stone(), 1, BitFixtures.air(), 4095),
				payload.storage().count(),
				"the bit counts must survive the round trip"
		);

		assertFieldChanged(original, write(reg, new UpdateBlockEntityPacket(
				Levels.placeChiseled(helper, new BlockPos(5, 6, 7), BitFixtures.empty())
		)));

		helper.succeed();
	}

	private static byte[] write(final RegistryAccess reg, final ModPacket packet) {
		final RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), reg);
		packet.writePayload(buffer);
		return Arrays.copyOf(buffer.array(), buffer.readableBytes());
	}

	private static RegistryFriendlyByteBuf buf(final RegistryAccess reg, final byte[] bytes) {
		return new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), reg);
	}

	private static ItemStack readStack(final RegistryAccess reg, final byte[] bytes) {
		return ItemStack.OPTIONAL_STREAM_CODEC.decode(buf(reg, bytes));
	}

	private static void assertRoundTrip(final byte[] original, final ModPacket decoded, final RegistryAccess reg) {
		assertArrayEquals(original, write(reg, decoded), "re-encoding a decoded packet must reproduce the original bytes");
	}

	private static void assertFieldChanged(final byte[] original, final byte[] mutated) {
		assertNotEquals(original, mutated, "a changed field must change the serialized form");
	}

	private static void assertStacksEqual(final ItemStack expected, final ItemStack actual, final String message) {
		assertEquals(expected.getItem(), actual.getItem(), message + " [item: expected " + expected.getItem() + " got " + actual.getItem() + "]");
		assertEquals(expected.getCount(), actual.getCount(), message + " [count: expected " + expected.getCount() + " got " + actual.getCount() + "]");
		assertEquals(expected.getComponents(), actual.getComponents(), message + " [components: expected " + expected.getComponents() + " got " + actual.getComponents() + "]");
	}

	private static ItemStack networkStack(final ItemStack stack) {
		final ItemStack normalized = stack.copy();
		normalized.setCount(1);
		return normalized;
	}

	private static Deque<IChange> changes(
			final BlockPos pos,
			final IMultiStateSnapshot before,
			final IMultiStateSnapshot after
	) {
		final ArrayDeque<IChange> changes = new ArrayDeque<>();
		changes.add(new BitChange(pos, before, after));
		return changes;
	}

	private static RecipeHolder<ModificationTableRecipe> recipe(final String name, final IModificationOperation operation) {
		return new RecipeHolder<>(
				ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)),
				new ModificationTableRecipe(operation)
		);
	}
}
