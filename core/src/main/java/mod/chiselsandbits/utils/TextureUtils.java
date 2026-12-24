package mod.chiselsandbits.utils;

import java.nio.ByteBuffer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;

public class TextureUtils {
	private TextureUtils() {
		throw new IllegalStateException("Can not instantiate an instance of: TextureUtils.This is a utility class");
	}

	public static NativeImage downloadTexture(GpuTexture srcTexture) {
		GpuDevice device = RenderSystem.getDevice();
		CommandEncoder cmdEncoder = device.createCommandEncoder();

		int width = srcTexture.getWidth(0);
		int height = srcTexture.getHeight(0);
		int pixSize = srcTexture.getFormat().blockSize();
		int bufSize = width * height * pixSize;
		GpuBuffer buffer = device.createBuffer(() -> "Texture output buffer", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, bufSize);
		NativeImage destImage = new NativeImage(width, height, false);
		cmdEncoder.copyTextureToBuffer(srcTexture, buffer, 0L, 0);
		RenderSystem.queueFencedTask(() -> {
			try (GpuBufferSlice.MappedView read = buffer.map(true, false)) {
				ByteBuffer data = read.data();

				for (int y = 0; y < height; y++) {
					for (int x = 0; x < width; x++) {
						int pixel = data.getInt((x + y * width) * pixSize);
						destImage.setPixelABGR(x, y, pixel);
					}
				}
			}

			buffer.close();
		});
		return destImage;
	}
}
