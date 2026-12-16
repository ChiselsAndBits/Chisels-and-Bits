package mod.chiselsandbits.client.render;

import java.util.function.Function;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

public enum ModRenderTypes {
	CHISEL_PREVIEW_INSIDE_BLOCKS(Internal.PREVIEW_INSIDE_BLOCKS),
	CHISEL_PREVIEW_OUTSIDE_BLOCKS(Internal.PREVIEW_OUTSIDE_BLOCKS),
	WIREFRAME_LINES(Internal.WIREFRAME),
	WIREFRAME_LINES_ALWAYS(Internal.WIREFRAME_ALWAYS),
	GHOST_BLOCK_PREVIEW(Internal.GHOST_BLOCK.apply(TextureAtlas.LOCATION_BLOCKS)),
	GHOST_BLOCK_PREVIEW_GREATER(Internal.GHOST_BLOCK_ALWAYS.apply(TextureAtlas.LOCATION_BLOCKS)),
	GHOST_BLOCK_COLORED_PREVIEW(Internal.GHOST_BLOCK_COLORED),
	GHOST_BLOCK_COLORED_PREVIEW_ALWAYS(Internal.GHOST_BLOCK_COLORED_ALWAYS);

	private final Supplier<RenderType> typeSupplier;

	ModRenderTypes(final Supplier<RenderType> typeSupplier) {
		this.typeSupplier = typeSupplier;
	}

	public RenderType get() {
		return typeSupplier.get();
	}

	private static class Internal {
		private static RenderPipeline.Builder oitLines() {
			return RenderPipeline.builder()
					.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
					.withBindGroupLayout(BindGroupLayouts.FOG)
					.withVertexShader("core/rendertype_lines")
					.withFragmentShader("core/rendertype_lines")
					.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
					.withPrimitiveTopology(PrimitiveTopology.LINES)
					.withCull(false);
		}

		private static RenderPipeline.Builder oitColoredGhost() {
			return RenderPipeline.builder()
					.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
					.withVertexShader("core/position_color")
					.withFragmentShader("core/position_color")
					.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
					.withPrimitiveTopology(PrimitiveTopology.QUADS)
					.withCull(false);
		}

		private static OitPipelineSet.Builder withDepthTest(OitPipelineSet.Builder builder, CompareOp compareOp) {
			return builder
					.withDepthBoundsModifier(stage -> stage.withDepthStencilState(new DepthStencilState(compareOp, false)))
					.withTransmittanceModifier(stage -> stage.withDepthStencilState(new DepthStencilState(compareOp, false)))
					.withAccumulateModifier(stage -> stage.withDepthStencilState(new DepthStencilState(compareOp, false)));
		}

		private static final Supplier<OitPipelineSet> OIT_LINES_DEPTH = Suppliers.memoize(() ->
				withDepthTest(OitPipelineSet.builder("chiselsandbits_lines_depth", oitLines()), CompareOp.LESS_THAN).build());
		private static final Supplier<OitPipelineSet> OIT_LINES_ALWAYS = Suppliers.memoize(() ->
				OitPipelineSet.builder("chiselsandbits_lines_always", oitLines()).withoutDepthTest().build());
		private static final Supplier<OitPipelineSet> OIT_GHOST_GREATER = Suppliers.memoize(() ->
				withDepthTest(OitPipelineSet.builder("chiselsandbits_ghost_greater", RenderPipeline.builder()
						.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
						.withBindGroupLayout(BindGroupLayouts.FOG)
						.withBindGroupLayout(BindGroupLayouts.LIGHTING)
						.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
						.withVertexShader("core/entity")
						.withFragmentShader("core/entity")
						.withShaderDefine("ALPHA_CUTOUT", 0.1F)
						.withVertexBinding(0, DefaultVertexFormat.ENTITY)
						.withPrimitiveTopology(PrimitiveTopology.QUADS)
						.withCull(false))
						.withAccumulateModifier(stage -> stage.withShaderDefine("PER_FACE_LIGHTING")
								.withBindGroupLayout(BindGroupLayouts.SAMPLER1)
								.withBindGroupLayout(BindGroupLayouts.SAMPLER2)), CompareOp.GREATER_THAN).build());
		private static final Supplier<OitPipelineSet> OIT_COLORED_GHOST_DEPTH = Suppliers.memoize(() ->
				withDepthTest(OitPipelineSet.builder("chiselsandbits_colored_ghost_depth", oitColoredGhost()), CompareOp.LESS_THAN).build());
		private static final Supplier<OitPipelineSet> OIT_COLORED_GHOST_ALWAYS = Suppliers.memoize(() ->
				OitPipelineSet.builder("chiselsandbits_colored_ghost_always", oitColoredGhost()).withoutDepthTest().build());

		public static Supplier<RenderType> PREVIEW_INSIDE_BLOCKS = Suppliers.memoize(Internal::chiselPreviewInsideBlocks);

		private static RenderType chiselPreviewInsideBlocks() {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.CHISEL_PREVIEW_IN_BLOCKS.pipeline())
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.setOitPipelines(OIT_LINES_ALWAYS.get())
					.createRenderSetup();
			return RenderType.create("c_and_b_preview_inside_blocks", state);
		}

		public static Supplier<RenderType> PREVIEW_OUTSIDE_BLOCKS = Suppliers.memoize(Internal::chiselPreviewOutsideBlocks);

		private static RenderType chiselPreviewOutsideBlocks() {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.CHISEL_PREVIEW_OUTSIDE_BLOCKS.pipeline())
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.setOitPipelines(OIT_LINES_DEPTH.get())
					.createRenderSetup();
			return RenderType.create("c_and_b_preview_outside_blocks", state);
		}

		public static Supplier<RenderType> WIREFRAME = Suppliers.memoize(Internal::wireframe);

		private static RenderType wireframe() {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.WIREFRAME.pipeline())
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.setOitPipelines(OIT_LINES_DEPTH.get())
					.createRenderSetup();
			return RenderType.create("c_and_b_wireframe", state);
		}

		public static Supplier<RenderType> WIREFRAME_ALWAYS = Suppliers.memoize(Internal::wireframeAlways);

		private static RenderType wireframeAlways() {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.WIREFRAME_ALWAYS.pipeline())
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.setOitPipelines(OIT_LINES_ALWAYS.get())
					.createRenderSetup();
			return RenderType.create("c_and_b_wireframe_always", state);
		}

		public static Function<Identifier, Supplier<RenderType>> GHOST_BLOCK = (rl) -> Suppliers.memoize(() -> ghostBlock(rl));

		private static RenderType ghostBlock(Identifier texture) {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.GHOST_BLOCK.pipeline())
					.setOitPipelines(RenderPipelines.OIT_ENTITY)
					.withTexture("Sampler0", texture)
					.useLightmap()
					.useOverlay()
					.affectsCrumbling()
					.sortOnUpload()
					.createRenderSetup();

			return RenderType.create("c_and_b_ghost_block", state);
		}

		public static Function<Identifier, Supplier<RenderType>> GHOST_BLOCK_ALWAYS = (rl) -> Suppliers.memoize(() -> ghostBlockAlways(rl));

		private static RenderType ghostBlockAlways(Identifier texture) {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.GHOST_BLOCK_ALWAYS.pipeline())
					.setOitPipelines(OIT_GHOST_GREATER.get())
					.withTexture("Sampler0", texture)
					.useLightmap()
					.useOverlay()
					.affectsCrumbling()
					.sortOnUpload()
					.createRenderSetup();

			return RenderType.create("c_and_b_ghost_block_always", state);
		}

		public static Supplier<RenderType> GHOST_BLOCK_COLORED = Suppliers.memoize(Internal::ghostBlockColored);

		private static RenderType ghostBlockColored() {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.GHOST_BLOCK_COLORED.pipeline())
					.setOitPipelines(OIT_COLORED_GHOST_DEPTH.get())
					.affectsCrumbling()
					.sortOnUpload()
					.createRenderSetup();

			return RenderType.create("c_and_b_ghost_block_colored", state);
		}

		public static Supplier<RenderType> GHOST_BLOCK_COLORED_ALWAYS = Suppliers.memoize(Internal::ghostBlockColoredAlways);

		private static RenderType ghostBlockColoredAlways() {
			RenderSetup state = RenderSetup.builder(ModRenderPipelines.GHOST_BLOCK_COLORED_ALWAYS.pipeline())
					.setOitPipelines(OIT_COLORED_GHOST_ALWAYS.get())
					.affectsCrumbling()
					.sortOnUpload()
					.createRenderSetup();

			return RenderType.create("c_and_b_ghost_block_colored", state);
		}
	}
}
