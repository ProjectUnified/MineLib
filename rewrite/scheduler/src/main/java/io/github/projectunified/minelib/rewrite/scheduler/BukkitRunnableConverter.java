package io.github.projectunified.minelib.rewrite.scheduler;

import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Tree;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JavaType;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.Statement;
import org.openrewrite.java.tree.TypeTree;
import org.openrewrite.java.tree.TypeUtils;
import org.openrewrite.marker.Markers;
import org.openrewrite.marker.SearchResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Converts classes extending {@code BukkitRunnable} to {@code Runnable} or, when the task cancels
 * itself, to {@code BooleanSupplier}.
 * <p>
 * The self-cancelling conversion preserves the current run: {@code cancel()} becomes
 * {@code shouldContinue = false}, and the method returns {@code shouldContinue}.
 */
class BukkitRunnableConverter extends JavaIsoVisitor<ExecutionContext> {
    static final String BUKKIT_RUNNABLE = "org.bukkit.scheduler.BukkitRunnable";
    static final String RUNNABLE = "java.lang.Runnable";
    static final String BOOLEAN_SUPPLIER = "java.util.function.BooleanSupplier";

    private static final MethodMatcher CANCEL = new MethodMatcher(BUKKIT_RUNNABLE + " cancel()");

    @Override
    public J.ClassDeclaration visitClassDeclaration(J.ClassDeclaration classDecl, ExecutionContext ctx) {
        boolean extendsBukkitRunnable = extendsBukkitRunnable(classDecl);
        boolean selfCancelling = extendsBukkitRunnable && containsCancelInRun(classDecl);
        boolean cancelOutsideRun = extendsBukkitRunnable && containsCancelOutsideRun(classDecl);
        J.ClassDeclaration c = super.visitClassDeclaration(classDecl, ctx);
        if (!extendsBukkitRunnable) {
            return c;
        }
        if (cancelOutsideRun) {
            return SearchResult.found(c, "MineLib rewrite: cancel() outside run() needs manual migration");
        }
        c = c.withExtends(null);
        List<TypeTree> interfaces = new ArrayList<>(c.getImplements() == null ? Collections.emptyList() : c.getImplements());
        interfaces.add(type(selfCancelling ? "BooleanSupplier" : "Runnable",
                selfCancelling ? BOOLEAN_SUPPLIER : RUNNABLE));
        c = c.withImplements(interfaces);
        if (selfCancelling) {
            maybeAddImport(BOOLEAN_SUPPLIER, null, false);
        }
        maybeRemoveImport(BUKKIT_RUNNABLE);
        return c;
    }

    @Override
    public J.MethodDeclaration visitMethodDeclaration(J.MethodDeclaration method, ExecutionContext ctx) {
        J.MethodDeclaration m = super.visitMethodDeclaration(method, ctx);
        if (!"run".equals(m.getSimpleName()) || m.getParameters().size() > 1 || m.getBody() == null) {
            return m;
        }
        J.ClassDeclaration enclosing = getCursor().firstEnclosing(J.ClassDeclaration.class);
        if (enclosing == null || !extendsBukkitRunnable(enclosing) || !containsCancel(m.getBody())) {
            return m;
        }
        String source = booleanSupplierMethod(m, getCursor());
        return JavaTemplate.builder(source)
                .contextSensitive()
                .build()
                .apply(getCursor(), m.getCoordinates().replace());
    }

    static boolean extendsBukkitRunnable(J.ClassDeclaration classDecl) {
        TypeTree superType = classDecl.getExtends();
        return superType != null && TypeUtils.isOfClassType(superType.getType(), BUKKIT_RUNNABLE);
    }

    private static boolean containsCancelInRun(J.ClassDeclaration classDecl) {
        if (classDecl.getBody() == null) {
            return false;
        }
        for (Statement statement : classDecl.getBody().getStatements()) {
            if (statement instanceof J.MethodDeclaration) {
                J.MethodDeclaration method = (J.MethodDeclaration) statement;
                if ("run".equals(method.getSimpleName()) && method.getBody() != null && containsCancel(method.getBody())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsCancelOutsideRun(J.ClassDeclaration classDecl) {
        if (classDecl.getBody() == null) {
            return false;
        }
        boolean[] found = {false};
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.MethodDeclaration visitMethodDeclaration(J.MethodDeclaration method, Integer p) {
                boolean isRun = "run".equals(method.getSimpleName());
                return isRun ? method : super.visitMethodDeclaration(method, p);
            }

            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, Integer p) {
                if (!found[0] && CANCEL.matches(method)) {
                    J.MethodDeclaration enclosing = getCursor().firstEnclosing(J.MethodDeclaration.class);
                    if (enclosing == null || !"run".equals(enclosing.getSimpleName())) {
                        found[0] = true;
                    }
                }
                return super.visitMethodInvocation(method, p);
            }
        }.visit(classDecl.getBody(), 0);
        return found[0];
    }

    private static boolean containsCancel(J.Block body) {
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

    private static String booleanSupplierMethod(J.MethodDeclaration method, Cursor cursor) {
        String body = method.getBody().printTrimmed(cursor).trim();
        String inner;
        if (body.startsWith("{") && body.endsWith("}")) {
            inner = body.substring(1, body.length() - 1);
        } else {
            inner = " " + body + "; ";
        }
        inner = inner.replaceAll("\\bcancel\\s*\\(\\s*\\)\\s*;", " shouldContinue = false; ");
        inner = inner.replaceAll("\\breturn\\s*;", " return true; ");
        return "@Override public boolean getAsBoolean() { boolean shouldContinue = true;" + inner + " return shouldContinue; }";
    }

    private static J.Identifier type(String name, String fullyQualifiedName) {
        return new J.Identifier(Tree.randomId(), Space.format(" "), Markers.EMPTY, Collections.emptyList(),
                name, JavaType.buildType(fullyQualifiedName), null);
    }
}
