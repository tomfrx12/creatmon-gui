package fr.creatmon.shop.client;

import fr.creatmon.shop.network.PassSyncPacket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class ClientTracks {
    private static final Map<String, Integer> levels = new HashMap<>();

    public static void update(List<PassSyncPacket.TrackState> tracks) {
        for (PassSyncPacket.TrackState t : tracks)
            levels.put(t.id(), t.level());
    }

    public static int level(String trackId) {
        return levels.getOrDefault(trackId, 0);
    }

    public static boolean hasAny() {
        return !levels.isEmpty();
    }
}
