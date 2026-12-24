package mod.chiselsandbits.forge.data.recipe;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.forge.utils.CollectorUtils;
import mod.chiselsandbits.registrars.ModItems;
import mod.chiselsandbits.registrars.ModTags;
import mod.chiselsandbits.utils.StringUtils;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class SimpleItemsRecipeGenerator extends AbstractRecipeGenerator {
	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataRegistryEntriesEvent event) {
		event.gatherFor(Constants.MOD_ID)
				.recipe((recipes, advancements) -> new SimpleItemsRecipeGenerator(
						recipes,
						advancements,
						ModItems.ITEM_BIT_BAG.get(),
						"www; wbw; www",
						ImmutableMap.of(
								'w', ItemTags.WOOL
						),
						ImmutableMap.of(
								'b', ModItems.ITEM_BLOCK_BIT.get()
						)
				))
				.recipe((recipes, advancements) -> new SimpleItemsRecipeGenerator(
						recipes,
						advancements,
						ModItems.MAGNIFYING_GLASS.get(),
						"cg; s; ",
						ImmutableMap.of(
								'c', ModTags.Items.CHISEL,
								'g', ModTags.Items.GLASS_BLOCKS,
								's', Tags.Items.RODS_WOODEN
						),
						ImmutableMap.of()
				))
				.recipe((recipes, advancements) -> new SimpleItemsRecipeGenerator(
						recipes,
						advancements,
						ModItems.MEASURING_TAPE.get(),
						" s; isy; ii ",
						ImmutableMap.of(
								'i', Tags.Items.INGOTS_IRON,
								's', Tags.Items.STRINGS,
								'y', Tags.Items.DYES_YELLOW
						),
						ImmutableMap.of()
				))
				.recipe((recipes, advancements) -> new SimpleItemsRecipeGenerator(
						recipes,
						advancements,
						ModItems.QUILL.get(),
						ImmutableList.of(
								Tags.Items.FEATHERS,
								Tags.Items.DYES_BLACK,
								Tags.Items.DYES_YELLOW
						),
						ImmutableList.of()
				))
				.recipe((recipes, advancements) -> new SimpleItemsRecipeGenerator(
						recipes,
						advancements,
						ModItems.SEALANT_ITEM.get(),
						ImmutableList.of(
								Tags.Items.SLIME_BALLS,
								Tags.Items.DRINKS_HONEY
						),
						ImmutableList.of()
				))
				.recipe((recipes, advancements) -> new SimpleItemsRecipeGenerator(
						recipes,
						advancements,
						ModItems.WRENCH.get(),
						" pb; pp; p ",
						ImmutableMap.of(
								'p', ItemTags.PLANKS
						),
						ImmutableMap.of(
								'b', ModItems.ITEM_BLOCK_BIT.get()
						)
				))
				.recipe((recipes, advancements) -> new SimpleItemsRecipeGenerator(
						recipes,
						advancements,
						ModItems.UNSEAL_ITEM.get(),
						ImmutableList.of(),
						ImmutableList.of(
								Blocks.WET_SPONGE
						)
				));
	}

	private final boolean shapeless;
	private final List<String> pattern;
	private final Map<Character, TagKey<Item>> tagMap;
	private final Map<Character, ItemLike> itemMap;

	public SimpleItemsRecipeGenerator(
			final BootstrapContext<Recipe<?>> recipes,
			final BootstrapContext<Advancement> advancements,
			final ItemLike itemProvider,
			final String pattern,
			final Map<Character, TagKey<Item>> tagMap,
			final Map<Character, ItemLike> itemMap
	) {
		super(recipes, advancements, itemProvider);
		this.shapeless = false;
		this.pattern = Arrays.stream(pattern.split("; "))
				.map(String::trim)
				.map(s -> StringUtils.pad(s, 3, ' '))
				.toList();
		this.tagMap = tagMap;
		this.itemMap = itemMap;
	}

	public SimpleItemsRecipeGenerator(
			final BootstrapContext<Recipe<?>> recipes,
			final BootstrapContext<Advancement> advancements,
			final ItemLike itemProvider,
			final List<TagKey<Item>> tagMap,
			final List<ItemLike> itemMap) {
		super(recipes, advancements, itemProvider);
		this.shapeless = true;
		this.pattern = ImmutableList.of(" ", " ", " ");
		this.tagMap = tagMap.stream().collect(CollectorUtils.toEnumeratedCharacterKeyedMap());
		this.itemMap = itemMap.stream().collect(CollectorUtils.toEnumeratedCharacterKeyedMap());
	}

	@Override
	protected void buildRecipes() {
		if (this.shapeless) {
			final ShapelessRecipeBuilder builder = ShapelessRecipeBuilder.shapeless(this.items, RecipeCategory.TOOLS, getItemProvider());
			tagMap.forEach((ingredientKey, tag) -> {
				builder.requires(tag);
				builder.unlockedBy("has_tag_" + ingredientKey, has(tag));
			});
			itemMap.forEach((ingredientKey, item) -> {
				builder.requires(item);
				builder.unlockedBy("has_item_" + ingredientKey, has(item));
			});
			builder.save(this.output);
		} else {
			final ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(this.items, RecipeCategory.TOOLS, getItemProvider());
			pattern.forEach(builder::pattern);
			tagMap.forEach((ingredientKey, tag) -> {
				builder.define(ingredientKey, tag);
				builder.unlockedBy("has_" + ingredientKey, has(tag));
			});
			itemMap.forEach((ingredientKey, item) -> {
				builder.define(ingredientKey, item);
				builder.unlockedBy("has_" + ingredientKey, has(item));
			});
			builder.save(this.output);
		}
	}
}
