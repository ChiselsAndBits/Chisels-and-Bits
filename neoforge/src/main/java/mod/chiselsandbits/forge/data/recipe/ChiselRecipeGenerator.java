package mod.chiselsandbits.forge.data.recipe;

import java.util.function.BiFunction;

import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.registrars.ModItems;
import mod.chiselsandbits.registrars.ModTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class ChiselRecipeGenerator extends AbstractChiselRecipeGenerator {
	private ChiselRecipeGenerator(
			final BootstrapContext<Recipe<?>> recipes,
			final BootstrapContext<Advancement> advancements,
			final ItemLike itemProvider,
			final TagKey<Item> rodTag,
			final TagKey<Item> ingredientTag) {
		super(recipes, advancements, itemProvider, rodTag, ingredientTag);
	}

	private static BiFunction<BootstrapContext<Recipe<?>>, BootstrapContext<Advancement>, ChiselRecipeGenerator> withRodFor(
			final ItemLike itemProvider,
			final TagKey<Item> rodTag,
			final TagKey<Item> head
	) {
		return (recipes, advancements) -> new ChiselRecipeGenerator(recipes, advancements, itemProvider, rodTag, head);
	}

	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataRegistryEntriesEvent event) {
		event.gatherFor(Constants.MOD_ID)
				.recipe(withRodFor(ModItems.ITEM_CHISEL_STONE.get(), Tags.Items.RODS_WOODEN, ModTags.Items.STONES))
				.recipe(withRodFor(ModItems.ITEM_CHISEL_COPPER.get(), Tags.Items.RODS_WOODEN, Tags.Items.INGOTS_COPPER))
				.recipe(withRodFor(ModItems.ITEM_CHISEL_IRON.get(), Tags.Items.RODS_WOODEN, Tags.Items.INGOTS_IRON))
				.recipe(withRodFor(ModItems.ITEM_CHISEL_GOLD.get(), Tags.Items.RODS_WOODEN, Tags.Items.INGOTS_GOLD))
				.recipe(withRodFor(ModItems.ITEM_CHISEL_DIAMOND.get(), Tags.Items.RODS_WOODEN, Tags.Items.GEMS_DIAMOND))
				.recipe(withRodFor(ModItems.ITEM_CHISEL_NETHERITE.get(), Tags.Items.RODS_BLAZE, Tags.Items.INGOTS_NETHERITE));
	}
}
