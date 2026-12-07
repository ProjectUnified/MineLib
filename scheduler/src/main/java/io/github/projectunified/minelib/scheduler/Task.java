package io.github.projectunified.minelib.scheduler;

/**
 * A scheduled task
 */
public interface Task {
    /**
     * Check if the task is cancelled
     *
     * @return true if the task is cancelled
     */
    boolean isCancelled();

    /**
     * Check if the task is done
     *
     * @return true if the task is done
     */
    boolean isDone();

    /**
     * Cancel the task
     */
    void cancel();
}
