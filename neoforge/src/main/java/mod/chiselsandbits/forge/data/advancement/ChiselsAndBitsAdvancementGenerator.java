package mod.chiselsandbits.forge.data.advancement;

import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.registrars.ModBlocks;
import mod.chiselsandbits.registrars.ModItems;
import mod.chiselsandbits.registrars.ModTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.advancements.AdvancementSubProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class ChiselsAndBitsAdvancementGenerator {
	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataRegistryEntriesEvent event) {
		event.gatherFor(Constants.MOD_ID).advancement(Provider::new);
	}

	private static final class Provider extends AdvancementSubProvider {
		private Provider(final BootstrapContext<Advancement> output) {
			super(output);
		}

		@Override
		public void generate() {
			final HolderGetter<Item> itemRegistry = this.output.lookup(Registries.ITEM);

			AdvancementHolder root = Advancement.Builder.advancement()
					.rootDisplay(ModItems.ITEM_CHISEL_DIAMOND.get(),
							Component.translatable("mod.chiselsandbits.advancements.root.title"),
							Component.translatable("mod.chiselsandbits.advancements.root.description"),
							Identifier.withDefaultNamespace("textures/gui/advancements/backgrounds/stone.png"),
							AdvancementType.CHALLENGE,
							true,
							true,
							true)
					.addCriterion("chisel", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item()
							.of(itemRegistry, ModTags.Items.CHISEL)
							.withCount(MinMaxBounds.Ints.ANY)
							.build()))
					.save(this.output, Constants.MOD_ID + ":chiselsandbits/root");

			AdvancementHolder findChiselables = Advancement.Builder.advancement()
					.parent(root)
					.display(ModItems.MAGNIFYING_GLASS.get(),
							Component.translatable("mod.chiselsandbits.advancements.find-chiselables.title"),
							Component.translatable("mod.chiselsandbits.advancements.find-chiselables.description"),
							AdvancementType.TASK,
							true,
							true,
							true)
					.addCriterion("magnifier_glass", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.MAGNIFYING_GLASS.get()))
					.save(this.output, Constants.MOD_ID + ":chiselsandbits/find_chiselables");

			AdvancementHolder collectBits = Advancement.Builder.advancement()
					.parent(root)
					.display(ModItems.ITEM_BIT_BAG.get(),
							Component.translatable("mod.chiselsandbits.advancements.collect-bits.title"),
							Component.translatable("mod.chiselsandbits.advancements.collect-bits.description"),
							AdvancementType.TASK,
							true,
							true,
							true)
					.addCriterion("bit_bag", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item()
							.of(itemRegistry, ModTags.Items.BIT_BAG)
							.withCount(MinMaxBounds.Ints.ANY)
							.build()))
					.save(this.output, Constants.MOD_ID + ":chiselsandbits/collect_bits");

			AdvancementHolder makeTank = Advancement.Builder.advancement()
					.parent(root)
					.display(ModItems.ITEM_BIT_STORAGE.get(),
							Component.translatable("mod.chiselsandbits.advancements.make-tank.title"),
							Component.translatable("mod.chiselsandbits.advancements.make-tank.description"),
							AdvancementType.TASK,
							true,
							true,
							true)
					.addCriterion("bit_tank", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.BIT_STORAGE.get()))
					.save(this.output, Constants.MOD_ID + ":chiselsandbits/make_tank");
		}
	}
}
