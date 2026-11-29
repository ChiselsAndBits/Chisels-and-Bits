package mod.chiselsandbits.forge.data.recipe;

import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.registrars.ModItems;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class DyeableItemsRecipeGenerator extends RecipeProvider {
	public DyeableItemsRecipeGenerator(
			final BootstrapContext<Recipe<?>> recipes,
			final BootstrapContext<Advancement> advancements
	) {
		super(recipes, advancements);
	}

	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataRegistryEntriesEvent event) {
		event.gatherFor(Constants.MOD_ID).recipe(DyeableItemsRecipeGenerator::new);
	}

	@Override
	protected void buildRecipes() {
		dyedItem(ModItems.ITEM_BIT_BAG.get(), "dyed_bit_bag");
	}
}
