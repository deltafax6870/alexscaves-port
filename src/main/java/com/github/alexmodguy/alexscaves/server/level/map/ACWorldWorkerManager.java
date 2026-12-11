package com.github.alexmodguy.alexscaves.server.level.map;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Advances long-running Alex's Caves world searches within the server tick budget.
 * This preserves the incremental scheduling behavior used by older NeoForge APIs.
 */
public final class ACWorldWorkerManager {
    private static final long TARGET_TICK_BUDGET_MILLIS = 50;
    private static final long MINIMUM_WORK_BUDGET_MILLIS = 10;
    private static final Map<MinecraftServer, WorkerQueue> WORKERS = new WeakHashMap<>();

    private ACWorldWorkerManager() {}

    public static void addWorker(MinecraftServer server, CaveBiomeMapWorldWorker worker) {
        synchronized (WORKERS) {
            WorkerQueue queue = WORKERS.computeIfAbsent(server, ignored -> new WorkerQueue());
            synchronized (queue) {
                queue.workers.add(worker);
            }
        }
    }

    @SubscribeEvent
    public void onServerTickPre(ServerTickEvent.Pre event) {
        WorkerQueue queue;
        synchronized (WORKERS) {
            queue = WORKERS.get(event.getServer());
        }
        if (queue != null) {
            synchronized (queue) {
                queue.tickStartMillis = System.currentTimeMillis();
            }
        }
    }

    @SubscribeEvent
    public void onServerTickPost(ServerTickEvent.Post event) {
        WorkerQueue queue;
        synchronized (WORKERS) {
            queue = WORKERS.get(event.getServer());
        }
        if (queue == null) {
            return;
        }

        boolean empty;
        synchronized (queue) {
            queue.index = 0;
            CaveBiomeMapWorldWorker worker = queue.next();
            if (worker == null) {
                return;
            }

            long budget = TARGET_TICK_BUDGET_MILLIS - (System.currentTimeMillis() - queue.tickStartMillis);
            if (budget < MINIMUM_WORK_BUDGET_MILLIS) {
                budget = MINIMUM_WORK_BUDGET_MILLIS;
            }
            long deadline = System.currentTimeMillis() + budget;

            while (System.currentTimeMillis() < deadline && worker != null) {
                boolean continueThisTick = worker.doWork();
                if (!worker.hasWork()) {
                    queue.remove(worker);
                    worker = queue.next();
                } else if (!continueThisTick) {
                    worker = queue.next();
                }
            }
            empty = queue.workers.isEmpty();
        }

        if (empty) {
            synchronized (WORKERS) {
                WORKERS.remove(event.getServer(), queue);
            }
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        synchronized (WORKERS) {
            WORKERS.remove(event.getServer());
        }
    }

    private static final class WorkerQueue {
        private final ArrayList<CaveBiomeMapWorldWorker> workers = new ArrayList<>();
        private long tickStartMillis = System.currentTimeMillis();
        private int index;

        private CaveBiomeMapWorldWorker next() {
            return workers.size() > index ? workers.get(index++) : null;
        }

        private void remove(CaveBiomeMapWorldWorker worker) {
            workers.remove(worker);
            index--;
        }
    }
}
