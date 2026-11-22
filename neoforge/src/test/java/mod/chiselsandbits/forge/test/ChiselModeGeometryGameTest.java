package mod.chiselsandbits.forge.test;

import static mod.chiselsandbits.forge.test.BitFixtures.toBit;
import static mod.chiselsandbits.forge.test.Levels.placeChiseled;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

import mod.chiselsandbits.api.IRegistry;
import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.blockinformation.BlockInformationEntry;
import mod.chiselsandbits.api.blockinformation.InformationProviderFactory;
import mod.chiselsandbits.api.chiseling.modes.cubed.CubedChiselModeBuilder;
import mod.chiselsandbits.api.chiseling.modes.line.LinedChiselModeBuilder;
import mod.chiselsandbits.api.chiseling.modes.plane.PlaneChiselModeBuilder;
import mod.chiselsandbits.api.chiseling.modes.sphere.SphereChiselModeBuilder;
import mod.chiselsandbits.chiseling.ChiselingContext;
import mod.chiselsandbits.chiseling.ChiselingOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import org.bukkit.event.entity.EntityAnchorEvent.Anchor;  // placeholder - will fix
import net.minecraft.util.annotation.Nullable; // placeholder

/**
 * Verifies that each chisel mode produces the expected bit geometry when a full chiseled block is struck.
 */
public class ChiselModeGeometryGameTest {
	private static final BlockPos BLOCK_POS = new BlockPos(2, 2, 2);
	private static final Vec3 BLOCK_ORIGIN = new Vec3(2, 2, 2);

	public void sphere(final GameTestHelper helper) {
		runGeometry(helper, new SphereChiselModeBuilder().setDiameter(8).createSphereChiselMode(), "sphere_at_8_8");
	}

	public void line(final GameTestHelper helper) {
		runGeometry(helper, new LinedChiselModeBuilder().setBitsPerSide(4).createLinedChiselMode(), "line_at_2_2");
	}

	public void plane(final GameTestHelper helper) {
		runGeometry(helper, new PlaneChiselModeBuilder().setDepth(1).createPlaneChiselMode(), "plane_at_center");
	}

	public void cube(final GameTestHelper helper) {
		runGeometry(helper, new CubedChiselModeBuilder().setBitsPerSide(4).setAligned(true).createCubedChiselMode(), "cube_at_2_2");
	}

	private static void runGeometry(final GameTestHelper helper, final mod.chiselsandbits.api.chiseling.modes.IChiselMode mode, final String caseName) {
		final SimpleSnapshot snapshot = BitFixtures.full(BitFixtures.stone(helper.info()));
	.placeChiseled(helper, BLOCK_POS, snapshot);

		final ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(new Vec3(2.5, 4.0, 2.5));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(2.5, 1.0, 2.5));

		final ChiselingContext context = new ChiselingContext(helper.getLevel(), mode, ChiselingOperation.CHISELING, true, () -> {}, ItemStack.EMPTY, player);
		mode.onLeftClickBy(player, context);

		final Optional<ModBlockPopulator> mutatorOpt = context.getMutator();
		assertNotNull("mutator should be present after chisel click", mutatorOpt.orElse(null));
		final ModBlockPopulator mutator = mutatorOpt.get();

		final Predicate<BlockInformationEntry> stateCheck = context.getStateFilter().map(f -> f::apply).orElse(state -> true);

		final Set<String> bits = new TreeSet<>();
		mutator.stream()
			.filter(stateCheck)
			.filter(info -> !info.getBlockInformation().isAir())
			.forEach(info -> {
				final Vec3 local = info.getStartPoint().subtract(BLOCK_ORIGIN);
				bits.add(toBit(local));
			});

		assertTrue("expected non-empty bit set for " + caseName, !bits.isEmpty());
		Golden.assertMatches(bits, "chisel_modes", caseName);
	}
}
