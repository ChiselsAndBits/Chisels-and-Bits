package mod.chiselsandbits.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import io.netty.buffer.Unpooled;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.measures.Measurement;
import mod.chiselsandbits.measures.MeasuringMode;
import mod.chiselsandbits.network.packets.BagGuiPacket;
import mod.chiselsandbits.network.packets.ClearChangeTrackerPacket;
import mod.chiselsandbits.network.packets.ConvertBagGuiPacket;
import mod.chiselsandbits.network.packets.ExportPatternCommandMessagePacket;
import mod.chiselsandbits.network.packets.HeldToolModeChangedPacket;
import mod.chiselsandbits.network.packets.ImportPatternCommandMessagePacket;
import mod.chiselsandbits.network.packets.InputTrackerStatusUpdatePacket;
import mod.chiselsandbits.network.packets.MeasurementUpdatedPacket;
import mod.chiselsandbits.network.packets.MeasurementsResetPacket;
import mod.chiselsandbits.network.packets.MeasurementsUpdatedPacket;
import mod.chiselsandbits.network.packets.ModPacket;
import mod.chiselsandbits.network.packets.OpenBagGuiPacket;
import mod.chiselsandbits.network.packets.RequestChangeTrackerOperationPacket;
import mod.chiselsandbits.network.packets.SortBagGuiPacket;
import mod.chiselsandbits.network.packets.UpdateBagModesPacket;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Inventory gate plus codec coverage for the packets that serialize without touching a registry map. Every concrete
 * packet in {@code mod.chiselsandbits.network.packets} must be listed in one of the two tiers below: the plain tier
 * (this file) round-trips on a plain JVM with {@code RegistryAccess#EMPTY}, the registry-backed tier
 * ({@code NetRegistriesGameTest}) runs booted. Adding a packet without registering it in one of the two lists fails
 * this test.
 */
public class PacketInventoryTest {
	/** Packets whose payload never resolves registry objects; covered by the plain JVM codec tests. */
	private static final List<String> PLAIN_TIER = List.of(
			BagGuiPacket.class.getSimpleName(),
			ConvertBagGuiPacket.class.getSimpleName(),
			ClearChangeTrackerPacket.class.getSimpleName(),
			ExportPatternCommandMessagePacket.class.getSimpleName(),
			HeldToolModeChangedPacket.class.getSimpleName(),
			ImportPatternCommandMessagePacket.class.getSimpleName(),
			InputTrackerStatusUpdatePacket.class.getSimpleName(),
			MeasurementUpdatedPacket.class.getSimpleName(),
			MeasurementsResetPacket.class.getSimpleName(),
			MeasurementsUpdatedPacket.class.getSimpleName(),
			OpenBagGuiPacket.class.getSimpleName(),
			RequestChangeTrackerOperationPacket.class.getSimpleName(),
			SortBagGuiPacket.class.getSimpleName(),
			UpdateBagModesPacket.class.getSimpleName()
	);

	/** Packets that need the bootstrapped registries; covered in the NeoForge game-test tier. */
	private static final List<String> REGISTRY_TIER = List.of(
			"AddMultiStateItemStackToClipboardPacket",
			"BagGuiStackPacket",
			"ChangeTrackerUpdatedPacket",
			"ClearBagGuiPacket",
			"GivePlayerPatternCommandPacket",
			"ModificationRecipesUpdated",
			"NeighborBlockUpdatedPacket",
			"UpdateBlockEntityPacket"
	);

	@Test
	void everyPacketClassIsAssignedToATestTier() throws Exception {
		final Path packageDir = Path.of(
				ModPacket.class.getProtectionDomain().getCodeSource().getLocation().toURI()
		).resolve("mod/chiselsandbits/network/packets");

		final Set<String> discovered = new TreeSet<>();

		try (var files = Files.list(packageDir)) {
			files
					.map(path -> path.getFileName().toString())
					.filter(name -> name.endsWith(".class"))
					.filter(name -> !name.contains("$"))
					.map(name -> name.substring(0, name.length() - ".class".length()))
					.filter(name -> !name.equals(ModPacket.class.getSimpleName()))
					.forEach(discovered::add);
		}

		final Set<String> covered = new TreeSet<>(PLAIN_TIER);
		covered.addAll(REGISTRY_TIER);

		assertEquals(covered, discovered, "every packet in " + packageDir + " must be assigned to a test tier");
		assertEquals(PLAIN_TIER.size() + REGISTRY_TIER.size(), discovered.size(),
				"the two tiers together must cover the discovered packet count");
	}

	@Test
	void measurementsResetPacketCarriesNoFields() {
		assertEmptyPayload(ModPacket.streamCodec(MeasurementsResetPacket::new), new MeasurementsResetPacket());
	}

	@Test
	void clearChangeTrackerPacketCarriesNoFields() {
		assertEmptyPayload(ModPacket.streamCodec(ClearChangeTrackerPacket::new), new ClearChangeTrackerPacket());
	}

	@Test
	void openBagGuiPacketCarriesNoFields() {
		assertEmptyPayload(ModPacket.streamCodec(OpenBagGuiPacket::new), new OpenBagGuiPacket());
	}

	@Test
	void sortBagGuiPacketCarriesNoFields() {
		assertEmptyPayload(ModPacket.streamCodec(SortBagGuiPacket::new), new SortBagGuiPacket());
	}

	@Test
	void convertBagGuiPacketCarriesNoFields() {
		assertEmptyPayload(ModPacket.streamCodec(ConvertBagGuiPacket::new), new ConvertBagGuiPacket());
	}

	@Test
	void exportPatternCommandMessagePacketRoundTripsPositionAndName() {
		final StreamCodec<RegistryFriendlyByteBuf, ExportPatternCommandMessagePacket> codec =
				ModPacket.streamCodec(ExportPatternCommandMessagePacket::new);

		final ExportPatternCommandMessagePacket original =
				new ExportPatternCommandMessagePacket(new BlockPos(10, -5, 7), "pattern_export_name");
		final ExportPatternCommandMessagePacket mutated =
				new ExportPatternCommandMessagePacket(new BlockPos(10, -5, 8), "other_export_name");

		final byte[] originalBytes = encode(codec, original);
		assertArrayEquals(originalBytes, encode(codec, codec.decode(buffer(encode(codec, original)))),
				"a decoded export packet must re-encode to the original bytes");
		assertEquals(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "export_pattern_command_message"),
				codec.decode(buffer(originalBytes)).type().id(),
				"the decoded packet must report the export channel id");
		assertNotEquals(originalBytes, encode(codec, mutated), "position and name must reach the wire");
	}

	@Test
	void importPatternCommandMessagePacketRoundTripsName() {
		final StreamCodec<RegistryFriendlyByteBuf, ImportPatternCommandMessagePacket> codec =
				ModPacket.streamCodec(ImportPatternCommandMessagePacket::new);

		final byte[] originalBytes = encode(codec, new ImportPatternCommandMessagePacket("pattern_import_name"));
		assertArrayEquals(originalBytes, encode(codec, codec.decode(buffer(originalBytes))),
				"a decoded import packet must re-encode to the original bytes");
		assertNotEquals(originalBytes, encode(codec, new ImportPatternCommandMessagePacket("other_import_name")),
				"the pattern name must reach the wire");
	}

	@Test
	void measurementsUpdatedPacketRoundTripsNestedTable() {
		final StreamCodec<RegistryFriendlyByteBuf, MeasurementsUpdatedPacket> codec =
				ModPacket.streamCodec(MeasurementsUpdatedPacket::new);

		final UUID owner = new UUID(0x1122334455667788L, 0x99aabbccddeeff00L);
		final Identifier world = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "world_one");

		final Table<Identifier, UUID, Map<MeasuringMode, Measurement>> original = HashBasedTable.create();
		original.put(world, owner, Map.of(
				MeasuringMode.WHITE_BIT, measure(owner, new Vec3(1.0, 2.0, 3.0), new Vec3(4.0, 5.0, 6.0)),
				MeasuringMode.BLACK_BIT, measure(owner, new Vec3(0.0, 0.0, 0.0), new Vec3(1.0, 1.0, 1.0))
		));
		original.put(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "world_two"),
				new UUID(0L, 1L), Map.of(MeasuringMode.WHITE_BIT, measure(new UUID(0L, 1L), Vec3.ZERO, new Vec3(1.0, 1.0, 1.0))));

		final byte[] originalBytes = encode(codec, new MeasurementsUpdatedPacket(original));
		final MeasurementsUpdatedPacket decoded = codec.decode(buffer(originalBytes));
		final byte[] reEncoded = encode(codec, decoded);

		assertEquals(originalBytes.length, reEncoded.length, "all table entries must survive decoding");
		assertArrayEquals(reEncoded, encode(codec, codec.decode(buffer(reEncoded))),
				"a decoded measurement table must re-encode to the same bytes once decoded");

		final Table<Identifier, UUID, Map<MeasuringMode, Measurement>> mutated = HashBasedTable.create();
		mutated.put(world, owner, Map.of(
				MeasuringMode.WHITE_BIT, measure(owner, new Vec3(1.0, 2.0, 3.0), new Vec3(4.0, 5.0, 7.0))
		));

		assertNotEquals(originalBytes, encode(codec, new MeasurementsUpdatedPacket(mutated)),
				"every world, player and mode entry must reach the wire");
	}

	private static Measurement measure(final UUID owner, final Vec3 from, final Vec3 to) {
		return new Measurement(owner, from, to, Direction.NORTH, MeasuringMode.WHITE_BIT,
				Identifier.fromNamespaceAndPath(Constants.MOD_ID, "world_one"));
	}

	private static RegistryFriendlyByteBuf buffer(final byte[] bytes) {
		return new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), RegistryAccess.EMPTY);
	}

	private static <P extends ModPacket> byte[] encode(final StreamCodec<RegistryFriendlyByteBuf, P> codec, final P packet) {
		final RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(buffer, packet);
		return Arrays.copyOf(buffer.array(), buffer.readableBytes());
	}

	private static <P extends ModPacket> void assertEmptyPayload(
			final StreamCodec<RegistryFriendlyByteBuf, P> codec,
			final P packet
	) {
		final byte[] bytes = encode(codec, packet);
		assertEquals(0, bytes.length, "a payload-less packet must serialize zero bytes");

		final P decoded = codec.decode(buffer(bytes));
		assertEquals(packet.type().id(), decoded.type().id(), "the decoded packet must report the same channel id");
		assertArrayEquals(bytes, encode(codec, decoded), "re-encoding a decoded packet must reproduce the original bytes");
	}
}
