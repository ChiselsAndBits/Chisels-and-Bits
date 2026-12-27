package mod.chiselsandbits.client;

import mod.chiselsandbits.api.plugin.IChiselsAndBitsPlugin;
import mod.chiselsandbits.api.plugin.IPluginManager;
import mod.chiselsandbits.client.registrars.ModBlockColors;
import mod.chiselsandbits.client.registrars.ModBlockEntityRenderers;
import mod.chiselsandbits.client.registrars.ModClientEventHandlers;
import mod.chiselsandbits.client.registrars.ModClientTooltipComponents;
import mod.chiselsandbits.client.registrars.ModEffectHandlers;
import mod.chiselsandbits.client.registrars.ModItemProperties;
import mod.chiselsandbits.client.registrars.ModScreens;
import mod.chiselsandbits.keys.KeyBindingManager;

public class ChiselsAndBitsClient {
	public ChiselsAndBitsClient() {
		ModBlockColors.onClientConstruction();
		ModClientEventHandlers.onClientConstruction();
		KeyBindingManager.getInstance().onModInitialization();
		ModItemProperties.onClientConstruction();
		ModClientTooltipComponents.onClientConstruction();
		ModEffectHandlers.onClientConstruction();

		IPluginManager.getInstance().run("client construction", IChiselsAndBitsPlugin::onClientConstruction);
	}

	/**
	 * Registers block entity renderers and menu screens.
	 *
	 * <p>Both registrations resolve deferred registry objects up front, so they may only run once the
	 * registries have been generated. Scena invokes the underlying registrar callbacks immediately,
	 * which on NeoForge would happen during mod construction - before registry generation. Platforms
	 * therefore call this from their client setup hook: FMLClientSetupEvent on NeoForge, client
	 * initialisation on Fabric.</p>
	 */
	public void onClientSetup() {
		ModBlockEntityRenderers.onClientConstruction();
		ModScreens.onClientConstruction();
	}
}
