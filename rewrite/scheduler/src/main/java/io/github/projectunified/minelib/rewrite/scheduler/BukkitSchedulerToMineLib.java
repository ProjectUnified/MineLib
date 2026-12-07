package io.github.projectunified.minelib.rewrite.scheduler;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Option;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;

/**
 * Replaces Bukkit scheduler calls with the MineLib scheduler modules.
 * <p>
 * Asynchronous calls always map to {@code AsyncScheduler}. Synchronous calls are context dependent:
 * with {@code schedulerType=auto} the scheduler is inferred from the captured variables of the
 * scheduled task. A {@code Consumer<BukkitTask>} task becomes a {@code Runnable} when it ignores the
 * task and a {@code BooleanSupplier} when it cancels the task.
 */
public class BukkitSchedulerToMineLib extends AbstractBukkitSchedulerRecipe {
    private static final String GLOBAL = "io.github.projectunified.minelib.spigot.scheduler.global.GlobalScheduler";
    private static final String ASYNC = "io.github.projectunified.minelib.spigot.scheduler.async.AsyncScheduler";
    private static final String ENTITY = "io.github.projectunified.minelib.spigot.scheduler.entity.EntityScheduler";
    private static final String LOCATION = "io.github.projectunified.minelib.spigot.scheduler.location.LocationScheduler";
    private static final String REGION = "io.github.projectunified.minelib.spigot.scheduler.region.RegionScheduler";

    @Option(displayName = "Scheduler type",
            description = "The MineLib scheduler to use for synchronous calls. `auto` infers the scheduler " +
                          "from the variables captured by the scheduled task.",
            example = "auto",
            valid = {"auto", "global", "async", "entity", "location", "region"},
            required = false)
    final String schedulerType;

    @Option(displayName = "Actor",
            description = "The expression passed to the scheduler getter for `entity`, `location` and `region`.",
            example = "player",
            required = false)
    final String actor;

    @JsonCreator
    public BukkitSchedulerToMineLib(@JsonProperty("schedulerType") String schedulerType,
                                    @JsonProperty("actor") String actor) {
        this.schedulerType = schedulerType == null || schedulerType.isEmpty() ? "auto" : schedulerType;
        this.actor = actor;
    }

    public BukkitSchedulerToMineLib() {
        this("auto", null);
    }

    @Override
    public String getSchedulerType() {
        return schedulerType;
    }

    @Override
    public String getActor() {
        return actor;
    }

    @Override
    public String getDisplayName() {
        return "Migrate Bukkit schedulers to MineLib schedulers";
    }

    @Override
    public String getDescription() {
        return "Replaces `BukkitScheduler` calls with the MineLib scheduler modules. Asynchronous calls map to " +
               "`AsyncScheduler`; synchronous calls are global, entity, location or region depending on the context.";
    }

    @Override
    protected Template buildTemplate(String target, String methodName, String actor, int extraArguments,
                                     Expression task, boolean consumer, boolean selfCancelling, Cursor cursor) {
        if (!consumer) {
            return new Template(getter(target, actor) + "." + methodName + "(" + argumentsTemplate(extraArguments) + ")", true);
        }
        J.Lambda lambda = (J.Lambda) task;
        String param = consumerParamName(lambda);
        if (param == null) {
            return null;
        }
        if (isSelfCancellingConsumer(lambda, param)) {
            return new Template(getter(target, actor) + "." + methodName + "("
                                + booleanSupplierSource(lambda, param, cursor) + extras(extraArguments) + ")", false);
        }
        if (isParamUsed(lambda, param)) {
            return null;
        }
        return new Template(getter(target, actor) + "." + methodName + "(() -> (#{any()}).accept(null)"
                            + extras(extraArguments) + ")", true);
    }

    @Override
    protected void configureImports(JavaIsoVisitor<ExecutionContext> visitor, String target) {
        visitor.maybeAddImport(fqn(target), null, false);
        visitor.maybeRemoveImport("org.bukkit.Bukkit");
        visitor.maybeRemoveImport("org.bukkit.scheduler.BukkitScheduler");
    }

    private static String getter(String target, String actor) {
        switch (target) {
            case "async":
                return "AsyncScheduler.get(#{any()})";
            case "entity":
                return "EntityScheduler.get(#{any()}, " + actor + ")";
            case "location":
                return "LocationScheduler.get(#{any()}, " + actor + ")";
            case "region":
                return "RegionScheduler.get(#{any()}, " + actor + ")";
            case "global":
            default:
                return "GlobalScheduler.get(#{any()})";
        }
    }

    private static String fqn(String target) {
        switch (target) {
            case "async":
                return ASYNC;
            case "entity":
                return ENTITY;
            case "location":
                return LOCATION;
            case "region":
                return REGION;
            case "global":
            default:
                return GLOBAL;
        }
    }
}
