package mod.chiselsandbits.forge.test;

import java.util.function.Consumer;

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

	private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
			DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);

	public GameTestMod(final IEventBus modBus) {
		FUNCTIONS.register(modBus);
		FUNCTIONS.register("bit_in_world_round_trip", () -> BitInWorldGameTest::bitRoundTrip);
		FUNCTIONS.register("single_block_mutator", () -> WorldMutatorGameTest::writingBitsThroughTheSingleBlockMutator);
		FUNCTIONS.register("wrapping_mutator", () -> WorldMutatorGameTest::wrappingMutatorAddressedBitsAcrossBlockBoundaries);
		FUNCTIONS.register("bit_inventory_insert_grows_stack", () -> BitInventoryGameTest::insertingIntoAnExistingStackGrowsItToItsMaxStack);
		FUNCTIONS.register("bit_inventory_insert_extract_cycle", () -> BitInventoryGameTest::insertingAndThenExtractingDrainsTheStack);
		FUNCTIONS.register("bit_inventory_insert_overflow_rejected", () -> BitInventoryGameTest::insertingBeyondCapacityIsRejected);
		FUNCTIONS.register("bit_inventory_extract_overflow_rejected", () -> BitInventoryGameTest::extractingMoreThanPresentIsRejected);
		FUNCTIONS.register("bit_inventory_states_summed", () -> BitInventoryGameTest::identicalStateBitsAreSummedAcrossSlots);
		FUNCTIONS.register("chisel_mode_sphere", () -> ChiselModeGeometryGameTest::sphere);
		FUNCTIONS.register("chisel_mode_line", () -> ChiselModeGeometryGameTest::line);
		FUNCTIONS.register("chisel_mode_plane", () -> ChiselModeGeometryGameTest::plane);
		FUNCTIONS.register("chisel_mode_cube", () -> ChiselModeGeometryGameTest::cube);
		FUNCTIONS.register("neighborhood_null_producers_air", () -> BlockNeighborhoodBuilderGameTest::buildWithNullProvidersProducesAirAcrossAllDirections);
		FUNCTIONS.register("neighborhood_state_provider", () -> BlockNeighborhoodBuilderGameTest::blockStateProviderSelectsTheTargetedDirection);
		FUNCTIONS.register("mesher_empty_produces_no_faces", () -> MesherGeometryGameTest::mesherEmptyProducesNoFaces);
		FUNCTIONS.register("mesher_single_bit_produces_six_unit_quads", () -> MesherGeometryGameTest::mesherSingleBitProducesSixUnitQuads);
		FUNCTIONS.register("mesher_full_cube_produces_six_merged_planes", () -> MesherGeometryGameTest::mesherFullCubeProducesSixMergedPlanes);
		FUNCTIONS.register("mesher_single_layer_slab_produces_mixed_outer_faces", () -> MesherGeometryGameTest::mesherSingleLayerSlabProducesMixedOuterFaces);
		FUNCTIONS.register("net_clear_bag_gui", () -> NetRegistriesGameTest::clearBagGuiPacketRoundTripsItemStack);
		FUNCTIONS.register("net_neighbor_block_updated", () -> NetRegistriesGameTest::neighborBlockUpdatedPacketRoundTripsFields);
		FUNCTIONS.register("net_add_multi_state_clipboard", () -> NetRegistriesGameTest::addMultiStateItemStackToClipboardPacketRoundTripsSnapshot);
		FUNCTIONS.register("printer_produces_chiseled_block", () -> PrinterGameTest::printerProducesChiseledBlock);
		FUNCTIONS.register("pattern_places_bits_into_empty_space", () -> PatternPlacementGameTest::patternPlacesBitsIntoEmptySpace);
		FUNCTIONS.register("pattern_merge_writes_bits", () -> PatternPlacementGameTest::patternMergeWritesBitsIntoChiseledBlock);
		FUNCTIONS.register("pattern_rejects_plain_block", () -> PatternPlacementGameTest::patternRejectedOnPlainBlock);
		FUNCTIONS.register("light_glowstone_bit_emits_full_emission", () -> LightParityGameTest::glowstoneBitEmitsFullEmissionLevel);
		FUNCTIONS.register("light_stone_bit_blocks_skylight_does_not_block_light", () -> LightParityGameTest::stoneBitBlocksSkylightDoesNotBlockLight);
		FUNCTIONS.register("light_vine_bit_propagates_skylight", () -> LightParityGameTest::vineBitPropagatesSkylight);
		FUNCTIONS.register("config_defaults_match_documented_values", () -> ConfigDefaultsGameTest::configDefaultsMatchDocumentedValues);
		modBus.addListener((Consumer<RegisterGameTestsEvent>) GameTestMod::registerTests);
		NeoForge.EVENT_BUS.addListener((Consumer<ServerStartedEvent>) event ->
				EmptyStructureTemplate.register(event.getServer(), identifier(STRUCTURE)));
	}

	private static void registerTests(final RegisterGameTestsEvent event) {
		final Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
				identifier(ENVIRONMENT),
				new TestEnvironmentDefinition.AllOf()
		);

		registerScene(event, environment, "bit_in_world_round_trip");
		registerScene(event, environment, "single_block_mutator");
		registerScene(event, environment, "wrapping_mutator");
		registerScene(event, environment, "bit_inventory_insert_grows_stack");
		registerScene(event, environment, "bit_inventory_insert_extract_cycle");
		registerScene(event, environment, "bit_inventory_insert_overflow_rejected");
		registerScene(event, environment, "bit_inventory_extract_overflow_rejected");
		registerScene(event, environment, "bit_inventory_states_summed");
		registerScene(event, environment, "chisel_mode_sphere");
		registerScene(event, environment, "chisel_mode_line");
		registerScene(event, environment, "chisel_mode_plane");
		registerScene(event, environment, "chisel_mode_cube");
		registerScene(event, environment, "neighborhood_null_producers_air");
		registerScene(event, environment, "neighborhood_state_provider");
		registerScene(event, environment, "mesher_empty_produces_no_faces");
		registerScene(event, environment, "mesher_single_bit_produces_six_unit_quads");
		registerScene(event, environment, "mesher_full_cube_produces_six_merged_planes");
		registerScene(event, environment, "mesher_single_layer_slab_produces_mixed_outer_faces");
		registerScene(event, environment, "net_clear_bag_gui");
		registerScene(event, environment, "net_neighbor_block_updated");
		registerScene(event, environment, "net_add_multi_state_clipboard");
		registerScene(event, environment, "printer_produces_chiseled_block");
		registerScene(event, environment, "pattern_places_bits_into_empty_space");
		registerScene(event, environment, "pattern_merge_writes_bits");
		registerScene(event, environment, "pattern_rejects_plain_block");
		registerScene(event, environment, "light_glowstone_bit_emits_full_emission");
		registerScene(event, environment, "light_stone_bit_blocks_skylight_does_not_block_light");
		registerScene(event, environment, "light_vine_bit_propagates_skylight");
		registerScene(event, environment, "config_defaults_match_documented_values");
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
