package io.github.projectunified.minelib.rewrite.scheduler;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Option;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.tree.Expression;

/**
 * Replaces Bukkit scheduler calls with Folia native schedulers.
 * <p>
 * Asynchronous calls always map to the async scheduler. Synchronous calls are context dependent:
 * with {@code schedulerType=auto} the scheduler is inferred from the captured variables of the
 * scheduled task. A {@code Consumer<BukkitTask>} task is passed directly as a
 * {@code Consumer<ScheduledTask>}.
 */
public class BukkitSchedulerToFolia extends AbstractBukkitSchedulerRecipe {
    private static final String CONSUMER = "t -> ((Runnable) #{any()}).run()";

    @Option(displayName = "Scheduler type",
            description = "The Folia scheduler to use for synchronous calls. `auto` infers the scheduler " +
                          "from the variables captured by the scheduled task.",
            example = "auto",
            valid = {"auto", "global", "async", "entity", "location", "region"},
            required = false)
    final String schedulerType;

    @Option(displayName = "Actor",
            description = "The expression used for `entity`, `location` and `region` (a `Chunk`).",
            example = "player",
            required = false)
    final String actor;

    @JsonCreator
    public BukkitSchedulerToFolia(@JsonProperty("schedulerType") String schedulerType,
                                  @JsonProperty("actor") String actor) {
        this.schedulerType = schedulerType == null || schedulerType.isEmpty() ? "auto" : schedulerType;
        this.actor = actor;
    }

    public BukkitSchedulerToFolia() {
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
        return "Migrate Bukkit schedulers to Folia schedulers";
    }

    @Override
    public String getDescription() {
        return "Replaces `BukkitScheduler` calls with Folia native schedulers. Asynchronous calls map to the async " +
               "scheduler; synchronous calls are global region, entity or region depending on the context.";
    }

    @Override
    protected Template buildTemplate(String target, String methodName, String actor, int extraArguments,
                                     Expression task, boolean consumer, boolean selfCancelling, Cursor cursor) {
        String taskFragment = consumer
                ? "#{any()}"
                : selfCancelling
                  ? "t -> { if (!((java.util.function.BooleanSupplier) #{any()}).getAsBoolean()) t.cancel(); }"
                  : CONSUMER;
        String foliaMethod = foliaMethod(target, methodName);
        String extras = extras(methodName);
        switch (target) {
            case "async": {
                String delay = "runLater".equals(methodName)
                        ? "#{any()} * 50L, TimeUnit.MILLISECONDS"
                        : "runTimer".equals(methodName)
                          ? "#{any()} * 50L, #{any()} * 50L, TimeUnit.MILLISECONDS"
                          : "";
                return new Template("Bukkit.getAsyncScheduler()." + foliaMethod + "(#{any()}, " + taskFragment
                                    + (delay.isEmpty() ? "" : ", " + delay) + ")", true);
            }
            case "entity":
                return new Template(actor + ".getScheduler()." + foliaMethod + "(#{any()}, " + taskFragment
                                    + ", null" + extras + ")", true);
            case "location":
                return new Template("Bukkit.getRegionScheduler()." + foliaMethod + "(#{any()}, " + actor + ", "
                                    + taskFragment + extras + ")", true);
            case "region":
                return new Template("Bukkit.getRegionScheduler()." + foliaMethod + "(#{any()}, " + actor + ".getWorld(), "
                                    + actor + ".getX(), " + actor + ".getZ(), " + taskFragment + extras + ")", true);
            case "global":
            default:
                return new Template("Bukkit.getGlobalRegionScheduler()." + foliaMethod + "(#{any()}, "
                                    + taskFragment + extras + ")", true);
        }
    }

    @Override
    protected void configureImports(JavaIsoVisitor<ExecutionContext> visitor, String target) {
        visitor.maybeRemoveImport("org.bukkit.scheduler.BukkitScheduler");
        visitor.maybeRemoveImport("org.bukkit.Bukkit");
        if ("async".equals(target)) {
            visitor.maybeAddImport("java.util.concurrent.TimeUnit", null, false);
            visitor.maybeAddImport("org.bukkit.Bukkit", null, false);
        } else if ("global".equals(target) || "location".equals(target) || "region".equals(target)) {
            visitor.maybeAddImport("org.bukkit.Bukkit", null, false);
        }
    }

    private static String foliaMethod(String target, String methodName) {
        if ("run".equals(methodName)) {
            return "async".equals(target) ? "runNow" : "run";
        }
        if ("runLater".equals(methodName)) {
            return "runDelayed";
        }
        return "runAtFixedRate";
    }

    private static String extras(String methodName) {
        if ("runLater".equals(methodName)) return ", #{any()}";
        if ("runTimer".equals(methodName)) return ", #{any()}, #{any()}";
        return "";
    }
}
