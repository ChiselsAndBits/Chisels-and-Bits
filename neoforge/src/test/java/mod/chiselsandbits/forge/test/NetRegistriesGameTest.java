package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Arrays;

import io.netty.buffer.Unpooled;
import mod.chiselsandbits.item.multistate.SingleBlockMultiStateItemStack;
import mod.chiselsandbits.network.packets.AddMultiStateItemStackToClipboardPacket;
import mod.chiselsandbits.network.packets.ClearBagGuiPacket;
import mod.chiselsandbits.network.packets.ModPacket;
import mod.chiselsandbits.network.packets.NeighborBlockUpdatedPacket;
import mod.chiselsandbits.registrars.ModBlocks;
import mod.chiselsandbits.registrars.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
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
 * FUNCTIONS.register("net_add_multi_state_item_stack_to_clipboard", () -> NetRegistriesGameTest::addMultiStateItemStackToClipboardPacketRoundTripsSnapshot);
 * registerScene(event, environment, "net_clear_bag_gui");
 * registerScene(event, environment, "net_neighbor_block_updated");
 * registerScene(event, environment, "net_add_multi_state_item_stack_to_clipboard");
 * </pre>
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
}
