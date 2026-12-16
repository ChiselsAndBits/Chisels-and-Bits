package mod.chiselsandbits.forge.test;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * Dev-only game test mod.
 *
 * <p>It lives in the test source set, which is attached to the game test and JUnit runs by
 * {@code neoforge/build.gradle} and is never packaged into the release jar. Registration runs on the mod bus
 * when {@code GameTestHooks.isGametestEnabled()} is true, so a normal client or server load never sees these
 * classes.
 */
@Mod(GameTestMod.MOD_ID)
public final class GameTestMod {
	static final String MOD_ID = "chiselsandbits_gametest";

	private static final String ENVIRONMENT = "default";
	private static final String STRUCTURE = "empty_32x32x32";
	private static final int MAX_TICKS = 400;

	/** Set by the {@code -PconfigClamp} game-test gate: the run then loads an out-of-range server config. */
	private static final boolean CONFIG_CLAMP = Boolean.getBoolean("chiselsandbits.config.clamp");

	/** Keys whose assertions read server config values, so they only run with the documented defaults. */
	private static final Set<String> CONFIG_SENSITIVE_KEYS = Set.of(
			"bit_inventory_insert_grows_stack",
			"bit_inventory_insert_extract_cycle",
			"bit_inventory_insert_overflow_rejected",
			"bit_inventory_extract_overflow_rejected",
			"bit_inventory_states_summed",
			"light_glowstone_bit_emits_full_emission",
			"light_stone_bit_blocks_skylight_does_not_block_light",
			"light_vine_bit_propagates_skylight",
			"pickup_absorbs_bit_stack",
			"pickup_overflow_stays_on_ground",
			"pickup_respects_pickup_delay",
			"pickup_respects_target_owner",
			"pickup_refuses_plain_block"
	);

	private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
			DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);

	public GameTestMod(final IEventBus modBus) {
		FUNCTIONS.register(modBus);
		registerFunction("bit_in_world_round_trip", () -> BitInWorldGameTest::bitRoundTrip);
		registerFunction("creative_tab_wrench", () -> CreativeTabGameTest::wrenchAppearsInMainTabAndSearch);
		registerFunction("single_block_mutator", () -> WorldMutatorGameTest::writingBitsThroughTheSingleBlockMutator);
		registerFunction("wrapping_mutator", () -> WorldMutatorGameTest::wrappingMutatorAddressedBitsAcrossBlockBoundaries);
		registerFunction("bit_inventory_insert_grows_stack", () -> BitInventoryGameTest::insertingIntoAnExistingStackGrowsItToItsMaxStack);
		registerFunction("bit_inventory_insert_extract_cycle", () -> BitInventoryGameTest::insertingAndThenExtractingDrainsTheStack);
		registerFunction("bit_inventory_insert_overflow_rejected", () -> BitInventoryGameTest::insertingBeyondCapacityIsRejected);
		registerFunction("bit_inventory_extract_overflow_rejected", () -> BitInventoryGameTest::extractingMoreThanPresentIsRejected);
		registerFunction("bit_inventory_states_summed", () -> BitInventoryGameTest::identicalStateBitsAreSummedAcrossSlots);
		registerFunction("chisel_mode_sphere", () -> ChiselModeGeometryGameTest::sphere);
		registerFunction("chisel_mode_line", () -> ChiselModeGeometryGameTest::line);
		registerFunction("chisel_mode_plane", () -> ChiselModeGeometryGameTest::plane);
		registerFunction("chisel_mode_cube", () -> ChiselModeGeometryGameTest::cube);
		registerFunction("chisel_mode_drawn_line", () -> DrawnAndConnectedChiselModeGameTest::drawnLine);
		registerFunction("chisel_mode_drawn_wall", () -> DrawnAndConnectedChiselModeGameTest::drawnWall);
		registerFunction("chisel_mode_drawn_wall_up", () -> DrawnAndConnectedChiselModeGameTest::drawnWallUp);
		registerFunction("chisel_mode_drawn_cube", () -> DrawnAndConnectedChiselModeGameTest::drawnCube);
		registerFunction("chisel_mode_connected_plane", () -> DrawnAndConnectedChiselModeGameTest::connectedPlane);
		registerFunction("chisel_mode_connected_material", () -> DrawnAndConnectedChiselModeGameTest::connectedMaterial);
		registerFunction("chiseled_rotation_clockwise_90", () -> ChiseledRotationGameTest::rotateClockwise90);
		registerFunction("chiseled_rotation_counterclockwise_90", () -> ChiseledRotationGameTest::rotateCounterclockwise90);
		registerFunction("chiseled_mirror_over_x", () -> ChiseledRotationGameTest::mirrorOverX);
		registerFunction("neighborhood_null_producers_air", () -> BlockNeighborhoodBuilderGameTest::buildWithNullProvidersProducesAirAcrossAllDirections);
		registerFunction("neighborhood_state_provider", () -> BlockNeighborhoodBuilderGameTest::blockStateProviderSelectsTheTargetedDirection);
		registerFunction("mesher_empty_produces_no_faces", () -> MesherGeometryGameTest::mesherEmptyProducesNoFaces);
		registerFunction("mesher_single_bit_produces_six_unit_quads", () -> MesherGeometryGameTest::mesherSingleBitProducesSixUnitQuads);
		registerFunction("mesher_full_cube_produces_six_merged_planes", () -> MesherGeometryGameTest::mesherFullCubeProducesSixMergedPlanes);
		registerFunction("mesher_single_layer_slab_produces_mixed_outer_faces", () -> MesherGeometryGameTest::mesherSingleLayerSlabProducesMixedOuterFaces);
		registerFunction("net_clear_bag_gui", () -> NetRegistriesGameTest::clearBagGuiPacketRoundTripsItemStack);
		registerFunction("net_neighbor_block_updated", () -> NetRegistriesGameTest::neighborBlockUpdatedPacketRoundTripsFields);
		registerFunction("net_add_multi_state_clipboard", () -> NetRegistriesGameTest::addMultiStateItemStackToClipboardPacketRoundTripsSnapshot);
		registerFunction("net_bag_gui_stack", () -> NetRegistriesGameTest::bagGuiStackPacketRoundTripsIndexAndCount);
		registerFunction("net_change_tracker_updated", () -> NetRegistriesGameTest::changeTrackerUpdatedPacketRoundTripsBitChanges);
		registerFunction("net_give_player_pattern", () -> NetRegistriesGameTest::givePlayerPatternPacketRoundTripsSnapshot);
		registerFunction("net_modification_recipes_updated", () -> NetRegistriesGameTest::modificationRecipesPacketRoundTripsOperations);
		registerFunction("net_update_block_entity", () -> NetRegistriesGameTest::updateBlockEntityPacketRoundTripsBlockPosAndLayout);
		registerFunction("printer_produces_chiseled_block", () -> PrinterGameTest::printerProducesChiseledBlock);
		registerFunction("pattern_places_bits_into_empty_space", () -> PatternPlacementGameTest::patternPlacesBitsIntoEmptySpace);
		registerFunction("pattern_merge_writes_bits", () -> PatternPlacementGameTest::patternMergeWritesBitsIntoChiseledBlock);
		registerFunction("pattern_rejects_plain_block", () -> PatternPlacementGameTest::patternRejectedOnPlainBlock);
		registerFunction("light_glowstone_bit_emits_full_emission", () -> LightParityGameTest::glowstoneBitEmitsFullEmissionLevel);
		registerFunction("light_stone_bit_blocks_skylight_does_not_block_light", () -> LightParityGameTest::stoneBitBlocksSkylightDoesNotBlockLight);
		registerFunction("light_vine_bit_propagates_skylight", () -> LightParityGameTest::vineBitPropagatesSkylight);

		if (CONFIG_CLAMP) {
			FUNCTIONS.register("config_clamps_out_of_range_values", () -> ConfigClampGameTest::clampsOutOfRangeValues);
		} else {
			FUNCTIONS.register("config_defaults_match_documented_values", () -> ConfigDefaultsGameTest::configDefaultsMatchDocumentedValues);
		}

		registerFunction("pickup_absorbs_bit_stack", () -> BitPickupGameTest::bitStackIsAbsorbedIntoThePlayerBitInventory);
		registerFunction("pickup_overflow_stays_on_ground", () -> BitPickupGameTest::overflowStaysOnTheGroundWhenTheInventoryIsFull);
		registerFunction("pickup_respects_pickup_delay", () -> BitPickupGameTest::dropWithPickupDelayIsRefused);
		registerFunction("pickup_respects_target_owner", () -> BitPickupGameTest::dropOwnedByAnotherPlayerIsRefused);
		registerFunction("pickup_refuses_plain_block", () -> BitPickupGameTest::plainBlockDropIsRefused);
		modBus.addListener((Consumer<RegisterGameTestsEvent>) GameTestMod::registerTests);
		NeoForge.EVENT_BUS.addListener((Consumer<ServerStartedEvent>) event ->
				EmptyStructureTemplate.register(event.getServer(), identifier(STRUCTURE)));
	}

	private static void registerTests(final RegisterGameTestsEvent event) {
		final Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
				identifier(ENVIRONMENT),
				new TestEnvironmentDefinition.AllOf()
		);

		registerConfigurableScene(event, environment, "bit_in_world_round_trip");
		registerConfigurableScene(event, environment, "creative_tab_wrench");
		registerConfigurableScene(event, environment, "single_block_mutator");
		registerConfigurableScene(event, environment, "wrapping_mutator");
		registerConfigurableScene(event, environment, "bit_inventory_insert_grows_stack");
		registerConfigurableScene(event, environment, "bit_inventory_insert_extract_cycle");
		registerConfigurableScene(event, environment, "bit_inventory_insert_overflow_rejected");
		registerConfigurableScene(event, environment, "bit_inventory_extract_overflow_rejected");
		registerConfigurableScene(event, environment, "bit_inventory_states_summed");
		registerConfigurableScene(event, environment, "chisel_mode_sphere");
		registerConfigurableScene(event, environment, "chisel_mode_line");
		registerConfigurableScene(event, environment, "chisel_mode_plane");
		registerConfigurableScene(event, environment, "chisel_mode_cube");
		registerConfigurableScene(event, environment, "chisel_mode_drawn_line");
		registerConfigurableScene(event, environment, "chisel_mode_drawn_wall");
		registerConfigurableScene(event, environment, "chisel_mode_drawn_wall_up");
		registerConfigurableScene(event, environment, "chisel_mode_drawn_cube");
		registerConfigurableScene(event, environment, "chisel_mode_connected_plane");
		registerConfigurableScene(event, environment, "chisel_mode_connected_material");
		registerConfigurableScene(event, environment, "chiseled_rotation_clockwise_90");
		registerConfigurableScene(event, environment, "chiseled_rotation_counterclockwise_90");
		registerConfigurableScene(event, environment, "chiseled_mirror_over_x");
		registerConfigurableScene(event, environment, "neighborhood_null_producers_air");
		registerConfigurableScene(event, environment, "neighborhood_state_provider");
		registerConfigurableScene(event, environment, "mesher_empty_produces_no_faces");
		registerConfigurableScene(event, environment, "mesher_single_bit_produces_six_unit_quads");
		registerConfigurableScene(event, environment, "mesher_full_cube_produces_six_merged_planes");
		registerConfigurableScene(event, environment, "mesher_single_layer_slab_produces_mixed_outer_faces");
		registerConfigurableScene(event, environment, "net_clear_bag_gui");
		registerConfigurableScene(event, environment, "net_neighbor_block_updated");
		registerConfigurableScene(event, environment, "net_add_multi_state_clipboard");
		registerConfigurableScene(event, environment, "net_bag_gui_stack");
		registerConfigurableScene(event, environment, "net_change_tracker_updated");
		registerConfigurableScene(event, environment, "net_give_player_pattern");
		registerConfigurableScene(event, environment, "net_modification_recipes_updated");
		registerConfigurableScene(event, environment, "net_update_block_entity");
		registerConfigurableScene(event, environment, "printer_produces_chiseled_block");
		registerConfigurableScene(event, environment, "pattern_places_bits_into_empty_space");
		registerConfigurableScene(event, environment, "pattern_merge_writes_bits");
		registerConfigurableScene(event, environment, "pattern_rejects_plain_block");
		registerConfigurableScene(event, environment, "light_glowstone_bit_emits_full_emission");
		registerConfigurableScene(event, environment, "light_stone_bit_blocks_skylight_does_not_block_light");
		registerConfigurableScene(event, environment, "light_vine_bit_propagates_skylight");
		registerConfigurableScene(event, environment, "pickup_absorbs_bit_stack");
		registerConfigurableScene(event, environment, "pickup_overflow_stays_on_ground");
		registerConfigurableScene(event, environment, "pickup_respects_pickup_delay");
		registerConfigurableScene(event, environment, "pickup_respects_target_owner");

		if (CONFIG_CLAMP) {
			registerScene(event, environment, "config_clamps_out_of_range_values");
		} else {
			registerScene(event, environment, "config_defaults_match_documented_values");
		}
	}

	private static void registerFunction(final String name, final Supplier<Consumer<GameTestHelper>> factory) {
		if (!CONFIG_CLAMP || !CONFIG_SENSITIVE_KEYS.contains(name)) {
			FUNCTIONS.register(name, factory);
		}
	}

	private static void registerConfigurableScene(
			final RegisterGameTestsEvent event,
			final Holder<TestEnvironmentDefinition<?>> environment,
			final String name
	) {
		if (!CONFIG_CLAMP || !CONFIG_SENSITIVE_KEYS.contains(name)) {
			registerScene(event, environment, name);
		}
	}

	private static void registerScene(
			final RegisterGameTestsEvent event,
			final Holder<TestEnvironmentDefinition<?>> environment,
			final String name
	) {
		event.registerTest(
				identifier(name),
				new FunctionGameTestInstance(
						ResourceKey.create(Registries.TEST_FUNCTION, identifier(name)),
						new TestData<>(environment, identifier(STRUCTURE), MAX_TICKS, 0, true)
				)
		);
	}

	private static Identifier identifier(final String name) {
		return Identifier.fromNamespaceAndPath(MOD_ID, name);
	}
}
