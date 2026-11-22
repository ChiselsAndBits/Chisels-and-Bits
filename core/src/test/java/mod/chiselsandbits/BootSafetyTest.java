package mod.chiselsandbits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Records which in-scope core classes load on a plain JVM, with no Minecraft boot.
 *
 * <p>A class that loads here can be tested in this source set. A class that fails is not untestable: it
 * belongs to the Minecraft-booted tier (neoforge testJunit), whose JVM runs
 * {@code SharedConstants.tryDetectVersion()} and {@code Bootstrap.bootStrap()} before tests. The criterion is
 * reaching a registry during static initialization, not importing a {@code net.minecraft} type.
 *
 * <p>The report is written to {@code build/reports/boot-safety.md}, so the tier split is a measured artifact.
 */
class BootSafetyTest {
	private static final List<String> IN_SCOPE_PACKAGES = List.of(
			"mod.chiselsandbits.utils.",
			"mod.chiselsandbits.aabb.",
			"mod.chiselsandbits.serialization.",
			"mod.chiselsandbits.config.",
			"mod.chiselsandbits.command.",
			"mod.chiselsandbits.permissions.",
			"mod.chiselsandbits.storage.",
			"mod.chiselsandbits.multistate.",
			"mod.chiselsandbits.chiseling.",
			"mod.chiselsandbits.voxelshape.",
			"mod.chiselsandbits.client.model.meshing.",
			"mod.chiselsandbits.inventory.bit.",
			"mod.chiselsandbits.network.",
			"mod.chiselsandbits.block.",
			"mod.chiselsandbits.logic.",
			"mod.chiselsandbits.neighborhood.",
			"mod.chiselsandbits.container.",
			"mod.chiselsandbits.item."
	);

	private static final List<String> TIER_A = List.of(
			"mod.chiselsandbits.utils.CompressionUtils",
			"mod.chiselsandbits.utils.AABBUtils",
			"mod.chiselsandbits.utils.DirectionUtils",
			"mod.chiselsandbits.utils.VoxelShapeUtils",
			"mod.chiselsandbits.utils.BitInventoryUtils",
			"mod.chiselsandbits.utils.CommandUtils",
			"mod.chiselsandbits.aabb.AABBCompressor",
			"mod.chiselsandbits.serialization.CompressedDataFindingCodec",
			"mod.chiselsandbits.command.ScanType",
			"mod.chiselsandbits.command.CommandManager",
			"mod.chiselsandbits.permissions.PermissionHandler",
			"mod.chiselsandbits.config.CommonConfiguration",
			"mod.chiselsandbits.config.ServerConfiguration",
			"mod.chiselsandbits.config.ClientConfiguration",
			"mod.chiselsandbits.inventory.bit.AbstractBitInventory",
			"mod.chiselsandbits.inventory.bit.SlottedBitInventory",
			"mod.chiselsandbits.inventory.bit.PlayerBitInventory",
			"mod.chiselsandbits.inventory.bit.ContainerBitInventory",
			"mod.chiselsandbits.network.NetworkChannel",
			"mod.chiselsandbits.network.packets.ModPacket",
			"mod.chiselsandbits.client.model.meshing.GreedyMeshBuilder",
			"mod.chiselsandbits.chiseling.modes.sphere.SphereChiselMode",
			"mod.chiselsandbits.multistate.snapshot.MultiBlockMultiStateSnapshot",
			"mod.chiselsandbits.voxelshape.VoxelShapeCalculator"
	);

	private static final List<String> TIER_B = List.of(
			"mod.chiselsandbits.aabb.AABBManager",
			"mod.chiselsandbits.block.BitStorageBlock",
			"mod.chiselsandbits.block.entities.ChiseledBlockEntity",
			"mod.chiselsandbits.config.ChiselsAndBitsConfiguration",
			"mod.chiselsandbits.item.bit.BitItem",
			"mod.chiselsandbits.multistate.mutator.ChiselAdaptingWorldMutator",
			"mod.chiselsandbits.multistate.snapshot.SimpleSnapshot",
			"mod.chiselsandbits.voxelshape.VoxelShapeManager"
	);

	private static final Path REPORT = Path.of("build", "reports", "boot-safety.md");

	@Test
	void recordsWhichInScopeClassesLoadWithoutAMinecraftBoot() throws IOException {
		final Map<String, String> outcome = loadInScopeClasses();

		Files.createDirectories(REPORT.getParent());
		Files.writeString(REPORT, render(outcome), StandardCharsets.UTF_8);

		assertFalse(outcome.isEmpty(), "The in-scope package list matched no source files");
	}

	@Test
	void registryBackedClassesAreNotTestableOnAPlainJvm() {
		final List<String> rejected = new ArrayList<>();

		loadInScopeClasses().entrySet().forEach(entry -> {
			if (!"loads".equals(entry.getValue())) {
				rejected.add(entry.getKey());
			}
		});

		assertFalse(rejected.isEmpty(), "Expected registry-backed classes to fail on a plain JVM, so the tier split is real");
	}

	@Test
	void theMeasuredClassificationMatchesTheTierSplit() {
		final Map<String, String> outcome = loadInScopeClasses();

		TIER_A.forEach(className -> assertEquals(
				"loads",
				outcome.get(className),
				className + " must stay testable on a plain JVM"
		));
		TIER_B.forEach(className -> assertNotEquals(
				"loads",
				outcome.get(className),
				className + " needs the Minecraft-booted tier"
		));
	}

	private static Map<String, String> loadInScopeClasses() {
		final Map<String, String> outcome = new LinkedHashMap<>();

		for (final String className : inScopeClassNames()) {
			outcome.put(className, loadOutcome(className));
		}

		return outcome;
	}

	private static String loadOutcome(final String className) {
		try {
			Class.forName(className);
			return "loads";
		} catch (final ExceptionInInitializerError error) {
			final Throwable cause = error.getCause();
			return "static init failed: " + (cause == null ? error.getMessage() : cause.getClass().getSimpleName() + " " + cause.getMessage());
		} catch (final LinkageError error) {
			return "linkage failed: " + error.getClass().getSimpleName() + " " + error.getMessage();
		} catch (final ReflectiveOperationException error) {
			return "not found: " + error.getClass().getSimpleName();
		}
	}

	private static List<String> inScopeClassNames() {
		final Path root = Path.of("src", "main", "java");

		try (var paths = Files.walk(root)) {
			return paths
					.filter(path -> path.toString().endsWith(".java"))
					.map(path -> root.relativize(path).toString().replace('/', '.').replace(".java", ""))
					.filter(name -> IN_SCOPE_PACKAGES.stream().anyMatch(name::startsWith))
					.sorted()
					.toList();
		} catch (final IOException e) {
			throw new IllegalStateException("Can not enumerate in-scope sources under " + root, e);
		}
	}

	private static String render(final Map<String, String> outcome) {
		final StringBuilder builder = new StringBuilder();
		builder.append("# Boot safety, measured on a plain JVM in :core:test\n\n");
		builder.append("Each in-scope class is loaded with {@code Class.forName} and no Minecraft boot. ");
		builder.append("`loads` means it can be tested in {@code core/src/test}; every other result means the class ");
		builder.append("needs the Minecraft-booted tier (`:neoforge:testJunit`).\n\n");
		builder.append("| Class | Result |\n|---|---|\n");
		outcome.forEach((className, result) -> builder.append("| `").append(className).append("` | ").append(result).append(" |\n"));
		return builder.toString();
	}
}
