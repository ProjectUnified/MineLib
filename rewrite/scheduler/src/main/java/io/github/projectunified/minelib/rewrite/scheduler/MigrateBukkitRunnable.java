package io.github.projectunified.minelib.rewrite.scheduler;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;

/**
 * Converts classes extending {@code BukkitRunnable} to {@code Runnable} or, when the task cancels
 * itself, to {@code BooleanSupplier}.
 */
public class MigrateBukkitRunnable extends Recipe {
    @Override
    public String getDisplayName() {
        return "Migrate BukkitRunnable to Runnable or BooleanSupplier";
    }

    @Override
    public String getDescription() {
        return "Replaces `extends BukkitRunnable` with `implements Runnable`, or with `implements BooleanSupplier` " +
               "when the task cancels itself so the task can keep stopping itself.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new BukkitRunnableConverter();
    }
}
