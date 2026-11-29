package mod.chiselsandbits.forge.data.recipe;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

public abstract class AbstractChiselRecipeGenerator extends AbstractRecipeGenerator {
	private final TagKey<Item> rodTag;
	private final TagKey<Item> ingredientTag;

	public AbstractChiselRecipeGenerator(
			final BootstrapContext<Recipe<?>> recipes,
			final BootstrapContext<Advancement> advancements,
			final ItemLike itemProvider,
			final TagKey<Item> rodTag,
			final TagKey<Item> ingredientTag) {
		super(recipes, advancements, itemProvider);
		this.rodTag = rodTag;
		this.ingredientTag = ingredientTag;
	}

	@Override
	protected void buildRecipes() {
		ShapedRecipeBuilder.shaped(this.items, RecipeCategory.TOOLS, getItemProvider())
				.pattern(" t")
				.pattern("s ")
				.define('s', rodTag)
				.define('t', ingredientTag)
				.unlockedBy("has_rod", has(rodTag))
				.unlockedBy("has_ingredient", has(ingredientTag))
				.save(this.output);
	}
}
