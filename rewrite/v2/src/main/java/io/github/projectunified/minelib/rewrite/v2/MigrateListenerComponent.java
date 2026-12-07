package io.github.projectunified.minelib.rewrite.v2;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.ImplementInterface;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.Statement;
import org.openrewrite.java.tree.TypeUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Prepares classes implementing {@code ListenerComponent} for its removal.
 * <p>
 * If the class overrides a {@code Loadable} lifecycle method, {@code Loadable} is added to its
 * implementations so the method keeps being called. Qualified {@code ListenerComponent.super}
 * lifecycle calls are removed because {@code BasePlugin} now registers {@code Listener} components.
 * The {@code ListenerComponent} type itself is replaced afterwards by {@code ChangeType}.
 */
public class MigrateListenerComponent extends Recipe {
    private static final String LISTENER_COMPONENT = "io.github.projectunified.minelib.plugin.listener.ListenerComponent";
    private static final String LOADABLE = "io.github.projectunified.minelib.spigot.plugin.base.Loadable";

    @Override
    public String getDisplayName() {
        return "Migrate ListenerComponent implementations";
    }

    @Override
    public String getDescription() {
        return "Adds `Loadable` when a `ListenerComponent` overrides a lifecycle method and removes " +
               "`ListenerComponent.super` lifecycle calls, because `BasePlugin` now registers `Listener` components.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new JavaIsoVisitor<ExecutionContext>() {
            @Override
            public J.ClassDeclaration visitClassDeclaration(J.ClassDeclaration classDecl, ExecutionContext ctx) {
                J.ClassDeclaration c = super.visitClassDeclaration(classDecl, ctx);
                if (!implementsListenerComponent(c) || !overridesLoadable(c) || implementsLoadable(c)) {
                    return c;
                }
                doAfterVisit(new ImplementInterface<ExecutionContext>(c, LOADABLE));
                return c;
            }

            @Override
            public J.MethodDeclaration visitMethodDeclaration(J.MethodDeclaration method, ExecutionContext ctx) {
                J.MethodDeclaration m = super.visitMethodDeclaration(method, ctx);
                J.Block body = m.getBody();
                if (body == null) {
                    return m;
                }
                List<Statement> statements = body.getStatements();
                List<Statement> filtered = new ArrayList<>(statements.size());
                boolean changed = false;
                for (Statement statement : statements) {
                    if (isListenerComponentSuperCall(statement)) {
                        changed = true;
                    } else {
                        filtered.add(statement);
                    }
                }
                return changed ? m.withBody(body.withStatements(filtered)) : m;
            }

            private boolean isListenerComponentSuperCall(Statement statement) {
                if (!(statement instanceof J.MethodInvocation)) {
                    return false;
                }
                J.MethodInvocation invocation = (J.MethodInvocation) statement;
                String name = invocation.getSimpleName();
                if (!"load".equals(name) && !"enable".equals(name) && !"disable".equals(name)) {
                    return false;
                }
                Expression select = invocation.getSelect();
                return select != null && select.printTrimmed(getCursor()).endsWith("ListenerComponent.super");
            }
        };
    }

    private static boolean implementsListenerComponent(J.ClassDeclaration classDecl) {
        return classDecl.getImplements() != null && classDecl.getImplements().stream()
                .anyMatch(type -> TypeUtils.isOfClassType(type.getType(), LISTENER_COMPONENT));
    }

    private static boolean implementsLoadable(J.ClassDeclaration classDecl) {
        return classDecl.getImplements() != null && classDecl.getImplements().stream()
                .anyMatch(type -> TypeUtils.isOfClassType(type.getType(), LOADABLE));
    }

    private static boolean overridesLoadable(J.ClassDeclaration classDecl) {
        if (classDecl.getBody() == null) {
            return false;
        }
        for (Statement statement : classDecl.getBody().getStatements()) {
            if (!(statement instanceof J.MethodDeclaration)) {
                continue;
            }
            J.MethodDeclaration method = (J.MethodDeclaration) statement;
            String name = method.getSimpleName();
            if (!"load".equals(name) && !"enable".equals(name) && !"disable".equals(name)) {
                continue;
            }
            List<Statement> parameters = method.getParameters();
            if (parameters.isEmpty() || (parameters.size() == 1 && parameters.get(0) instanceof J.Empty)) {
                return true;
            }
        }
        return false;
    }
}
