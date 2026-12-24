package mod.chiselsandbits.forge.data.recipe;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.google.common.collect.ImmutableMap;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.registrars.ModBlocks;
import mod.chiselsandbits.registrars.ModTags;
import mod.chiselsandbits.utils.StringUtils;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class MachineBlocksRecipeGenerator extends AbstractRecipeGenerator {
	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataRegistryEntriesEvent event) {
		event.gatherFor(Constants.MOD_ID)
				.recipe((recipes, advancements) -> new MachineBlocksRecipeGenerator(
						recipes,
						advancements,
						ModBlocks.CHISELED_PRINTER.get(),
						" c; l l; sss",
						ImmutableMap.of(
								'c', ModTags.Items.CHISEL,
								'l', ItemTags.LOGS
						),
						ImmutableMap.of(
								's', Blocks.SMOOTH_STONE_SLAB
						)
				))
				.recipe((recipes, advancements) -> new MachineBlocksRecipeGenerator(
						recipes,
						advancements,
						ModBlocks.MODIFICATION_TABLE.get(),
						"scs; nbn; ppp",
						ImmutableMap.of(
								's', ItemTags.WOODEN_SLABS,
								'n', Tags.Items.NUGGETS_IRON,
								'b', ItemTags.LOGS,
								'p', ItemTags.PLANKS,
								'c', ModTags.Items.CHISEL
						),
						ImmutableMap.of()
				))
				.recipe((recipes, advancements) -> new MachineBlocksRecipeGenerator(
						recipes,
						advancements,
						ModBlocks.BIT_STORAGE.get(),
						"igi; glg; ici",
						ImmutableMap.of(
								'g', ModTags.Items.GLASS_BLOCKS,
								'l', ItemTags.LOGS,
								'i', Tags.Items.INGOTS_IRON,
								'c', ModTags.Items.CHISEL
						),
						ImmutableMap.of()
				));
	}

	private final List<String> pattern;
	private final Map<Character, TagKey<Item>> tagMap;
	private final Map<Character, ItemLike> itemMap;

	private MachineBlocksRecipeGenerator(
			final BootstrapContext<Recipe<?>> recipes,
			final BootstrapContext<Advancement> advancements,
			final ItemLike itemProvider,
			final String pattern,
			final Map<Character, TagKey<Item>> tagMap,
			final Map<Character, ItemLike> itemMap) {
		super(recipes, advancements, itemProvider);
		this.pattern = Arrays.stream(pattern.split("; "))
				.map(String::trim)
				.map(s -> StringUtils.pad(s, 3, ' '))
				.toList();
		this.tagMap = tagMap;
		this.itemMap = itemMap;
	}

	@Override
	protected void buildRecipes() {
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
