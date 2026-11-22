package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;

/**
 * Proves the Minecraft-booted tier is real: this JVM runs the Minecraft bootstrap, so registries and the
 * mod's own registration are available to tests. Anything that needs this lives in the neoforge test source
 * set, not in core.
 */
class MinecraftBootProbeTest {
	@Test
	void vanillaRegistriesAreBooted() {
		assertNotNull(Blocks.STONE, "Blocks should be initialized in a booted JVM");
		assertTrue(BuiltInRegistries.BLOCK.size() > 0, "The block registry should have entries");
	}

	@Test
	void chiselsAndBitsBlocksAreRegistered() {
		assertNotNull(
				BuiltInRegistries.BLOCK.get(Identifier.fromNamespaceAndPath("chiselsandbits", "bit_storage")),
				"The bit storage block should be registered in a booted environment"
		);
		assertNotNull(
				BuiltInRegistries.BLOCK.get(Identifier.fromNamespaceAndPath("chiselsandbits", "chiseled_block")),
				"The chiseled block should be registered in a booted environment"
		);
	}
}
