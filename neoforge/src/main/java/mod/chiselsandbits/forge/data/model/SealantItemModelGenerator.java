package mod.chiselsandbits.forge.data.model;

import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.registrars.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import net.minecraft.data.PackOutput;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public class SealantItemModelGenerator extends AbstractInteractableItemModelGenerator {
	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataEvent.Client event) {
		event.addProvider(SealantItemModelGenerator::new);
	}

	public SealantItemModelGenerator(final PackOutput output) {
		super(output, ModItems.SEALANT_ITEM);
	}

	@Override
	public String getName() {
		return "Sealant item model generator";
	}
}
