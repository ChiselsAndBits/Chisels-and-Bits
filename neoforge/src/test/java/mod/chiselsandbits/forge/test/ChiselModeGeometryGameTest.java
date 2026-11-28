package mod.chiselsandbits.forge.test;

import static mod.chiselsandbits.forge.test.BitFixtures.toBit;
import static mod.chiselsandbits.forge.test.Levels.placeChiseled;

import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

import mod.chiselsandbits.api.chiseling.ChiselingOperation;
import mod.chiselsandbits.api.chiseling.mode.IChiselMode;
import mod.chiselsandbits.api.multistate.accessor.IStateEntryInfo;
import mod.chiselsandbits.api.multistate.mutator.world.IWorldAreaMutator;
import mod.chiselsandbits.chiseling.ChiselingContext;
import mod.chiselsandbits.chiseling.modes.cubed.CubedChiselModeBuilder;
import mod.chiselsandbits.chiseling.modes.line.LinedChiselModeBuilder;
import mod.chiselsandbits.chiseling.modes.plane.PlaneChiselModeBuilder;
import mod.chiselsandbits.chiseling.modes.sphere.SphereChiselModeBuilder;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Chisel mode geometry: each mode, aimed at a full stone block from above, must select the exact bit set it
 * defines. The selected sets are recorded as golden files under {@code golden/chisel_modes/}.
 */
public final class ChiselModeGeometryGameTest {
	private static final BlockPos BLOCK_POS = new BlockPos(2, 2, 2);
	private static final Vec3 BLOCK_ORIGIN = Vec3.atLowerCornerOf(BLOCK_POS);

	static void sphere(final GameTestHelper helper) {
		runGeometry(helper, new SphereChiselModeBuilder().setDiameter(8).createSphereChiselMode(), "sphere_at_8_8");
	}

	static void line(final GameTestHelper helper) {
		runGeometry(helper, new LinedChiselModeBuilder().setBitsPerSide(4).createLinedChiselMode(), "line_at_2_2");
	}

	static void plane(final GameTestHelper helper) {
		runGeometry(helper, new PlaneChiselModeBuilder().setDepth(1).createPlaneChiselMode(), "plane_at_center");
	}

	static void cube(final GameTestHelper helper) {
		runGeometry(helper, new CubedChiselModeBuilder().setBitsPerSide(4).setAligned(true).createCubedChiselMode(), "cube_at_2_2");
	}

	private static void runGeometry(final GameTestHelper helper, final IChiselMode mode, final String caseName) {
		final SimpleSnapshot snapshot = BitFixtures.empty();

		for (int x = 0; x < BitFixtures.BITS; ++x) {
			for (int y = 0; y < BitFixtures.BITS; ++y) {
				for (int z = 0; z < BitFixtures.BITS; ++z) {
					if (x != 0 || y != 0 || z != 0) {
						BitFixtures.set(snapshot, x, y, z, BitFixtures.stone());
					}
				}
			}
		}

		placeChiseled(helper, BLOCK_POS, snapshot);

		final ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.CREATIVE);
		final Vec3 blockCenter = Vec3.atCenterOf(helper.absolutePos(BLOCK_POS));
		player.setPos(blockCenter.x, blockCenter.y + 2.0, blockCenter.z);
		player.forceSetRotation(0.0f, true, 90.0f, true);

		helper.runAfterDelay(1L, () -> {
			final ChiselingContext context = new ChiselingContext(
					helper.getLevel(),
					mode,
					ChiselingOperation.CHISELING,
					true,
					() -> { },
					ItemStack.EMPTY,
					player
			);

			mode.onLeftClickBy(player, context);
			final Vec3 origin = Vec3.atLowerCornerOf(helper.absolutePos(BLOCK_POS));

			final Optional<IWorldAreaMutator> mutator = context.getMutator();

			if (mutator.isEmpty()) {
				helper.fail("the chisel context for " + caseName + " produced no mutator");
				return;
			}

			final IWorldAreaMutator area = mutator.get();
			final Predicate<IStateEntryInfo> stateFilter = context.getStateFilter()
					.map(f -> f.apply(area))
					.orElse(state -> true);

			final Set<String> bits = new TreeSet<>();
			area.inWorldStream()
					.filter(stateFilter)
					.filter(info -> !info.getBlockInformation().isAir())
					.forEach(info -> bits.add(toBit(info.getInWorldStartPoint().subtract(origin))));

			if (bits.isEmpty()) {
				helper.fail("expected a non-empty bit set for " + caseName + ", the mode selected nothing");
				return;
			}

			Golden.assertMatches(bits, "chisel_modes", caseName);
			helper.succeed();
		});
	}
}
