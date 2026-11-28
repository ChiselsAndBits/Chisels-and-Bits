package mod.chiselsandbits.forge.test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

/**
 * Golden files: recorded expectations stored as JSON arrays of {@code "x,y,z"} bit coordinates under
 * {@code neoforge/src/test/resources/golden/<suite>/<case>.json}.
 *
 * <p>A missing golden file is created from the current behaviour and the assertion passes with a
 * {@code GOLDEN-CREATED} line in the log, so a suite records its baseline on first run. Once a file exists,
 * any divergence fails the test: parity assertions become data, not code.
 */
public final class Golden {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private Golden() {
		throw new IllegalStateException("Can not instantiate an instance of: Golden.This is a utility class");
	}

	public static void assertMatches(final Collection<String> bits, final String suite, final String caseName) {
		final Path file = goldenFile(suite, caseName);
		final List<String> actual = new TreeSet<>(bits).stream().sorted().toList();

		if (!Files.exists(file)) {
			write(file, actual);
			System.out.println("GOLDEN-CREATED " + file + " with " + actual.size() + " entries");
			return;
		}

		final List<String> golden = read(file);

		if (!golden.equals(actual)) {
			throw new AssertionError(
					"golden mismatch for " + suite + "/" + caseName
							+ ": recorded " + golden.size() + " entries, first difference "
							+ firstDifference(golden, actual)
			);
		}
	}

	public static List<String> read(final String suite, final String caseName) {
		return read(goldenFile(suite, caseName));
	}

	private static Path goldenFile(final String suite, final String caseName) {
		final Path moduleRoot = moduleRoot();

		return moduleRoot
				.resolve("src").resolve("test").resolve("resources").resolve("golden")
				.resolve(suite).resolve(caseName + ".json");
	}

	private static Path moduleRoot() {
		try {
			// The game-test classpath is not under {@code <module>/build/classes}, so the module root is found
			// by walking up to the repo root (marked by {@code gradle.properties}) and entering the neoforge module.
			Path dir = Path.of(Golden.class.getProtectionDomain().getCodeSource().getLocation().toURI());

			while (dir != null && !Files.isRegularFile(dir.resolve("gradle.properties"))) {
				dir = dir.getParent();
			}

			return dir.resolve("neoforge");
		} catch (final Exception e) {
			throw new IllegalStateException("Can not locate the module root from " + Golden.class, e);
		}
	}

	private static List<String> read(final Path file) {
		try {
			final String content = Files.readString(file, StandardCharsets.UTF_8);

			return GSON.fromJson(content, TypeToken.getParameterized(List.class, String.class).getType());
		} catch (final IOException e) {
			throw new IllegalStateException("Can not read golden file " + file, e);
		}
	}

	private static void write(final Path file, final List<String> bits) {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(bits), StandardCharsets.UTF_8);
		} catch (final IOException e) {
			throw new IllegalStateException("Can not write golden file " + file, e);
		}
	}

	private static String firstDifference(final List<String> golden, final List<String> actual) {
		final int shared = Math.min(golden.size(), actual.size());

		for (int index = 0; index < shared; index++) {
			if (!golden.get(index).equals(actual.get(index))) {
				return "recorded " + golden.get(index) + " vs current " + actual.get(index);
			}
		}

		return "recorded " + golden.size() + " entries vs current " + actual.size();
	}
}
