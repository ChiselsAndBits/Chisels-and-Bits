package mod.chiselsandbits.forge.test;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Builds an all-air structure template in memory, sized for the game tests.
 *
 * <p>No structure file is shipped in resources, because resource processing corrupts binary NBT in this build.
 */
final class EmptyStructureTemplate {
	private static final int SIZE = 32;

	private EmptyStructureTemplate() {
		throw new IllegalStateException("Can not instantiate an instance of: EmptyStructureTemplate. This is a utility class");
	}

	static void register(final MinecraftServer server, final Identifier id) {
		final ListTag size = new ListTag();

		for (int axis = 0; axis < 3; axis++) {
			size.add(IntTag.valueOf(SIZE));
		}

		final CompoundTag air = new CompoundTag();
		air.putString("Name", "minecraft:air");

		final ListTag palette = new ListTag();
		palette.add(air);

		final CompoundTag tag = new CompoundTag();
		tag.putInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());
		tag.put("size", size);
		tag.put("palette", palette);
		tag.put("blocks", new ListTag());
		tag.put("entities", new ListTag());

		// 26.4 made StructureTemplate.load static and getOrEmpty non-storing: build the template
		// and store it explicitly, or test placement resolves nothing and fails on tick 0.
		final StructureTemplate template = StructureTemplate.load(server.registryAccess().lookupOrThrow(Registries.BLOCK), tag);
		server.getStructureTemplateManager().store(id, template);
	}
}
