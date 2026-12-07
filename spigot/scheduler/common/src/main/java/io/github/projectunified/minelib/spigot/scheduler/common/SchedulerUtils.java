package io.github.projectunified.minelib.spigot.scheduler.common;

/**
 * Utilities for the scheduler implementations
 */
public final class SchedulerUtils {
    private static final boolean REGION_SCHEDULERS = isClassPresent("io.papermc.paper.threadedregions.scheduler.RegionScheduler");

    private SchedulerUtils() {
        // EMPTY
    }

    /**
     * Check if the server provides the region schedulers (Folia and Paper 1.20+).
     * This checks for the scheduler API class, not the platform, because older Paper versions
     * have the Paper classes but not the region schedulers.
     *
     * @return true if the region schedulers are available
     */
    public static boolean hasRegionSchedulers() {
        return REGION_SCHEDULERS;
    }

    private static boolean isClassPresent(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
