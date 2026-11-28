package fr.creatmon.shop.warp;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class WarpStore extends SavedData {

    private final Map<String, WarpEntry> warps = new LinkedHashMap<>();

    public WarpStore() {}

    private WarpStore(CompoundTag tag) {
        ListTag list = tag.getList("warps", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag w = list.getCompound(i);
            String uuid = w.getString("uuid");
            warps.put(uuid, new WarpEntry(
                w.getString("owner"), uuid,
                w.getString("dim"),
                w.getDouble("x"), w.getDouble("y"), w.getDouble("z")
            ));
        }
    }

    public static SavedData.Factory<WarpStore> factory() {
        return new SavedData.Factory<>(WarpStore::new, (tag, provider) -> new WarpStore(tag), null);
    }

    public static WarpStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(factory(), "creatmon_warps");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (WarpEntry e : warps.values()) {
            CompoundTag w = new CompoundTag();
            w.putString("owner", e.ownerName());
            w.putString("uuid", e.ownerUuid());
            w.putString("dim", e.dimension());
            w.putDouble("x", e.x());
            w.putDouble("y", e.y());
            w.putDouble("z", e.z());
            list.add(w);
        }
        tag.put("warps", list);
        return tag;
    }

    public void setWarp(String uuid, String ownerName, String dimension, double x, double y, double z) {
        warps.put(uuid, new WarpEntry(ownerName, uuid, dimension, x, y, z));
        setDirty();
    }

    public boolean removeWarp(String uuid) {
        boolean removed = warps.remove(uuid) != null;
        if (removed) setDirty();
        return removed;
    }

    public List<WarpEntry> getAll() {
        return new ArrayList<>(warps.values());
    }
}
