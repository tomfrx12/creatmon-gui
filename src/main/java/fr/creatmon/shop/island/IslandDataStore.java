package fr.creatmon.shop.island;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public class IslandDataStore extends SavedData {

    // ownerName → (memberName → roleLevel)
    private final Map<String, Map<String, Integer>> members      = new HashMap<>();
    // ownerName → (permId → minRoleLevel)
    private final Map<String, Map<String, Integer>> perms        = new HashMap<>();
    // ownerName → bankBalance
    private final Map<String, Integer>              bankBalances = new HashMap<>();

    public IslandDataStore() {}

    private IslandDataStore(CompoundTag tag) {
        if (tag.contains("members")) {
            CompoundTag allMembers = tag.getCompound("members");
            for (String owner : allMembers.getAllKeys()) {
                CompoundTag ownerTag = allMembers.getCompound(owner);
                Map<String, Integer> map = new HashMap<>();
                for (String player : ownerTag.getAllKeys()) map.put(player, ownerTag.getInt(player));
                members.put(owner, map);
            }
        }
        if (tag.contains("perms")) {
            CompoundTag allPerms = tag.getCompound("perms");
            for (String owner : allPerms.getAllKeys()) {
                CompoundTag ownerTag = allPerms.getCompound(owner);
                Map<String, Integer> map = new HashMap<>();
                for (String permId : ownerTag.getAllKeys()) map.put(permId, ownerTag.getInt(permId));
                perms.put(owner, map);
            }
        }
        if (tag.contains("bank")) {
            CompoundTag bankTag = tag.getCompound("bank");
            for (String owner : bankTag.getAllKeys()) bankBalances.put(owner, bankTag.getInt(owner));
        }
    }

    public static SavedData.Factory<IslandDataStore> factory() {
        return new SavedData.Factory<>(IslandDataStore::new, (tag, p) -> new IslandDataStore(tag), null);
    }

    public static IslandDataStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(factory(), "creatmon_island_data");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag allMembers = new CompoundTag();
        for (var entry : members.entrySet()) {
            CompoundTag ownerTag = new CompoundTag();
            for (var m : entry.getValue().entrySet()) ownerTag.putInt(m.getKey(), m.getValue());
            allMembers.put(entry.getKey(), ownerTag);
        }
        tag.put("members", allMembers);

        CompoundTag allPerms = new CompoundTag();
        for (var entry : perms.entrySet()) {
            CompoundTag ownerTag = new CompoundTag();
            for (var p : entry.getValue().entrySet()) ownerTag.putInt(p.getKey(), p.getValue());
            allPerms.put(entry.getKey(), ownerTag);
        }
        tag.put("perms", allPerms);

        CompoundTag bankTag = new CompoundTag();
        for (var entry : bankBalances.entrySet()) bankTag.putInt(entry.getKey(), entry.getValue());
        tag.put("bank", bankTag);
        return tag;
    }

    // ── Bank ─────────────────────────────────────────────────────────────────

    public int getBankBalance(String owner) {
        return bankBalances.getOrDefault(owner, 0);
    }

    public void setBankBalance(String owner, int amount) {
        if (amount <= 0) bankBalances.remove(owner);
        else bankBalances.put(owner, amount);
        setDirty();
    }

    // ── Members ──────────────────────────────────────────────────────────────

    public int getMemberRole(String ownerName, String playerName) {
        if (ownerName.equals(playerName)) return IslandRole.FONDATEUR.level;
        Map<String, Integer> map = members.get(ownerName);
        if (map == null) return IslandRole.VISITEUR.level;
        return map.getOrDefault(playerName, IslandRole.VISITEUR.level);
    }

    public void setMemberRole(String ownerName, String playerName, int role) {
        members.computeIfAbsent(ownerName, k -> new HashMap<>()).put(playerName, role);
        setDirty();
    }

    public void removeMember(String ownerName, String playerName) {
        Map<String, Integer> map = members.get(ownerName);
        if (map != null) { map.remove(playerName); setDirty(); }
    }

    public Map<String, Integer> getMembers(String ownerName) {
        Map<String, Integer> map = members.get(ownerName);
        return map != null ? Map.copyOf(map) : Map.of();
    }

    // ── Permissions ───────────────────────────────────────────────────────────

    public int getMinRole(String ownerName, IslandPerm perm) {
        Map<String, Integer> map = perms.get(ownerName);
        if (map == null) return perm.defaultMinRole.level;
        return map.getOrDefault(perm.id, perm.defaultMinRole.level);
    }

    public void setMinRole(String ownerName, String permId, int minRole) {
        perms.computeIfAbsent(ownerName, k -> new HashMap<>()).put(permId, minRole);
        setDirty();
    }

    // ── Helper: check if a player has permission on an island ────────────────

    public boolean canDo(String ownerName, String playerName, IslandPerm perm) {
        int role    = getMemberRole(ownerName, playerName);
        int minRole = getMinRole(ownerName, perm);
        return role >= minRole;
    }
}
