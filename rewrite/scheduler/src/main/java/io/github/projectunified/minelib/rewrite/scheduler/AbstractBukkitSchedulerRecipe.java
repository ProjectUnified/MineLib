package io.github.projectunified.minelib.rewrite.scheduler;

import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JavaType;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.Statement;
import org.openrewrite.java.tree.TypeUtils;
import org.openrewrite.marker.Markers;
import org.openrewrite.marker.SearchResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shared logic for rewriting {@code BukkitScheduler} and {@code BukkitRunnable} calls. Subclasses
 * decide which scheduler is targeted by building the replacement template.
 */
abstract class AbstractBukkitSchedulerRecipe extends Recipe {
    protected static final MethodMatcher RUN = new MethodMatcher(
            "org.bukkit.scheduler.BukkitScheduler runTask(org.bukkit.plugin.Plugin, *)");
    protected static final MethodMatcher RUN_LATER = new MethodMatcher(
            "org.bukkit.scheduler.BukkitScheduler runTaskLater(org.bukkit.plugin.Plugin, *, long)");
    protected static final MethodMatcher RUN_TIMER = new MethodMatcher(
            "org.bukkit.scheduler.BukkitScheduler runTaskTimer(org.bukkit.plugin.Plugin, *, long, long)");
    protected static final MethodMatcher RUN_ASYNC = new MethodMatcher(
            "org.bukkit.scheduler.BukkitScheduler runTaskAsynchronously(org.bukkit.plugin.Plugin, *)");
    protected static final MethodMatcher RUN_LATER_ASYNC = new MethodMatcher(
            "org.bukkit.scheduler.BukkitScheduler runTaskLaterAsynchronously(org.bukkit.plugin.Plugin, *, long)");
    protected static final MethodMatcher RUN_TIMER_ASYNC = new MethodMatcher(
            "org.bukkit.scheduler.BukkitScheduler runTaskTimerAsynchronously(org.bukkit.plugin.Plugin, *, long, long)");

    protected static final MethodMatcher BR_RUN = new MethodMatcher(
            "org.bukkit.scheduler.BukkitRunnable runTask(org.bukkit.plugin.Plugin)");
    protected static final MethodMatcher BR_RUN_LATER = new MethodMatcher(
            "org.bukkit.scheduler.BukkitRunnable runTaskLater(org.bukkit.plugin.Plugin, long)");
    protected static final MethodMatcher BR_RUN_TIMER = new MethodMatcher(
            "org.bukkit.scheduler.BukkitRunnable runTaskTimer(org.bukkit.plugin.Plugin, long, long)");
    protected static final MethodMatcher BR_RUN_ASYNC = new MethodMatcher(
            "org.bukkit.scheduler.BukkitRunnable runTaskAsynchronously(org.bukkit.plugin.Plugin)");
    protected static final MethodMatcher BR_RUN_LATER_ASYNC = new MethodMatcher(
            "org.bukkit.scheduler.BukkitRunnable runTaskLaterAsynchronously(org.bukkit.plugin.Plugin, long)");
    protected static final MethodMatcher BR_RUN_TIMER_ASYNC = new MethodMatcher(
            "org.bukkit.scheduler.BukkitRunnable runTaskTimerAsynchronously(org.bukkit.plugin.Plugin, long, long)");

    protected static final MethodMatcher CANCEL = new MethodMatcher("org.bukkit.scheduler.BukkitRunnable cancel()");
    protected static final MethodMatcher TASK_CANCEL = new MethodMatcher("org.bukkit.scheduler.BukkitTask cancel()");

    protected abstract String getSchedulerType();

    protected abstract String getActor();

    /**
     * Build the replacement template. The task parameter is added by the caller when
     * {@link Template#includeTask} is true.
     *
     * @param target         the resolved scheduler type
     * @param methodName     {@code run}, {@code runLater} or {@code runTimer}
     * @param actor          the actor expression
     * @param extraArguments the number of extra arguments (delay/period)
     * @param task           the scheduled task
     * @param consumer       whether the task is a {@code Consumer<BukkitTask>}
     * @param cursor         the current cursor
     * @return the template, or {@code null} to leave the call untouched
     */
    protected abstract Template buildTemplate(String target, String methodName, String actor, int extraArguments,
                                              Expression task, boolean consumer, boolean selfCancelling, Cursor cursor);

    protected abstract void configureImports(JavaIsoVisitor<ExecutionContext> visitor, String target);

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.CompilationUnit visitCompilationUnit(J.CompilationUnit cu, ExecutionContext ctx) {
                doAfterVisit(new BukkitRunnableConverter());
                return super.visitCompilationUnit(cu, ctx);
            }

            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                J.MethodInvocation m = super.visitMethodInvocation(method, ctx);
                boolean instanceCall = !isBukkitScheduler(m);
                String methodName = instanceCall ? bukkitRunnableMethodName(m) : methodName(m);
                if (methodName == null) {
                    return m;
                }
                List<Expression> arguments = m.getArguments();
                if (arguments.size() < (instanceCall ? 1 : 2)) {
                    return m;
                }

                Expression plugin = arguments.get(0);
                boolean consumer = !instanceCall && isConsumer(arguments.get(1));
                if (consumer && !(arguments.get(1) instanceof J.Lambda)) {
                    return SearchResult.found(m, "MineLib rewrite: cannot migrate a Consumer<BukkitTask> that is not a lambda");
                }
                Expression task = instanceCall
                        ? (m.getSelect() != null ? m.getSelect() : selfExpression())
                        : arguments.get(1);
                boolean selfCancelling = isSelfCancelling(task, getCursor());
                if (selfCancelling && (task instanceof J.NewClass || !"runTimer".equals(methodName))) {
                    return SearchResult.found(m, "MineLib rewrite: self-cancelling task needs manual migration");
                }
                List<Expression> extras = arguments.subList(instanceCall ? 1 : 2, arguments.size());

                boolean async = instanceCall ? isBukkitRunnableAsync(m) : isAsync(m);
                String target = async ? "async" : AbstractBukkitSchedulerRecipe.this.getSchedulerType();
                String actor = AbstractBukkitSchedulerRecipe.this.getActor();
                if (!async && "auto".equals(target)) {
                    ActorInference.Inferred inferred = ActorInference.infer(task);
                    if (inferred != null) {
                        target = inferred.type;
                        actor = inferred.name;
                    } else {
                        target = "global";
                    }
                }
                if (needsActor(target) && (actor == null || actor.trim().isEmpty())) {
                    return SearchResult.found(m, "MineLib rewrite: an actor is required for the " + target + " scheduler");
                }

                Template template = buildTemplate(target, methodName, actor, extras.size(), task, consumer, selfCancelling, getCursor());
                if (template == null) {
                    return SearchResult.found(m, "MineLib rewrite: this task needs manual migration");
                }

                List<Object> parameters = new ArrayList<>();
                parameters.add(plugin);
                if (template.includeTask) {
                    parameters.add(task);
                }
                parameters.addAll(extras);

                configureImports(this, target);
                return JavaTemplate.builder(template.code)
                        .imports("org.bukkit.Bukkit", "java.util.concurrent.TimeUnit")
                        .contextSensitive()
                        .build()
                        .apply(getCursor(), m.getCoordinates().replace(), parameters.toArray());
            }

            private Expression selfExpression() {
                J.ClassDeclaration enclosing = getCursor().firstEnclosing(J.ClassDeclaration.class);
                JavaType type = enclosing != null ? enclosing.getType() : null;
                return new J.Identifier(Tree.randomId(), Space.EMPTY, Markers.EMPTY, Collections.emptyList(), "this", type, null);
            }
        };
    }

    protected static boolean isBukkitScheduler(J.MethodInvocation method) {
        return RUN.matches(method) || RUN_LATER.matches(method) || RUN_TIMER.matches(method)
               || RUN_ASYNC.matches(method) || RUN_LATER_ASYNC.matches(method) || RUN_TIMER_ASYNC.matches(method);
    }

    protected static String methodName(J.MethodInvocation method) {
        if (RUN.matches(method) || RUN_ASYNC.matches(method)) return "run";
        if (RUN_LATER.matches(method) || RUN_LATER_ASYNC.matches(method)) return "runLater";
        if (RUN_TIMER.matches(method) || RUN_TIMER_ASYNC.matches(method)) return "runTimer";
        return null;
    }

    protected static boolean isAsync(J.MethodInvocation method) {
        return RUN_ASYNC.matches(method) || RUN_LATER_ASYNC.matches(method) || RUN_TIMER_ASYNC.matches(method);
    }

    protected static String bukkitRunnableMethodName(J.MethodInvocation method) {
        if (BR_RUN.matches(method) || BR_RUN_ASYNC.matches(method)) return "run";
        if (BR_RUN_LATER.matches(method) || BR_RUN_LATER_ASYNC.matches(method)) return "runLater";
        if (BR_RUN_TIMER.matches(method) || BR_RUN_TIMER_ASYNC.matches(method)) return "runTimer";
        return null;
    }

    protected static boolean isBukkitRunnableAsync(J.MethodInvocation method) {
        return BR_RUN_ASYNC.matches(method) || BR_RUN_LATER_ASYNC.matches(method) || BR_RUN_TIMER_ASYNC.matches(method);
    }

    protected static boolean needsActor(String target) {
        return "entity".equals(target) || "location".equals(target) || "region".equals(target);
    }

    protected static boolean isConsumer(Expression expression) {
        return TypeUtils.isAssignableTo("java.util.function.Consumer", expression.getType());
    }

    protected static String argumentsTemplate(int extraArguments) {
        return "#{any()}" + extras(extraArguments);
    }

    protected static String extras(int extraArguments) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < extraArguments; i++) {
            builder.append(", #{any()}");
        }
        return builder.toString();
    }

    protected static String consumerParamName(J.Lambda lambda) {
        List<J> parameters = lambda.getParameters().getParameters();
        if (parameters.size() != 1 || !(parameters.get(0) instanceof J.VariableDeclarations)) {
            return null;
        }
        List<J.VariableDeclarations.NamedVariable> variables = ((J.VariableDeclarations) parameters.get(0)).getVariables();
        return variables.isEmpty() ? null : variables.get(0).getSimpleName();
    }

    protected static boolean isParamUsed(J.Lambda lambda, String name) {
        boolean[] used = {false};
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.Identifier visitIdentifier(J.Identifier identifier, Integer p) {
                if (name.equals(identifier.getSimpleName())) {
                    used[0] = true;
                }
                return super.visitIdentifier(identifier, p);
            }
        }.visit(lambda.getBody(), 0);
        return used[0];
    }

    protected static boolean isSelfCancellingConsumer(J.Lambda lambda, String param) {
        boolean[] found = {false};
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, Integer p) {
                J.MethodInvocation m = super.visitMethodInvocation(method, p);
                if (TASK_CANCEL.matches(m)) {
                    Expression select = m.getSelect();
                    if (select instanceof J.Identifier && param.equals(((J.Identifier) select).getSimpleName())) {
                        found[0] = true;
                    }
                }
                return m;
            }
        }.visit(lambda.getBody(), 0);
        return found[0];
    }

    protected static String booleanSupplierSource(J.Lambda lambda, String param, Cursor cursor) {
        String body = lambda.getBody().printTrimmed(cursor).trim();
        String inner;
        if (body.startsWith("{") && body.endsWith("}")) {
            inner = body.substring(1, body.length() - 1);
        } else {
            inner = " " + body + ";";
        }
        inner = inner.replaceAll("\\b" + Pattern.quote(param) + "\\s*\\.\\s*cancel\\s*\\(\\s*\\)\\s*;", " shouldContinue = false; ");
        inner = inner.replaceAll("\\breturn\\s*;", " return true; ");
        return "() -> { boolean shouldContinue = true;" + inner + " return shouldContinue; }";
    }

    /**
     * A {@code BukkitRunnable} that cancels itself cannot be wrapped with a scheduler call without
     * changing its behavior, so it is left untouched.
     */
    protected static boolean isSelfCancelling(Expression task, Cursor cursor) {
        J.Block body = null;
        if (task instanceof J.NewClass) {
            body = ((J.NewClass) task).getBody();
        } else if (task instanceof J.Identifier && "this".equals(((J.Identifier) task).getSimpleName())) {
            J.ClassDeclaration enclosing = cursor.firstEnclosing(J.ClassDeclaration.class);
            body = enclosing != null ? enclosing.getBody() : null;
        }
        if (body == null) {
            return false;
        }
        for (Statement statement : body.getStatements()) {
            if (!(statement instanceof J.MethodDeclaration)) {
                continue;
            }
            J.MethodDeclaration method = (J.MethodDeclaration) statement;
            if ("run".equals(method.getSimpleName()) && method.getBody() != null && containsCancel(method.getBody())) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsCancel(J body) {
        boolean[] found = {false};
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, Integer p) {
                J.MethodInvocation m = super.visitMethodInvocation(method, p);
                if (!found[0] && CANCEL.matches(m)) {
                    Expression select = m.getSelect();
                    if (select == null || (select instanceof J.Identifier && "this".equals(((J.Identifier) select).getSimpleName()))) {
                        found[0] = true;
                    }
                }
                return m;
            }
        }.visit(body, 0);
        return found[0];
    }

    protected static final class Template {
        final String code;
        final boolean includeTask;

        Template(String code, boolean includeTask) {
            this.code = code;
            this.includeTask = includeTask;
        }
    }
}
