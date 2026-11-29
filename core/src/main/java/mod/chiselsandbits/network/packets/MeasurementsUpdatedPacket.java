package mod.chiselsandbits.network.packets;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.measures.Measurement;
import mod.chiselsandbits.measures.MeasuringManager;
import mod.chiselsandbits.measures.MeasuringMode;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class MeasurementsUpdatedPacket extends ModPacket {
	public static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "measurements_updated");
	public static final CustomPacketPayload.Type<MeasurementsUpdatedPacket> TYPE = new CustomPacketPayload.Type<>(ID);

	private static final StreamCodec<FriendlyByteBuf, Map<MeasuringMode, Measurement>> MODE_MAP_CODEC = ByteBufCodecs.map(
			HashMap::new,
			MeasuringMode.STREAM_CODEC,
			Measurement.STREAM_CODEC
	);

	private static final StreamCodec<FriendlyByteBuf, Map<UUID, Map<MeasuringMode, Measurement>>> UUID_MAP_CODEC = ByteBufCodecs.map(
			HashMap::new,
			UUIDUtil.STREAM_CODEC,
			MODE_MAP_CODEC
	);

	private static final StreamCodec<FriendlyByteBuf, Map<Identifier, Map<UUID, Map<MeasuringMode, Measurement>>>> OUTER_MAP_CODEC = ByteBufCodecs.map(
			HashMap::new,
			Identifier.STREAM_CODEC,
			UUID_MAP_CODEC
	);

	private Table<Identifier, UUID, Map<MeasuringMode, Measurement>> measurements;

	public MeasurementsUpdatedPacket(final RegistryFriendlyByteBuf buffer) {
		readPayload(buffer);
	}

	public MeasurementsUpdatedPacket(final Table<Identifier, UUID, Map<MeasuringMode, Measurement>> measurements) {
		this.measurements = measurements;
	}

	@Override
	public void writePayload(final RegistryFriendlyByteBuf buffer) {
		OUTER_MAP_CODEC.encode(buffer, measurements.rowMap());
	}

	@Override
	public void readPayload(final RegistryFriendlyByteBuf buffer) {
		final Map<Identifier, Map<UUID, Map<MeasuringMode, Measurement>>> bufferData = OUTER_MAP_CODEC.decode(buffer);

		this.measurements = HashBasedTable.create();
		bufferData.forEach((key, value) -> value.forEach((key2, value2) -> measurements.put(key, key2, value2)));
	}

	@Override
	public void server(final ServerPlayer playerEntity) {
		//Noop
	}

	@Override
	public void client() {
		MeasuringManager.getInstance().updateMeasurements(measurements);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
