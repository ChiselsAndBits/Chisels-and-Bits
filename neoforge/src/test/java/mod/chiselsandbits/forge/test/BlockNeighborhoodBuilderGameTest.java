package mod.chiselsandbits.forge.test;

import java.util.function.Function;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.neighborhood.IBlockNeighborhood;
import mod.chiselsandbits.neighborhood.BlockNeighborhoodBuilder;

import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Game tests for {@link BlockNeighborhoodBuilder}: the neighborhood-set mapping it performs when a block-state
 * provider is supplied versus none. Every assertion compares measured per-direction state, so expected layouts are
 * data rather than code.
 */
public final class BlockNeighborhoodBuilderGameTest {
	private static final Direction[] CANONICAL = {Direction.DOWN, Direction.UP, Direction.NORTH,
			Direction.SOUTH, Direction.EAST, Direction.WEST};

	static void buildWithNullProvidersProducesAirAcrossAllDirections(GameTestHelper helper) {
		final IBlockNeighborhood neighborhood = BlockNeighborhoodBuilder.getInstance().build(null, null);

		for (final Direction direction : CANONICAL) {
			if (!neighborhood.getBlockInformation(direction).isAir()) {
				helper.fail("measured contract BUG: build(null, null) must yield AIR for every direction");
				return;
			}

			if (neighborhood.getAreaAccessor(direction) != null) {
				helper.fail("measured contract BUG: build(null, null) must yield no area accessor for any direction");
				return;
			}
		}

		helper.succeed();
	}

	static void blockStateProviderSelectsTheTargetedDirection(GameTestHelper helper) {
		final Function<Direction, BlockInformation> stateProvider = direction -> direction == Direction.UP
				? BitFixtures.stone()
				: BitFixtures.air();

		final IBlockNeighborhood neighborhood = BlockNeighborhoodBuilder.getInstance()
				.build(stateProvider, null);

		if (!neighborhood.getBlockInformation(Direction.UP).isAir()) {
			helper.fail("measured contract BUG: the provider's UP state (stone) was not selected");
			return;
		}

		for (final Direction direction : CANONICAL) {
			if (direction == Direction.UP) {
				continue;
			}

			if (!neighborhood.getBlockInformation(direction).isAir()) {
				helper.fail("measured contract BUG: every non-UP direction must remain AIR");
				return;
			}

			if (neighborhood.getAreaAccessor(direction) != null) {
				helper.fail("measured contract BUG: a null accessor provider must leave accessors empty");
				return;
			}
		}

		helper.succeed();
	}
}
