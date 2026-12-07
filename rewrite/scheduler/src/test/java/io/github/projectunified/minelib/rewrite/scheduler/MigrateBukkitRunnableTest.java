package io.github.projectunified.minelib.rewrite.scheduler;

import org.junit.jupiter.api.Test;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

import static org.openrewrite.java.Assertions.java;

class MigrateBukkitRunnableTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.parser(JavaParser.fromJavaVersion().classpath(JavaParser.runtimeClasspath()));
        spec.typeValidationOptions(TypeValidation.none());
    }

    @Test
    void convertsToRunnable() {
        rewriteRun(
                spec -> spec.recipe(new MigrateBukkitRunnable()),
                java(
                        """
                                import org.bukkit.scheduler.BukkitRunnable;

                                class A extends BukkitRunnable {
                                    @Override
                                    public void run() {
                                    }
                                }
                                """,
                        """
                                class A implements Runnable {
                                    @Override
                                    public void run() {
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void convertsSelfCancellingToBooleanSupplier() {
        rewriteRun(
                spec -> spec.recipe(new MigrateBukkitRunnable()),
                java(
                        """
                                import org.bukkit.scheduler.BukkitRunnable;

                                class A extends BukkitRunnable {
                                    private int count = 3;

                                    @Override
                                    public void run() {
                                        if (--count <= 0) {
                                            cancel();
                                        }
                                        System.out.println(count);
                                    }
                                }
                                """,
                        """
                                import java.util.function.BooleanSupplier;

                                class A implements BooleanSupplier {
                                    private int count = 3;

                                    @Override
                                    public boolean getAsBoolean() {
                                        boolean shouldContinue = true;
                                        if (--count <= 0) {
                                            shouldContinue = false;
                                        }
                                        System.out.println(count);
                                        return shouldContinue;
                                    }
                                }
                                """
                )
        );
    }
}
