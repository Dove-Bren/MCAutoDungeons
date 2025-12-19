package com.smanzana.autodungeons.util;

import java.util.Collection;
import java.util.Optional;

import net.minecraft.util.RandomSource;

/**
 * Utilities for java basic classes
 * @author Skyler
 *
 */
public class JavaUtils {

	public static final <T> Optional<T> GetRandom(Collection<T> collection) {
		return GetRandom(collection, RandomSource.create());
	}
	
	public static final <T> Optional<T> GetRandom(Collection<T> collection, RandomSource rand) {
		return collection.stream().skip((long) (rand.nextDouble() * collection.size())).findFirst();
	}
	
}
