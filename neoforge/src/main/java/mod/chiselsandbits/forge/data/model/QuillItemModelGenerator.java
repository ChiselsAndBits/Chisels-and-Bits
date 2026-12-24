package mod.chiselsandbits.forge.data.model;

import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.registrars.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import net.minecraft.data.PackOutput;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public class QuillItemModelGenerator extends AbstractInteractableItemModelGenerator {
	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataEvent.Client event) {
		event.addProvider(QuillItemModelGenerator::new);
	}

	public QuillItemModelGenerator(final PackOutput output) {
		super(output, ModItems.QUILL);
	}

	@Override
	public String getName() {
		return "Quill item model generator";
	}
}
