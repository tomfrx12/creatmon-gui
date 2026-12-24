package fr.creatmon.shop.legendary;

import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.*;

/**
 * Scheduler basé sur l'horloge système (pas les ticks Minecraft).
 * Se déclenche exactement à HH:00:00 dans le fuseau configuré.
 */
public class LegendarySpawnScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger("creatmon_legendary");

    private static ScheduledExecutorService executor;
    private static ScheduledFuture<?>       pendingTask;
    private static MinecraftServer          serverRef;

    // ── Lifecycle ─────────────────────────────────────────────────────

    public static void start(MinecraftServer server) {
        stop();
        serverRef = server;
        executor  = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "creatmon-legtimer");
            t.setDaemon(true);
            return t;
        });
        scheduleNext();
        LOGGER.info("[LegendarySpawn] Scheduler démarré (timezone: {}).",
            LegendarySpawnConfig.get().timezone);
    }

    public static void stop() {
        if (pendingTask != null) { pendingTask.cancel(false); pendingTask = null; }
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
            executor = null;
        }
        serverRef = null;
    }

    /** Recharge la config et replanifie sans attendre la prochaine heure naturelle. */
    public static void reload() {
        LegendarySpawnConfig.load();
        if (executor == null || executor.isShutdown()) return;
        if (pendingTask != null) pendingTask.cancel(false);
        scheduleNext();
        LOGGER.info("[LegendarySpawn] Scheduler replanifié (timezone: {}).",
            LegendarySpawnConfig.get().timezone);
    }

    /** Epoch ms du prochain déclenchement prévu. */
    public static long nextFireEpochMs() {
        return computeNextHourEpoch();
    }

    // ── Planification ─────────────────────────────────────────────────

    private static void scheduleNext() {
        long delayMs = computeNextHourEpoch() - System.currentTimeMillis();
        // Toujours au moins 1 s pour éviter les déclenchements immédiats en boucle
        delayMs = Math.max(delayMs, 1_000L);

        LOGGER.info("[LegendarySpawn] Prochain tirage dans {}s.", delayMs / 1000);

        pendingTask = executor.schedule(() -> {
            try {
                MinecraftServer srv = serverRef;
                if (srv != null) {
                    // Repasse sur le thread serveur pour toutes les opérations Minecraft
                    srv.execute(() -> LegendarySpawnLogic.doHourlySpawn(srv));
                }
            } catch (Exception e) {
                LOGGER.error("[LegendarySpawn] Erreur dans le tirage horaire : {}", e.getMessage(), e);
            } finally {
                scheduleNext();
            }
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private static long computeNextHourEpoch() {
        ZoneId zone;
        try {
            zone = ZoneId.of(LegendarySpawnConfig.get().timezone);
        } catch (Exception e) {
            LOGGER.warn("[LegendarySpawn] Timezone invalide '{}', UTC utilisé.",
                LegendarySpawnConfig.get().timezone);
            zone = ZoneId.of("UTC");
        }
        ZonedDateTime now      = ZonedDateTime.now(zone);
        ZonedDateTime nextHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1);
        return nextHour.toInstant().toEpochMilli();
    }
}
