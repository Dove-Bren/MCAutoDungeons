package com.smanzana.autodungeons.api.world;

/**
 * Allows blocks/items to grant 'keys' that can be used on other doors/chests to unlock them,
 * even when those things may not be loaded right now.
 * This is used both as a world-wide key-to-object mapping where keys are UUIDs, and something
 * an RPG-like system where you have small keys and you consume a small key to open a door.
 * In a way, this is the same as the trigger mechanic on switch blocks etc. except the thing it's triggering
 * doesn't have to be loaded and respond right then.
 * Many things that hold keys are able to mutate them deterministically (like in templates) so that each time
 * a template is spawned, it refers to a different key set.
 * @author Skyler
 *
 */
public interface IWorldKeyRegistry {
	
	public IWorldKey addKey(IWorldKey key);
	
	public IWorldKey addKey();
	
	public int getKeyCount(IWorldKey key);
	
	public boolean hasKey(IWorldKey key);
	
	public boolean consumeKey(IWorldKey key);
	
	public void clearKeys();
}
