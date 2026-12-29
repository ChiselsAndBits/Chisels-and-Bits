package mod.chiselsandbits.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.communi.suggestu.scena.core.IScenaPlatform;
import com.communi.suggestu.scena.core.network.INetworkChannel;
import com.communi.suggestu.scena.core.network.INetworkChannelManager;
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
import mod.chiselsandbits.network.packets.ModificationRecipesUpdated;
import mod.chiselsandbits.network.packets.NeighborBlockUpdatedPacket;
import mod.chiselsandbits.network.packets.OpenBagGuiPacket;
import mod.chiselsandbits.network.packets.RequestChangeTrackerOperationPacket;
import mod.chiselsandbits.network.packets.SortBagGuiPacket;
import mod.chiselsandbits.network.packets.UpdateBagModesPacket;
import mod.chiselsandbits.network.packets.UpdateBlockEntityPacket;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.resources.Identifier;

/**
 * Direction gate for the common payload registrations: every packet must be registered with the direction its send
 * paths actually use. SERVERBOUND packets travel from client to server, CLIENTBOUND packets travel from server to
 * client and BOTH packets travel in both directions.
 *
 * <p>Regression gate for issue #1417: MeasurementUpdatedPacket was registered CLIENTBOUND while
 * MeasurementNetworkUtil sends it to the server, so Fabric could not encode it as a serverbound custom payload,
 * the encoding failed on the network thread and the connection died on tape-measure use. ImportPatternCommandMessagePacket
 * carried the mirror-image defect: CommandManager sends it from the server to the player, but it was registered
 * SERVERBOUND.
 *
 * <p>The Scena platform is stubbed with a capturing proxy, so the real
 * {@link NetworkChannel#registerCommonMessages()} runs on a plain JVM and every registration is recorded.
 */
class NetworkChannelRegistrationTest {
	/** The direction each common packet must be registered with, derived from its send paths. */
	private static final Map<CustomPacketPayload.Type<?>, PayloadDirection> EXPECTED = Map.ofEntries(
			Map.entry(HeldToolModeChangedPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(UpdateBlockEntityPacket.TYPE, PayloadDirection.CLIENTBOUND),
			Map.entry(BagGuiPacket.TYPE, PayloadDirection.BOTH),
			Map.entry(BagGuiStackPacket.TYPE, PayloadDirection.BOTH),
			Map.entry(ClearBagGuiPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(OpenBagGuiPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(SortBagGuiPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(ConvertBagGuiPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(UpdateBagModesPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(MeasurementUpdatedPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(MeasurementsUpdatedPacket.TYPE, PayloadDirection.CLIENTBOUND),
			Map.entry(MeasurementsResetPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(NeighborBlockUpdatedPacket.TYPE, PayloadDirection.CLIENTBOUND),
			Map.entry(ChangeTrackerUpdatedPacket.TYPE, PayloadDirection.CLIENTBOUND),
			Map.entry(RequestChangeTrackerOperationPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(ClearChangeTrackerPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(InputTrackerStatusUpdatePacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(AddMultiStateItemStackToClipboardPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(ExportPatternCommandMessagePacket.TYPE, PayloadDirection.CLIENTBOUND),
			Map.entry(ImportPatternCommandMessagePacket.TYPE, PayloadDirection.CLIENTBOUND),
			Map.entry(GivePlayerPatternCommandPacket.TYPE, PayloadDirection.SERVERBOUND),
			Map.entry(ModificationRecipesUpdated.TYPE, PayloadDirection.CLIENTBOUND)
	);

	/** The directions recorded by the capturing channel, keyed by payload id. */
	private static final Map<Identifier, PayloadDirection> RECORDED = new LinkedHashMap<>();

	@Test
	void everyCommonPacketIsRegisteredWithItsSendDirection() {
		installCapturingPlatform();

		final NetworkChannel channel = new NetworkChannel("direction-gate-test");
		channel.registerCommonMessages();

		final Map<Identifier, PayloadDirection> expectedById = new LinkedHashMap<>();
		EXPECTED.forEach((type, direction) -> expectedById.put(type.id(), direction));

		assertEquals(expectedById, RECORDED,
				"every common packet must be registered with the direction its send paths use; a client-to-server "
				+ "packet registered CLIENTBOUND (or a server-to-client packet registered SERVERBOUND) "
				+ "fails payload encoding and drops the connection");
	}

	/** Stubs the Scena platform with a proxy whose network manager hands out the capturing channel. */
	private static void installCapturingPlatform() {
		final IScenaPlatform platform = (IScenaPlatform) Proxy.newProxyInstance(
				NetworkChannelRegistrationTest.class.getClassLoader(),
				new Class<?>[]{IScenaPlatform.class},
				(proxy, method, args) -> {
					if ("getNetworkChannelManager".equals(method.getName())) {
						return new CapturingManager();
					}

					throw new UnsupportedOperationException("unused platform method: " + method.getName());
				});
		IScenaPlatform.Holder.setInstance(platform);
	}

	@AfterEach
	void clearPlatformAndRecordings() throws Exception {
		final Field field = IScenaPlatform.Holder.class.getDeclaredField("apiInstance");
		field.setAccessible(true);
		@SuppressWarnings("unchecked")
				final AtomicReference<IScenaPlatform> reference = (AtomicReference<IScenaPlatform>) field.get(null);
		reference.set(null);
		RECORDED.clear();
	}

	/** A network channel that records the direction every registration uses, without a running game. */
	private static final class CapturingChannel implements INetworkChannel {
		@Override
		public <T extends CustomPacketPayload, B extends FriendlyByteBuf> void register(
				final CustomPacketPayload.Type<T> type,
				final StreamCodec<B, T> codec,
				final MessageExecutionHandler<T> handler,
				final PayloadPhase<B> phase,
				final PayloadDirection direction) {
			RECORDED.put(type.id(), direction);
		}

		@Override
		public void sendToServer(final CustomPacketPayload msg) {
			throw new UnsupportedOperationException("the capturing channel does not send");
		}

		@Override
		public void sendToPlayer(final CustomPacketPayload msg, final ServerGamePacketListener listener) {
			throw new UnsupportedOperationException("the capturing channel does not send");
		}
	}

	/** A network channel manager that hands out the capturing channel. */
	private static final class CapturingManager implements INetworkChannelManager {
		@Override
		public INetworkChannel create(final String version, final Consumer<INetworkChannel> configurator) {
			final INetworkChannel channel = new CapturingChannel();
			configurator.accept(channel);
			return channel;
		}
	}
}
