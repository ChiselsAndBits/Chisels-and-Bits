package mod.chiselsandbits.forge.data.recipe;

import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.recipe.modificationtable.ModificationTableRecipe;
import mod.chiselsandbits.registrars.ModModificationOperation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class ModificationOperationRecipeProvider extends RecipeProvider {
	protected ModificationOperationRecipeProvider(final BootstrapContext<Recipe<?>> recipes, final BootstrapContext<Advancement> advancements) {
		super(recipes, advancements);
	}

	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataRegistryEntriesEvent event) {
		event.gatherFor(Constants.MOD_ID).recipe(ModificationOperationRecipeProvider::new);
	}

	@Override
	protected void buildRecipes() {
		ModModificationOperation.REGISTRY_SUPPLIER.get().forEach(
						operation -> {
							this.output.accept(
									ResourceKey.create(Registries.RECIPE, operation.getRegistryName()),
									new ModificationTableRecipe(operation),
									null
							);
						});
	}
}
