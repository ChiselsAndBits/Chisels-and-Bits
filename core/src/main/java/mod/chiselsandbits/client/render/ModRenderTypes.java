package mod.chiselsandbits.client.render;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import mod.chiselsandbits.api.util.constants.Constants;

import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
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
			return RenderPipeline.builder(ModRenderPipelineSnippets.base())
					.withVertexShader("core/rendertype_lines")
					.withFragmentShader("core/rendertype_lines")
					.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
					.withPrimitiveTopology(PrimitiveTopology.LINES)
					.withCull(false)
					.withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/lines"));
		}

		private static RenderPipeline.Builder oitColoredGhost() {
			return RenderPipeline.builder(ModRenderPipelineSnippets.base())
					.withVertexShader("core/position_color")
					.withFragmentShader("core/position_color")
					.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
					.withPrimitiveTopology(PrimitiveTopology.QUADS)
					.withCull(false)
					.withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/position_color"));
		}

		private static RenderPipeline.Builder oitEntity() {
			return RenderPipeline.builder(ModRenderPipelineSnippets.base())
					.withBindGroupLayout(BindGroupLayouts.LIGHTING)
					.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
					.withVertexShader("core/entity")
					.withFragmentShader("core/entity")
					.withShaderDefine("ALPHA_CUTOUT", 0.1F)
					.withVertexBinding(0, DefaultVertexFormat.ENTITY)
					.withPrimitiveTopology(PrimitiveTopology.QUADS)
					.withCull(false)
					.withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/entity"));
		}

		// 26.4.1 composes OIT pipelines from vanilla's per-stage snippets, which carry the
		// stage's bind groups, shader defines and color targets; the 26.3 OitPipelineSet
		// applied the equivalent modifiers itself.
		private static RenderPipeline.Builder withStage(final RenderPipeline.Builder builder, final OitStage stage) {
			return switch (stage) {
			case DEPTH_BOUNDS -> builder.withSnippet(RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET);
			case TRANSMITTANCE -> builder.withSnippet(RenderPipelines.OIT_TRANSMITTANCE_SNIPPET);
			case ACCUMULATE -> builder.withSnippet(RenderPipelines.OIT_ACCUMULATE_SNIPPET);
			};
		}

		private static final Consumer<RenderPipeline.Builder> NOOP = builder -> { };
		private static final Consumer<RenderPipeline.Builder> LESS_DEPTH = builder ->
				builder.withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN, false));
		private static final Consumer<RenderPipeline.Builder> GREATER_DEPTH = builder ->
				builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false));
		private static final Consumer<RenderPipeline.Builder> GREATER_OR_EQUAL_DEPTH = builder ->
				builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));

		// 26.4.1 RenderSetup takes a pipeline provider: a null stage is a non-OIT draw and
		// gets the base pipeline, each OIT stage gets the pipeline built for it.
		private static Function<OitStage, RenderPipeline> oitProvider(final RenderPipeline base, final Supplier<RenderPipeline> depthBounds, final Supplier<RenderPipeline> transmittance, final Supplier<RenderPipeline> accumulate) {
			return stage -> stage == null ? base : stage == OitStage.ACCUMULATE ? accumulate.get() : stage == OitStage.TRANSMITTANCE ? transmittance.get() : depthBounds.get();
		}

		private static Function<OitStage, RenderPipeline> stagedOit(final RenderPipeline base, final Supplier<RenderPipeline.Builder> factory, final Consumer<RenderPipeline.Builder> modifier, final Consumer<RenderPipeline.Builder> accumulateModifier) {
			return oitProvider(base,
					Suppliers.memoize(() -> {
						RenderPipeline.Builder builder = withStage(factory.get(), OitStage.DEPTH_BOUNDS);
						modifier.accept(builder);
						return builder.build();
					}),
					Suppliers.memoize(() -> {
						RenderPipeline.Builder builder = withStage(factory.get(), OitStage.TRANSMITTANCE);
						modifier.accept(builder);
						return builder.build();
					}),
					Suppliers.memoize(() -> {
						RenderPipeline.Builder builder = withStage(factory.get(), OitStage.ACCUMULATE);
						modifier.accept(builder);
						accumulateModifier.accept(builder);
						return builder.build();
					}));
		}

		public static Supplier<RenderType> PREVIEW_INSIDE_BLOCKS = Suppliers.memoize(Internal::chiselPreviewInsideBlocks);

		private static RenderType chiselPreviewInsideBlocks() {
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.CHISEL_PREVIEW_IN_BLOCKS.pipeline(),
							Internal::oitLines, NOOP, NOOP))
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.createRenderSetup();
			return RenderType.create("c_and_b_preview_inside_blocks", state);
		}

		public static Supplier<RenderType> PREVIEW_OUTSIDE_BLOCKS = Suppliers.memoize(Internal::chiselPreviewOutsideBlocks);

		private static RenderType chiselPreviewOutsideBlocks() {
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.CHISEL_PREVIEW_OUTSIDE_BLOCKS.pipeline(),
							Internal::oitLines, LESS_DEPTH, NOOP))
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.createRenderSetup();
			return RenderType.create("c_and_b_preview_outside_blocks", state);
		}

		public static Supplier<RenderType> WIREFRAME = Suppliers.memoize(Internal::wireframe);

		private static RenderType wireframe() {
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.WIREFRAME.pipeline(),
							Internal::oitLines, LESS_DEPTH, NOOP))
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.createRenderSetup();
			return RenderType.create("c_and_b_wireframe", state);
		}

		public static Supplier<RenderType> WIREFRAME_ALWAYS = Suppliers.memoize(Internal::wireframeAlways);

		private static RenderType wireframeAlways() {
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.WIREFRAME_ALWAYS.pipeline(),
							Internal::oitLines, NOOP, NOOP))
					.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
					.createRenderSetup();
			return RenderType.create("c_and_b_wireframe_always", state);
		}

		public static Function<Identifier, Supplier<RenderType>> GHOST_BLOCK = (rl) -> Suppliers.memoize(() -> ghostBlock(rl));

		private static RenderType ghostBlock(Identifier texture) {
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.GHOST_BLOCK.pipeline(),
							Internal::oitEntity, GREATER_OR_EQUAL_DEPTH,
							builder -> {
								builder.withBindGroupLayout(BindGroupLayouts.SAMPLER1);
								builder.withBindGroupLayout(BindGroupLayouts.SAMPLER2);
							}))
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
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.GHOST_BLOCK_ALWAYS.pipeline(),
							Internal::oitEntity, GREATER_DEPTH,
							builder -> {
								builder.withShaderDefine("PER_FACE_LIGHTING");
								builder.withBindGroupLayout(BindGroupLayouts.SAMPLER1);
								builder.withBindGroupLayout(BindGroupLayouts.SAMPLER2);
							}))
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
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.GHOST_BLOCK_COLORED.pipeline(),
							Internal::oitColoredGhost, LESS_DEPTH, NOOP))
					.affectsCrumbling()
					.sortOnUpload()
					.createRenderSetup();

			return RenderType.create("c_and_b_ghost_block_colored", state);
		}

		public static Supplier<RenderType> GHOST_BLOCK_COLORED_ALWAYS = Suppliers.memoize(Internal::ghostBlockColoredAlways);

		private static RenderType ghostBlockColoredAlways() {
			RenderSetup state = RenderSetup.builder(stagedOit(
							ModRenderPipelines.GHOST_BLOCK_COLORED_ALWAYS.pipeline(),
							Internal::oitColoredGhost, NOOP, NOOP))
					.affectsCrumbling()
					.sortOnUpload()
					.createRenderSetup();

			return RenderType.create("c_and_b_ghost_block_colored", state);
		}
	}
}
