package io.github.projectunified.minelib.rewrite.scheduler;

import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JavaType;
import org.openrewrite.java.tree.TypeUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Infers the MineLib scheduler context from the variables captured by a scheduled task.
 */
final class ActorInference {
    private ActorInference() {
        // EMPTY
    }

    static Inferred infer(Expression task) {
        if (!(task instanceof J.Lambda)) {
            return null;
        }
        J.Lambda lambda = (J.Lambda) task;
        Set<String> declared = new HashSet<>();
        for (J parameter : lambda.getParameters().getParameters()) {
            if (parameter instanceof J.VariableDeclarations) {
                for (J.VariableDeclarations.NamedVariable variable : ((J.VariableDeclarations) parameter).getVariables()) {
                    declared.add(variable.getSimpleName());
                }
            }
        }
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.VariableDeclarations visitVariableDeclarations(J.VariableDeclarations variableDeclarations, Integer p) {
                for (J.VariableDeclarations.NamedVariable variable : variableDeclarations.getVariables()) {
                    declared.add(variable.getSimpleName());
                }
                return super.visitVariableDeclarations(variableDeclarations, p);
            }
        }.visit(lambda.getBody(), 0);

        List<Inferred> found = new ArrayList<>();
        new JavaIsoVisitor<Integer>() {
            @Override
            public J.Identifier visitIdentifier(J.Identifier identifier, Integer p) {
                J.Identifier id = super.visitIdentifier(identifier, p);
                if (!declared.contains(id.getSimpleName())) {
                    String type = actorType(id);
                    if (type != null) {
                        found.add(new Inferred(type, id.getSimpleName()));
                    }
                }
                return id;
            }
        }.visit(lambda.getBody(), 0);

        for (String type : new String[]{"entity", "location", "region"}) {
            for (Inferred inferred : found) {
                if (type.equals(inferred.type)) {
                    return inferred;
                }
            }
        }
        return null;
    }

    private static String actorType(J.Identifier identifier) {
        JavaType type = identifier.getType();
        if (type instanceof JavaType.Variable) {
            type = ((JavaType.Variable) type).getType();
        }
        if (TypeUtils.isAssignableTo("org.bukkit.entity.Entity", type)) return "entity";
        if (TypeUtils.isAssignableTo("org.bukkit.Location", type)) return "location";
        if (TypeUtils.isAssignableTo("org.bukkit.Chunk", type)) return "region";
        return null;
    }

    static final class Inferred {
        final String type;
        final String name;

        Inferred(String type, String name) {
            this.type = type;
            this.name = name;
        }
    }
}
