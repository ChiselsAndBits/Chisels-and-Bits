package mod.chiselsandbits.client.render;

import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import net.minecraft.client.renderer.BindGroupLayouts;

public enum ModRenderPipelineSnippets {
	DEFAULT_DEPTH(() -> RenderPipeline.builder().buildSnippet()),

	NO_DEPTH_TEST(() -> RenderPipeline.builder()
			.withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
			.buildSnippet()
	),

	GREATER_DEPTH_TEST(() -> RenderPipeline.builder()
			.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
			.buildSnippet()
	),

	LESS_DEPTH_TEST(() -> RenderPipeline.builder()
			.withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN, false))
			.buildSnippet()
	);

	private final Supplier<RenderPipeline.Snippet> getter;

	ModRenderPipelineSnippets(final Supplier<RenderPipeline.Snippet> getter) {
		this.getter = Suppliers.memoize(getter::get);
	}

	public RenderPipeline.Snippet snippet() {
		return getter.get();
	}

	static RenderPipeline.Snippet base() {
		return RenderPipeline.builder()
				.withBindGroupLayout(BindGroupLayouts.GLOBALS)
				.withBindGroupLayout(BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withBindGroupLayout(BindGroupLayouts.FOG)
				.buildSnippet();
	}

	static RenderPipeline.Snippet linesBase() {
		return RenderPipeline.builder(base())
				.withVertexShader("core/rendertype_lines")
				.withFragmentShader("core/rendertype_lines")
				.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
				.withPrimitiveTopology(PrimitiveTopology.LINES)
				.withCull(false)
				.buildSnippet();
	}

	static RenderPipeline.Snippet entityBase() {
		return RenderPipeline.builder(base())
				.withBindGroupLayout(BindGroupLayouts.LIGHTING)
				.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
				.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
				.withVertexShader("core/entity")
				.withFragmentShader("core/entity")
				.withVertexBinding(0, DefaultVertexFormat.ENTITY)
				.withPrimitiveTopology(PrimitiveTopology.QUADS)
				.buildSnippet();
	}

	static RenderPipeline.Snippet debugFilledBase() {
		return RenderPipeline.builder(base())
				.withVertexShader("core/position_color")
				.withFragmentShader("core/position_color")
				.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
				.withPrimitiveTopology(PrimitiveTopology.QUADS)
				.withCull(false)
				.buildSnippet();
	}
}
