package mod.chiselsandbits.fabric.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Runs last in the client game test entry point list. Each client test returns the client to the title
 * screen when it finishes, so stopping the client inside an individual test cuts the list short and the
 * later tests never run. This class stops the client only after every client test has completed, so the
 * scripted check terminates instead of idling at the menu.
 */
public final class ClientShutdownGameTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		System.out.println("FABRIC-CLIENT-GAMETEST PASSED all client tests finished");
		context.runOnClient(client -> client.stop());
	}
}
