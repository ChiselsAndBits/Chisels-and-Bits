package mod.chiselsandbits.forge.test;

import mod.chiselsandbits.registrars.ModCreativeTabs;
import mod.chiselsandbits.registrars.ModItems;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;

final class CreativeTabGameTest {
	private CreativeTabGameTest() {
		throw new IllegalStateException("Utility class");
	}

	static void wrenchAppearsInMainTabAndSearch(final GameTestHelper helper) {
		final CreativeModeTab tab = ModCreativeTabs.MAIN.get();

		for (final boolean hasPermissions : new boolean[] {false, true}) {
			tab.buildContents(new CreativeModeTab.ItemDisplayParameters(
					FeatureFlags.VANILLA_SET, hasPermissions, helper.getLevel().registryAccess()));
			helper.assertTrue(tab.getDisplayItems().stream().filter(stack -> stack.is(ModItems.WRENCH.get())).count() == 1,
					"the main tab must contain exactly one wrench");
			helper.assertTrue(tab.getSearchTabDisplayItems().stream().filter(stack -> stack.is(ModItems.WRENCH.get())).count() == 1,
					"creative search must contain exactly one wrench");
		}

		helper.succeed();
	}
}
