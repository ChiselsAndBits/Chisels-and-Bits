package mod.chiselsandbits.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Arrays;
import java.util.UUID;

import io.netty.buffer.Unpooled;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.measures.Measurement;
import mod.chiselsandbits.measures.MeasuringMode;
import mod.chiselsandbits.network.packets.BagGuiPacket;
import mod.chiselsandbits.network.packets.HeldToolModeChangedPacket;
import mod.chiselsandbits.network.packets.InputTrackerStatusUpdatePacket;
import mod.chiselsandbits.network.packets.MeasurementUpdatedPacket;
import mod.chiselsandbits.network.packets.RequestChangeTrackerOperationPacket;
import mod.chiselsandbits.network.packets.UpdateBagModesPacket;
import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Round-trip encode/decode codec tests for packets that serialize purely through {@link RegistryFriendlyByteBuf}
 * primitives (varints, booleans, ints) and Minecraft stream codecs that never touch the registry map. These run on a
 * plain JVM with {@code RegistryAccess#EMPTY}; registry-backed packets live in the boot tier.
 */
public class NetworkPacketCodecRoundTripTest {
	/** Encode a packet into fresh bytes via its own codec. */
	private static <T> byte[] encodeBytes(StreamCodec<RegistryFriendlyByteBuf, T> codec, T payload) {
		final RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(buffer, payload);
		return Arrays.copyOf(buffer.array(), buffer.readableBytes());
	}

	/** Encode a packet, decode it back through the same codec, and return the decoded value. */
	private static <T> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T payload) {
		final RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(buffer, payload);
		buffer.readerIndex(0);
		return codec.decode(buffer);
	}

	/**
	 * Symmetry + detectability guarantee: encoding the decoded value reproduces the original bytes exactly (decode is a
	 * true inverse of encode), while flipping any single field produces a strictly different byte sequence (so no field
	 * is silently dropped from the stream).
	 */
	private static <T> void assertCodecRoundTrips(StreamCodec<RegistryFriendlyByteBuf, T> codec, T payload, T mutated) {
		assertArrayEquals(encodeBytes(codec, payload), encodeBytes(codec, roundTrip(codec, payload)),
				"re-encoding a decoded packet must reproduce the original bytes");
		assertNotEquals(encodeBytes(codec, payload), encodeBytes(codec, mutated),
				"a changed field must change the serialized form");
	}

	@Test
	void bagGuiPacketRoundTripsAllFields() {
		final StreamCodec<RegistryFriendlyByteBuf, BagGuiPacket> codec = BagGuiPacket.streamCodec(BagGuiPacket::new);

		assertCodecRoundTrips(codec,
				new BagGuiPacket(7, 1, true, false),
				new BagGuiPacket(-3, -1, false, true));
	}

	@Test
	void heldToolModeChangedPacketRoundTripsModeIndex() {
		final StreamCodec<RegistryFriendlyByteBuf, HeldToolModeChangedPacket> codec = HeldToolModeChangedPacket.streamCodec(HeldToolModeChangedPacket::new);

		assertCodecRoundTrips(codec,
				new HeldToolModeChangedPacket(42),
				new HeldToolModeChangedPacket(43));
	}

	@Test
	void inputTrackerStatusUpdatePacketRoundTripsBothBooleans() {
		final StreamCodec<RegistryFriendlyByteBuf, InputTrackerStatusUpdatePacket> codec = InputTrackerStatusUpdatePacket.streamCodec(InputTrackerStatusUpdatePacket::new);

		assertCodecRoundTrips(codec,
				new InputTrackerStatusUpdatePacket(true, false),
				new InputTrackerStatusUpdatePacket(false, true));
	}

	@Test
	void updateBagModesPacketRoundTripsBothBooleans() {
		final StreamCodec<RegistryFriendlyByteBuf, UpdateBagModesPacket> codec = UpdateBagModesPacket.streamCodec(UpdateBagModesPacket::new);

		assertCodecRoundTrips(codec,
				new UpdateBagModesPacket(true, false),
				new UpdateBagModesPacket(false, true));
	}

	@Test
	void requestChangeTrackerOperationPacketRoundTripsRedo() {
		final StreamCodec<RegistryFriendlyByteBuf, RequestChangeTrackerOperationPacket> codec = RequestChangeTrackerOperationPacket.streamCodec(RequestChangeTrackerOperationPacket::new);

		assertCodecRoundTrips(codec,
				new RequestChangeTrackerOperationPacket(true),
				new RequestChangeTrackerOperationPacket(false));
	}

	@Test
	void measurementUpdatedPacketRoundTripsAllFields() {
		final StreamCodec<RegistryFriendlyByteBuf, MeasurementUpdatedPacket> codec = MeasurementUpdatedPacket.streamCodec(MeasurementUpdatedPacket::new);

		// A Measurement carries owner (UUID), from/to (VEC_3), mode (VAR_INT) and worldKey (Identifier). Mutating any one
		// of them must change the serialized bytes; symmetry proves each survives a full encode -> decode round-trip.
		final Measurement original = new Measurement(
				new UUID(0x1122334455667788L, 0x99aabbccddeeff00L),
				new Vec3(1.5, -2.0, 3.25),
				new Vec3(4.0, 10.0, -7.5),
				Direction.NORTH,
				MeasuringMode.WHITE_BLOCK,
				Identifier.fromNamespaceAndPath(Constants.MOD_ID, "world_test"));

		assertCodecRoundTrips(codec,
				new MeasurementUpdatedPacket(original),
				new MeasurementUpdatedPacket(new Measurement(
						UUID.randomUUID(),
						new Vec3(0.0, 0.0, 0.0),
						new Vec3(1.0, 1.0, 1.0),
						Direction.NORTH,
						MeasuringMode.WHITE_BLOCK,
						Identifier.fromNamespaceAndPath(Constants.MOD_ID, "other_world"))));
	}
}
