package mod.chiselsandbits.forge.data.tag;

import java.util.concurrent.CompletableFuture;

import mod.chiselsandbits.api.util.constants.Constants;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import net.minecraft.core.HolderLookup;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class TagGeneratorEventHandler {
	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataEvent.Client event) {
		CompletableFuture<HolderLookup.Provider> lookupProvider = event.registries();

		event.addProvider(output -> new ModBlockTagGenerator(output, lookupProvider));
		event.addProvider(output -> new ModItemTagGenerator(output, lookupProvider));
	}
}
