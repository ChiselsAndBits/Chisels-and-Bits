package mod.chiselsandbits.network;

import com.communi.suggestu.scena.core.IScenaPlatform;
import com.communi.suggestu.scena.core.network.INetworkChannel;
import com.communi.suggestu.scena.core.network.PayloadDirection;
import com.communi.suggestu.scena.core.network.PayloadPhase;
import mod.chiselsandbits.network.packets.AddMultiStateItemStackToClipboardPacket;
import mod.chiselsandbits.network.packets.BagGuiPacket;
import mod.chiselsandbits.network.packets.BagGuiStackPacket;
import mod.chiselsandbits.network.packets.ChangeTrackerUpdatedPacket;
import mod.chiselsandbits.network.packets.ClearBagGuiPacket;
import mod.chiselsandbits.network.packets.ClearChangeTrackerPacket;
import mod.chiselsandbits.network.packets.ConvertBagGuiPacket;
import mod.chiselsandbits.network.packets.ExportPatternCommandMessagePacket;
import mod.chiselsandbits.network.packets.GivePlayerPatternCommandPacket;
import mod.chiselsandbits.network.packets.HeldToolModeChangedPacket;
import mod.chiselsandbits.network.packets.ImportPatternCommandMessagePacket;
import mod.chiselsandbits.network.packets.InputTrackerStatusUpdatePacket;
import mod.chiselsandbits.network.packets.MeasurementUpdatedPacket;
import mod.chiselsandbits.network.packets.MeasurementsResetPacket;
import mod.chiselsandbits.network.packets.MeasurementsUpdatedPacket;
import mod.chiselsandbits.network.packets.ModPacket;
import mod.chiselsandbits.network.packets.ModificationRecipesUpdated;
import mod.chiselsandbits.network.packets.NeighborBlockUpdatedPacket;
import mod.chiselsandbits.network.packets.OpenBagGuiPacket;
import mod.chiselsandbits.network.packets.RequestChangeTrackerOperationPacket;
import mod.chiselsandbits.network.packets.SortBagGuiPacket;
import mod.chiselsandbits.network.packets.UpdateBagModesPacket;
import mod.chiselsandbits.network.packets.UpdateBlockEntityPacket;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Our wrapper for Forge network layer.
 */
public class NetworkChannel {
	private static final String LATEST_PROTO_VER = "1.0";
	/**
	 * Forge network channel.
	 */
	private final INetworkChannel rawChannel;

	/**
	 * Creates a new instance of network channel.
	 *
	 * @param channelName unique channel name
	 * @throws IllegalArgumentException if channelName already exists
	 */
	public NetworkChannel(final String channelName) {
		rawChannel =
				INetworkChannel.create(
							LATEST_PROTO_VER
				);
	}

	/**
	 * Registers all common messages.
	 */
	public void registerCommonMessages() {
		register(HeldToolModeChangedPacket.TYPE, HeldToolModeChangedPacket.streamCodec(HeldToolModeChangedPacket::new), PayloadDirection.SERVERBOUND);
		register(UpdateBlockEntityPacket.TYPE, UpdateBlockEntityPacket.streamCodec(UpdateBlockEntityPacket::new), PayloadDirection.CLIENTBOUND);
		register(BagGuiPacket.TYPE, BagGuiPacket.streamCodec(BagGuiPacket::new), PayloadDirection.BOTH);
		register(BagGuiStackPacket.TYPE, BagGuiStackPacket.streamCodec(BagGuiStackPacket::new), PayloadDirection.BOTH);
		register(ClearBagGuiPacket.TYPE, ClearBagGuiPacket.streamCodec(ClearBagGuiPacket::new), PayloadDirection.SERVERBOUND);
		register(OpenBagGuiPacket.TYPE, OpenBagGuiPacket.streamCodec(OpenBagGuiPacket::new), PayloadDirection.SERVERBOUND);
		register(SortBagGuiPacket.TYPE, SortBagGuiPacket.streamCodec(SortBagGuiPacket::new), PayloadDirection.SERVERBOUND);
		register(ConvertBagGuiPacket.TYPE, ConvertBagGuiPacket.streamCodec(ConvertBagGuiPacket::new), PayloadDirection.SERVERBOUND);
		register(UpdateBagModesPacket.TYPE, UpdateBagModesPacket.streamCodec(UpdateBagModesPacket::new), PayloadDirection.SERVERBOUND);
		register(MeasurementUpdatedPacket.TYPE, MeasurementUpdatedPacket.streamCodec(MeasurementUpdatedPacket::new), PayloadDirection.CLIENTBOUND);
		register(MeasurementsUpdatedPacket.TYPE, MeasurementsUpdatedPacket.streamCodec(MeasurementsUpdatedPacket::new), PayloadDirection.CLIENTBOUND);
		register(MeasurementsResetPacket.TYPE, MeasurementsResetPacket.streamCodec(MeasurementsResetPacket::new), PayloadDirection.SERVERBOUND);
		register(NeighborBlockUpdatedPacket.TYPE, NeighborBlockUpdatedPacket.streamCodec(NeighborBlockUpdatedPacket::new), PayloadDirection.CLIENTBOUND);
		register(ChangeTrackerUpdatedPacket.TYPE, ChangeTrackerUpdatedPacket.streamCodec(ChangeTrackerUpdatedPacket::new), PayloadDirection.CLIENTBOUND);
		register(RequestChangeTrackerOperationPacket.TYPE, RequestChangeTrackerOperationPacket.streamCodec(RequestChangeTrackerOperationPacket::new), PayloadDirection.SERVERBOUND);
		register(ClearChangeTrackerPacket.TYPE, ClearChangeTrackerPacket.streamCodec(ClearChangeTrackerPacket::new), PayloadDirection.SERVERBOUND);
		register(InputTrackerStatusUpdatePacket.TYPE, InputTrackerStatusUpdatePacket.streamCodec(InputTrackerStatusUpdatePacket::new), PayloadDirection.SERVERBOUND);
		register(AddMultiStateItemStackToClipboardPacket.TYPE, AddMultiStateItemStackToClipboardPacket.streamCodec(AddMultiStateItemStackToClipboardPacket::new), PayloadDirection.SERVERBOUND);
		register(ExportPatternCommandMessagePacket.TYPE, ExportPatternCommandMessagePacket.streamCodec(ExportPatternCommandMessagePacket::new), PayloadDirection.CLIENTBOUND);
		register(ImportPatternCommandMessagePacket.TYPE, ImportPatternCommandMessagePacket.streamCodec(ImportPatternCommandMessagePacket::new), PayloadDirection.SERVERBOUND);
		register(GivePlayerPatternCommandPacket.TYPE, GivePlayerPatternCommandPacket.streamCodec(GivePlayerPatternCommandPacket::new), PayloadDirection.SERVERBOUND);
		register(ModificationRecipesUpdated.TYPE, ModificationRecipesUpdated.streamCodec(ModificationRecipesUpdated::new), PayloadDirection.CLIENTBOUND);
	}

	private <T extends ModPacket> void register(final CustomPacketPayload.Type<T> type, final StreamCodec<RegistryFriendlyByteBuf, T> codec, final PayloadDirection direction) {
		rawChannel.register(
				type,
				codec,
				(packet, serverSide, player, consumer) -> consumer.accept(() -> packet.processPacket(player, serverSide)),
				PayloadPhase.PLAY,
				direction
		);
	}

	/**
	 * Sends to server.
	 *
	 * @param msg message to send
	 */
	public void sendToServer(final ModPacket msg) {
		rawChannel.sendToServer(msg);
	}

	/**
	 * Sends to player.
	 *
	 * @param msg message to send
	 * @param player target player
	 */
	public void sendToPlayer(final ModPacket msg, final ServerPlayer player) {
		if (player.connection == null) {
			return;
		}

		rawChannel.sendToPlayer(msg, player);
	}

	/**
	 * Sends to everyone.
	 *
	 * @param msg message to send
	 */
	public void sendToEveryone(final ModPacket msg) {
		IScenaPlatform.getInstance().getCurrentServer().getPlayerList().getPlayers()
				.forEach(player -> sendToPlayer(msg, player));
	}

	/**
	 * Sends to everyone in given chunk.
	 *
	 * @param msg message to send
	 * @param chunk target chunk to look at
	 */
	public void sendToTrackingChunk(final ModPacket msg, final LevelChunk chunk) {
		IScenaPlatform.getInstance().getCurrentServer().getPlayerList().getPlayers()
				.forEach(player -> {
					if (player.chunkPosition().equals(chunk.getPos())) {
						sendToPlayer(msg, player);
					}
				});
	}
}
