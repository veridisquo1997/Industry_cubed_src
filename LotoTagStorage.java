
package net.mcreator.industry_cubed;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class LotoTagStorage extends SavedData {

    private static final String DATA_NAME = "industry_cubed_loto_tags";
    private static final String ENTRIES = "entries";

    private static final SavedData.Factory<LotoTagStorage> FACTORY =
        new SavedData.Factory<>(
            LotoTagStorage::new,
            LotoTagStorage::load,
            null
        );

    private final Map<String, CompoundTag> states = new ConcurrentHashMap<>();

    private LotoTagStorage() {
    }

    // Load existing world data.
    public static LotoTagStorage load(
        CompoundTag tag,
        HolderLookup.Provider registries
    ) {
        LotoTagStorage storage = new LotoTagStorage();

        CompoundTag entries = tag.getCompound(ENTRIES);

        for (String key : entries.getAllKeys()) {
            if (entries.contains(key, Tag.TAG_COMPOUND)) {
                storage.states.put(key, entries.getCompound(key).copy());
            }
        }

        return storage;
    }

    // Retrieve the shared world storage.
    public static LotoTagStorage get(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }

        return serverLevel.getServer()
            .overworld()
            .getDataStorage()
            .computeIfAbsent(FACTORY, DATA_NAME);
    }

    // Retrieve or create a casing's state.
    public static CompoundTag getOrCreate(Level level, String key) {
        LotoTagStorage storage = get(level);

        if (storage == null) {
            CompoundTag empty = new CompoundTag();
            empty.putBoolean("locked", false);
            empty.putBoolean("open", false);
            empty.putString("owner", "");
            return empty;
        }

        return storage.states.computeIfAbsent(key, k -> {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("locked", false);
            tag.putBoolean("open", false);
            tag.putString("owner", "");
            storage.setDirty();
            return tag;
        });
    }

    // Write the complete casing state.
    public static void writeState(
        Level level,
        String key,
        boolean locked,
        boolean open,
        String owner
    ) {
        LotoTagStorage storage = get(level);

        if (storage == null) return;

        CompoundTag tag = storage.states.computeIfAbsent(key, k -> new CompoundTag());

        tag.putBoolean("locked", locked);
        tag.putBoolean("open", open);
        tag.putString("owner", owner == null ? "" : owner);

        storage.setDirty();
    }

    // Change only the open/closed state.
    public static void setOpen(Level level, String key, boolean open) {
        CompoundTag tag = getOrCreate(level, key);
        LotoTagStorage storage = get(level);

        if (storage == null) return;

        tag.putBoolean("open", open);
        storage.setDirty();
    }

    // Retrieve the stored owner.
    public static String getOwner(Level level, String key) {
        return getOrCreate(level, key).getString("owner");
    }

    // Unlock and clear ownership.
    public static void unlock(Level level, String key) {
        writeState(level, key, false, false, "");
    }

    // Remove a casing's entire storage record.
    public static void removeState(Level level, String key) {
        LotoTagStorage storage = get(level);

        if (storage == null) return;

        if (storage.states.remove(key) != null) {
            storage.setDirty();
        }
    }

    // Save all casing records to world NBT.
    @Override
    public CompoundTag save(
        CompoundTag tag,
        HolderLookup.Provider registries
    ) {
        CompoundTag entries = new CompoundTag();

        for (Map.Entry<String, CompoundTag> entry : states.entrySet()) {
            entries.put(entry.getKey(), entry.getValue().copy());
        }

        tag.put(ENTRIES, entries);

        return tag;
    }
}
