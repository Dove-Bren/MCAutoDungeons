package com.smanzana.autodungeons.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * A near clone of part of JsonReloadListener; takes a folder and extension and then lets
 * child classes implement the actual parsing instead of the resource iteration.
 * @author Skyler
 *
 */
public abstract class AutoReloadListener<T> extends SimplePreparableReloadListener<T> {
	
	private static final Logger LOGGER = LogManager.getLogger();
	
	private final String folder;
	private final String extension;
	
	public AutoReloadListener(String folder, String extension) {
		this.folder = folder;
		this.extension = extension == null ? "" : (extension.contains(".") ? extension : ("." + extension));
	}

	@Override
	public T prepare(ResourceManager resourceManagerIn, ProfilerFiller profilerIn) {
		T builder = null;
		
		for (Map.Entry<ResourceLocation, Resource> entry : resourceManagerIn.listResources(folder, this::checkPath).entrySet()) {
			try (
					final InputStream input = entry.getValue().open();
			) {
				final ResourceLocation dataLocation = makeSubLocation(entry.getKey());
				builder = this.prepareResource(builder, dataLocation, input);
			} catch (IOException|IllegalStateException e) {
				LOGGER.error("Couldn't parse data file {}: {}", entry.getKey(), e);
			}
		}
		
		builder = checkPreparedData(builder, resourceManagerIn, profilerIn);
		
		return builder;
	}
	
	protected boolean checkPath(ResourceLocation path) {
		return path.getPath().endsWith(this.extension);
	}
	
	protected ResourceLocation makeSubLocation(ResourceLocation location) {
		final int folderLen = folder.length();
		final int extLen = extension.length();
		final String path = location.getPath();
		return ResourceLocation.fromNamespaceAndPath(location.getNamespace(),
				path.substring(folderLen + 1, path.length() - extLen)
				);
	}
	
	protected abstract T prepareResource(T builder, ResourceLocation location, InputStream input) throws IOException, IllegalStateException;
	
	protected T checkPreparedData(T data, ResourceManager resourceManagerIn, ProfilerFiller profilerIn) {
		return data;
	}
	
	@Override
	public abstract void apply(T objectIn, ResourceManager resourceManagerIn, ProfilerFiller profilerIn);
}
