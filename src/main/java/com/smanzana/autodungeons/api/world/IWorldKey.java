package com.smanzana.autodungeons.api.world;

import java.util.UUID;

public interface IWorldKey {
	
	/**
	 * Takes another UUID and creates a new, unique key based on this key and the
	 * other ID passed in.
	 * This is intended to be deterministic such that two WorldKeys with the same underlying
	 * ID can be mutated with the same second id and produce equal new keys.
	 * @param id
	 * @return
	 */
	public IWorldKey mutateWithID(UUID id);
	
	public default IWorldKey mutateWithKey(IWorldKey other) {
		return mutateWithID(other.condenseToUUID());
	}
	
	UUID condenseToUUID();
	
	@Override
	public boolean equals(Object o);
	
	@Override
	public int hashCode();
	
	@Override
	public String toString();
}