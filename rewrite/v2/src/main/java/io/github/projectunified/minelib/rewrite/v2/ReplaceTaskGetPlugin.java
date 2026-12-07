package io.github.projectunified.minelib.rewrite.v2;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.tree.J;

/**
 * Replaces the removed {@code Task#getPlugin()} method with {@code TaskUtils#getPlugin(Task)}.
 */
public class ReplaceTaskGetPlugin extends Recipe {
    private static final MethodMatcher GET_PLUGIN = new MethodMatcher(
            "io.github.projectunified.minelib.scheduler.Task getPlugin()"
    );
    private static final MethodMatcher GET_PLUGIN_LEGACY = new MethodMatcher(
            "io.github.projectunified.minelib.scheduler.common.task.Task getPlugin()"
    );

    @Override
    public String getDisplayName() {
        return "Replace Task#getPlugin with TaskUtils#getPlugin";
    }

    @Override
    public String getDescription() {
        return "MineLib 2 removed `Task#getPlugin()`. This recipe replaces it with `TaskUtils.getPlugin(task)`.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                J.MethodInvocation m = super.visitMethodInvocation(method, ctx);
                if (m.getSelect() == null || !(GET_PLUGIN.matches(m) || GET_PLUGIN_LEGACY.matches(m))) {
                    return m;
                }
                maybeAddImport("io.github.projectunified.minelib.spigot.scheduler.common.TaskUtils", null, false);
                return JavaTemplate.builder("TaskUtils.getPlugin(#{any()})")
                        .imports("io.github.projectunified.minelib.spigot.scheduler.common.TaskUtils")
                        .build()
                        .apply(getCursor(), m.getCoordinates().replace(), m.getSelect());
            }
        };
    }
}
