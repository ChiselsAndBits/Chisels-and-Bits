package mod.chiselsandbits.network.packets;

import java.util.ArrayDeque;
import java.util.Deque;

import mod.chiselsandbits.api.change.changes.IChange;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.network.handlers.ClientPacketHandlers;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class ChangeTrackerUpdatedPacket extends ModPacket {
	public static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "change_tracker_updated");
	public static final CustomPacketPayload.Type<ChangeTrackerUpdatedPacket> TYPE = new CustomPacketPayload.Type<>(ID);

	private static final StreamCodec<RegistryFriendlyByteBuf, Deque<IChange>> CHANGE_LIST_CODEC =
			IChange.STREAM_CODEC.apply(ByteBufCodecs.<RegistryFriendlyByteBuf, IChange, Deque<IChange>>collection(ArrayDeque::new));

	private Deque<IChange> changes;

	public ChangeTrackerUpdatedPacket(RegistryFriendlyByteBuf byteBuf) {
		readPayload(byteBuf);
	}

	public ChangeTrackerUpdatedPacket(final Deque<IChange> changes) {
		this.changes = changes;
	}

	@Override
	public void writePayload(final RegistryFriendlyByteBuf buffer) {
		//We directly use the RFBB here as it is the same instance, and because we need that type.
		CHANGE_LIST_CODEC.encode(buffer, this.changes);
	}

	@Override
	public void readPayload(final RegistryFriendlyByteBuf buffer) {
		this.changes = CHANGE_LIST_CODEC.decode(buffer);
	}

	@Override
	public void client() {
		ClientPacketHandlers.handleChangeTrackerUpdated(this.changes);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
