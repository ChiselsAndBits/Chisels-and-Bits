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
import mod.chiselsandbits.api.util.RayTracingUtils;
import mod.chiselsandbits.api.util.VectorUtils;
import mod.chiselsandbits.chiseling.ChiselingContext;
import mod.chiselsandbits.chiseling.modes.connected.material.ConnectedMaterialChiselingModeBuilder;
import mod.chiselsandbits.chiseling.modes.connected.plane.ConnectedPlaneChiselingModeBuilder;
import mod.chiselsandbits.chiseling.modes.draw.DrawnCubeChiselModeBuilder;
import mod.chiselsandbits.chiseling.modes.draw.DrawnLineChiselModeBuilder;
import mod.chiselsandbits.chiseling.modes.draw.DrawnWallChiselModeBuilder;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.registrars.ModMetadataKeys;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Geometry for the modes that need more than one click (drawn line, wall, cube) and for the flood-fill modes
 * (connected plane, connected material). The selected bit sets are recorded as golden files under
 * {@code golden/chisel_modes/}.
 */
public final class DrawnAndConnectedChiselModeGameTest {
	private static final BlockPos BLOCK_POS = new BlockPos(2, 2, 2);

	static void drawnLine(final GameTestHelper helper) {
		runMode(
				helper,
				new DrawnLineChiselModeBuilder()
						.setDisplayName(Component.literal("drawn line"))
						.setMultiLineDisplayName(Component.literal("drawn line"))
						.setIconName(Identifier.fromNamespaceAndPath("chiselsandbits", "drawn_line"))
						.createDrawnLineChiselMode(),
				nearFullStone(),
				top(8, 8),
				top(12, 8),
				"drawn_line_x8_to_x12"
		);
	}

	/**
	 * The wall filter turns the drag delta into a horizontal magnitude plus a vertical height, so a purely vertical
	 * drag collapses to a single column. The drag therefore runs diagonally over the south face: anchor bit
	 * {@code 8,11,15}, target bit {@code 12,5,15}. The extension (width 3, extruded along X) is clipped by the
	 * mutator box, leaving the wall face between the two anchors.
	 */
	static void drawnWall(final GameTestHelper helper) {
		runMode(
				helper,
				new DrawnWallChiselModeBuilder()
						.setDisplayName(Component.literal("drawn wall"))
						.setMultiLineDisplayName(Component.literal("drawn wall"))
						.setIconName(Identifier.fromNamespaceAndPath("chiselsandbits", "drawn_wall"))
						.setWidth(3)
						.createDrawnWallChiselMode(),
				nearFullStone(),
				south(8, 8),
				south(12, 5),
				"drawn_wall_x8_to_x12_height_6"
		);
	}

	/**
	 * The same wall dragged upward: anchor bit {@code 12,6,15}, target bit {@code 8,12,15}, so the recorded vertical
	 * height is positive and the wall spans the rows {@code 6} to {@code 11}.
	 */
	static void drawnWallUp(final GameTestHelper helper) {
		runMode(
				helper,
				new DrawnWallChiselModeBuilder()
						.setDisplayName(Component.literal("drawn wall up"))
						.setMultiLineDisplayName(Component.literal("drawn wall up"))
						.setIconName(Identifier.fromNamespaceAndPath("chiselsandbits", "drawn_wall"))
						.setWidth(3)
						.createDrawnWallChiselMode(),
				nearFullStone(),
				south(12, 6),
				south(8, 12),
				"drawn_wall_up_x12_to_x8_height_6"
		);
	}

	static void drawnCube(final GameTestHelper helper) {
		runMode(
				helper,
				new DrawnCubeChiselModeBuilder()
						.setDisplayName(Component.literal("drawn cube"))
						.setMultiLineDisplayName(Component.literal("drawn cube"))
						.setIconName(Identifier.fromNamespaceAndPath("chiselsandbits", "drawn_cube"))
						.createDrawnCubeChiselMode(),
				nearFullStone(),
				top(8, 8),
				top(12, 12),
				"drawn_cube_x8_z8_to_x12_z12"
		);
	}

	static void connectedPlane(final GameTestHelper helper) {
		runMode(
				helper,
				new ConnectedPlaneChiselingModeBuilder()
						.setDepth(2)
						.setDisplayName(Component.literal("connected plane"))
						.setMultiLineDisplayName(Component.literal("connected plane"))
						.setIconName(Identifier.fromNamespaceAndPath("chiselsandbits", "connected_plane"))
						.createConnectedPlaneChiselingMode(),
				verticalColumn(),
				top(8, 8),
				null,
				"connected_plane_column_depth_2"
		);
	}

	static void connectedMaterial(final GameTestHelper helper) {
		runMode(
				helper,
				new ConnectedMaterialChiselingModeBuilder()
						.setDepth(2)
						.setDisplayName(Component.literal("connected material"))
						.setMultiLineDisplayName(Component.literal("connected material"))
						.setIconName(Identifier.fromNamespaceAndPath("chiselsandbits", "connected_material"))
						.createConnectedMaterialChiselingMode(),
				verticalColumn(),
				top(8, 8),
				null,
				"connected_material_column"
		);
	}

	/**
	 * Stone everywhere except the bit at {@code 0,0,0}: a fully uniform seed converts the chiseled block back to
	 * stone when the last bit is removed, so every seed leaves one hole.
	 */
	private static SimpleSnapshot nearFullStone() {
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

		return snapshot;
	}

	/**
	 * Stone column at {@code x=8,z=8} for every {@code y}, plus the single bit at {@code 9,15,8}: flood fill from
	 * the top center reaches the column (unbounded depth) and one sideways neighbour, and nothing else.
	 */
	private static SimpleSnapshot verticalColumn() {
		final SimpleSnapshot snapshot = BitFixtures.empty();

		for (int y = 0; y < BitFixtures.BITS; ++y) {
			BitFixtures.set(snapshot, 8, y, 8, BitFixtures.stone());
		}

		BitFixtures.set(snapshot, 9, 15, 8, BitFixtures.stone());

		return snapshot;
	}

	/** The eye position, the aim point and the bit a click must hit, all in block-local coordinates. */
	private record Aim(Vec3 target, Vec3 eye, Vec3i expectedBit) { }

	/** A click on the top face of the bit at {@code x,z}, with the eye hovering 1 block above the face center. */
	private static Aim top(final int x, final int z) {
		final Vec3 target = new Vec3((x + 0.5) / BitFixtures.BITS, 1.0, (z + 0.5) / BitFixtures.BITS);
		return new Aim(target, target.add(0.0, 1.0, 0.0), new Vec3i(x, BitFixtures.BITS, z));
	}

	/** A click on the south face of the bit at {@code x,y}, with the eye standing 1 block south of the face center. */
	private static Aim south(final int x, final int y) {
		final Vec3 target = new Vec3((x + 0.5) / BitFixtures.BITS, (y + 0.5) / BitFixtures.BITS, 1.0);
		return new Aim(target, target.add(0.0, 0.0, 1.0), new Vec3i(x, y, BitFixtures.BITS));
	}

	/**
	 * Moves the player's eye to {@code eyeLocal} (block-local), aims at {@code aim.target()} and checks the resulting
	 * ray trace, so a geometry mismatch reports the observed hit in block-local coordinates. Rotation is snapped to
	 * its old values and the head yaw is set explicitly: {@code RayTracingUtils.rayTracePlayer} traces from the
	 * partial-tick eye and head yaw, which a mock player only advances while ticking.
	 */
	private static String probe(
			final ServerPlayer player,
			final Vec3 origin,
			final Aim aim,
			final String label
	) {
		player.setPos(
				origin.x + aim.eye().x,
				origin.y + aim.eye().y - player.getEyeHeight(),
				origin.z + aim.eye().z
		);
		player.setOldPosAndRot();

		final Vec3 delta = aim.target().subtract(aim.eye());
		final double horizontal = Math.sqrt(delta.x() * delta.x() + delta.z() * delta.z());

		player.setYRot((float) Math.toDegrees(Math.atan2(-delta.x(), delta.z())));
		player.setXRot((float) Math.toDegrees(Math.atan2(-delta.y(), horizontal)));
		player.setYHeadRot(player.getYRot());
		player.yHeadRotO = player.getYRot();
		player.setOldRot();

		final HitResult hit = RayTracingUtils.rayTracePlayer(player);

		if (hit.getType() != HitResult.Type.BLOCK) {
			return label + " hit no block, eyeLocal=" + aim.eye() + ", aimLocal=" + aim.target()
					+ ", eyeAbs=" + player.getEyePosition() + ", look=" + player.getLookAngle()
					+ ", headYaw=" + player.getYHeadRot();
		}

		final BlockHitResult blockHit = (BlockHitResult) hit;
		final Vec3 local = blockHit.getLocation().subtract(origin);
		final Vec3i bit = VectorUtils.toInteger(local.x() * 16, local.y() * 16, local.z() * 16);

		if (!bit.equals(aim.expectedBit())) {
			return label + " hit bit " + bit + " on face " + blockHit.getDirection()
					+ " at local " + local + ", expected " + aim.expectedBit() + ", eyeLocal=" + aim.eye();
		}

		return null;
	}

	private static void runMode(
			final GameTestHelper helper,
			final IChiselMode mode,
			final SimpleSnapshot seed,
			final Aim firstAim,
			final Aim secondAim,
			final String caseName
	) {
		placeChiseled(helper, BLOCK_POS, seed);

		final ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.CREATIVE);

		final Vec3 origin = Vec3.atLowerCornerOf(helper.absolutePos(BLOCK_POS));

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

			final String firstProblem = probe(player, origin, firstAim, "first click");

			if (firstProblem != null) {
				helper.fail(firstProblem);
				return;
			}

			mode.onLeftClickBy(player, context);

			if (secondAim == null) {
				record(helper, context, origin, caseName);
				return;
			}

			helper.runAfterDelay(1L, () -> {
				final String secondProblem = probe(player, origin, secondAim, "second click");

				if (secondProblem != null) {
					helper.fail(secondProblem);
					return;
				}

				mode.onStoppedLeftClicking(player, context);
				record(helper, context, origin, caseName);
			});
		});
	}

	private static void record(
			final GameTestHelper helper,
			final ChiselingContext context,
			final Vec3 origin,
			final String caseName
	) {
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
			helper.fail("expected a non-empty bit set for " + caseName
					+ ", anchor=" + context.getMetadata(ModMetadataKeys.ANCHOR.get())
					+ ", box=" + area.getBoundingBox()
					+ ", stream=" + area.inWorldStream().count()
					+ ", filtered=" + area.inWorldStream().filter(stateFilter).count());
			return;
		}

		Golden.assertMatches(bits, "chisel_modes", caseName);
		helper.succeed();
	}
}
