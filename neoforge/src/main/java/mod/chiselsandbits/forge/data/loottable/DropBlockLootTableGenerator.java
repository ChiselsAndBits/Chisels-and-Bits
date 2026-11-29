package mod.chiselsandbits.forge.data.loottable;

import java.util.Set;

import com.google.common.collect.ImmutableList;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.registrars.ModBlocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class DropBlockLootTableGenerator {
	@SubscribeEvent
	public static void dataGeneratorSetup(final GatherDataRegistryEntriesEvent event) {
		event.gatherFor(Constants.MOD_ID)
				.lootTable(new LootTableProvider.SubProviderEntry(
						(context) -> new SelfDroppingBlocks(FeatureFlags.REGISTRY.allFlags(), context),
						LootContextParamSets.BLOCK
				));
	}

	private static final class SelfDroppingBlocks extends BlockLootSubProvider {
		private SelfDroppingBlocks(final FeatureFlagSet featureFlagSet, final LootTableSubProvider.Context context) {
			super(Set.of(), featureFlagSet, context);
		}

		@Override
		protected void generate() {
			this.dropSelf(ModBlocks.CHISELED_PRINTER.get());
			this.dropSelf(ModBlocks.MODIFICATION_TABLE.get());
		}

		@Override
		protected Iterable<Block> getKnownBlocks() {
			return ImmutableList.of(
					ModBlocks.CHISELED_PRINTER.get(),
					ModBlocks.MODIFICATION_TABLE.get()
			);
		}
	}
}
