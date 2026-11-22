package mod.chiselsandbits.forge.test;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.api.multistate.snapshot.IMultiStateSnapshot;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.registrars.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * World-side helpers: place a fixture layout into a real chiseled block and read the result back as
 * the canonical bit-set used by {@link Golden}.
 */
public final class Levels {
	private Levels() {
		throw new IllegalStateException("Can not instantiate an instance of: Levels.This is a utility class");
	}

	public static ChiseledBlockEntity placeChiseled(
			final GameTestHelper helper,
			final BlockPos pos,
			final SimpleSnapshot snapshot
	) {
		helper.setBlock(pos, ModBlocks.CHISELED_BLOCK.get().defaultBlockState());

		final ChiseledBlockEntity entity = helper.getBlockEntity(pos, ChiseledBlockEntity.class);
		entity.initializeWith(BlockInformation.AIR);

		snapshot.stream().forEach(entry -> {
			if (!entry.getBlockInformation().isAir()) {
				try {
					entity.setInAreaTarget(entry.getBlockInformation(), entry.getStartPoint());
				} catch (final SpaceOccupiedException e) {
					throw new IllegalStateException(
							"bit at " + BitFixtures.toBit(entry.getStartPoint()) + " collided while placing",
							e
					);
				}
			}
		});

		return entity;
	}

	public static Set<String> bitsOf(final IMultiStateSnapshot snapshot) {
		final Set<String> bits = new TreeSet<>();

		snapshot.stream().forEach(entry -> {
			if (!entry.getBlockInformation().isAir()) {
				bits.add(BitFixtures.toBit(entry.getStartPoint()));
			}
		});

		return bits;
	}

	public static void assertBitsEqual(
			final GameTestHelper helper,
			final Collection<String> expected,
			final Collection<String> actual,
			final String label
	) {
		final Set<String> sortedExpected = new TreeSet<>(expected);
		final Set<String> sortedActual = new TreeSet<>(actual);

		if (!sortedExpected.equals(sortedActual)) {
			helper.fail(label + ": expected " + sortedExpected + " but world holds " + sortedActual);
		}
	}
}
