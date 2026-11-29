package mod.chiselsandbits.forge.data.recipe;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

public abstract class AbstractRecipeGenerator extends RecipeProvider {
	protected final HolderGetter<Item> items;
	private final ItemLike itemProvider;

	public AbstractRecipeGenerator(
			final BootstrapContext<Recipe<?>> recipes,
			final BootstrapContext<Advancement> advancements,
			final ItemLike itemProvider
	) {
		super(recipes, advancements);
		this.items = recipes.lookup(Registries.ITEM);
		this.itemProvider = itemProvider;
	}

	public ItemLike getItemProvider() {
		return itemProvider;
	}
}
