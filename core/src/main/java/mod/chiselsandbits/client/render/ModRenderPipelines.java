package mod.chiselsandbits.client.render;

import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import mod.chiselsandbits.api.util.constants.Constants;

import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

public enum ModRenderPipelines {
	CHISEL_PREVIEW_IN_BLOCKS(() -> RenderPipeline.builder(
			ModRenderPipelineSnippets.linesBase(),
			ModRenderPipelineSnippets.NO_DEPTH_TEST.snippet()
	).withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/chisel_preview_in_blocks")).build()),

	CHISEL_PREVIEW_OUTSIDE_BLOCKS(() -> RenderPipeline.builder(
			ModRenderPipelineSnippets.linesBase(),
			ModRenderPipelineSnippets.LESS_DEPTH_TEST.snippet()
	).withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/chisel_preview_outside_blocks")).build()),

	WIREFRAME(() -> RenderPipeline.builder(
			ModRenderPipelineSnippets.linesBase(),
			ModRenderPipelineSnippets.LESS_DEPTH_TEST.snippet()
	).withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/wireframe")).build()),

	WIREFRAME_ALWAYS(() -> RenderPipeline.builder(
			ModRenderPipelineSnippets.linesBase(),
			ModRenderPipelineSnippets.NO_DEPTH_TEST.snippet()
	).withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/wireframe_always")).build()),

	GHOST_BLOCK(() -> RenderPipeline.builder(ModRenderPipelineSnippets.entityBase())
			.withShaderDefine("ALPHA_CUTOUT", 0.1F)
			.withShaderDefine("PER_FACE_LIGHTING")
			.withBindGroupLayout(BindGroupLayouts.SAMPLER1)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withCull(false)
			.withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/ghost_block")).build()),

	GHOST_BLOCK_ALWAYS(() -> RenderPipeline.builder(
			ModRenderPipelineSnippets.entityBase(),
			ModRenderPipelineSnippets.GREATER_DEPTH_TEST.snippet()
	)
			.withShaderDefine("ALPHA_CUTOUT", 0.1F)
			.withShaderDefine("PER_FACE_LIGHTING")
			.withBindGroupLayout(BindGroupLayouts.SAMPLER1)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withCull(false)
			.withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/ghost_block_always")).build()),

	GHOST_BLOCK_COLORED(() -> RenderPipeline.builder(
			ModRenderPipelineSnippets.debugFilledBase(),
			ModRenderPipelineSnippets.LESS_DEPTH_TEST.snippet()
	).withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/ghost_block_colored")).build()),

	GHOST_BLOCK_COLORED_ALWAYS(() -> RenderPipeline.builder(
			ModRenderPipelineSnippets.debugFilledBase(),
			ModRenderPipelineSnippets.NO_DEPTH_TEST.snippet()
	).withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/ghost_block_colored_always")).build());

	private final Supplier<RenderPipeline> getter;

	ModRenderPipelines(final Supplier<RenderPipeline> getter) {
		this.getter = Suppliers.memoize(getter::get);
	}

	public RenderPipeline pipeline() {
		return getter.get();
	}
}
