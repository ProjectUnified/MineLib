package io.github.projectunified.minelib.rewrite.v2;

import org.junit.jupiter.api.Test;
import org.openrewrite.PrintOutputCapture;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.maven.Assertions.pomXml;

class MigrateToV2Test implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.github.projectunified.minelib.MigrateToV2");
        spec.parser(JavaParser.fromJavaVersion().classpath(JavaParser.runtimeClasspath()));
        spec.markerPrinter(PrintOutputCapture.MarkerPrinter.SEARCH_MARKERS_ONLY);
    }

    @Test
    void migratesPackage() {
        rewriteRun(
                java(
                        """
                                import io.github.projectunified.minelib.plugin.base.BasePlugin;

                                class MyPlugin extends BasePlugin {
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.plugin.base.BasePlugin;

                                class MyPlugin extends BasePlugin {
                                }
                                """
                )
        );
    }

    @Test
    void migratesPlatform() {
        rewriteRun(
                java(
                        """
                                import io.github.projectunified.minelib.scheduler.common.util.Platform;

                                class A {
                                    boolean folia() {
                                        return Platform.FOLIA.isPlatform();
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.platform.Platform;

                                class A {
                                    boolean folia() {
                                        return Platform.FOLIA.isPlatform();
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void simplifiesListenerComponent() {
        rewriteRun(
                java(
                        """
                                import io.github.projectunified.minelib.plugin.listener.ListenerComponent;

                                class A implements ListenerComponent {
                                }
                                """,
                        """
                                import org.bukkit.event.Listener;

                                class A implements Listener {
                                }
                                """
                )
        );
    }

    @Test
    void keepsLoadableForOverriddenLifecycleMethod() {
        rewriteRun(
                java(
                        """
                                import io.github.projectunified.minelib.plugin.listener.ListenerComponent;

                                class A implements ListenerComponent {
                                    @Override
                                    public void enable() {
                                        ListenerComponent.super.enable();
                                        System.out.println("enabled");
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.plugin.base.Loadable;
                                import org.bukkit.event.Listener;

                                class A implements Listener, Loadable {
                                    @Override
                                    public void enable() {
                                        System.out.println("enabled");
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void keepsLoadableForLifecycleMethodWithoutSuperCall() {
        rewriteRun(
                java(
                        """
                                import io.github.projectunified.minelib.plugin.listener.ListenerComponent;

                                class A implements ListenerComponent {
                                    @Override
                                    public void disable() {
                                        System.out.println("disabled");
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.plugin.base.Loadable;
                                import org.bukkit.event.Listener;

                                class A implements Listener, Loadable {
                                    @Override
                                    public void disable() {
                                        System.out.println("disabled");
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void replacesTaskGetPlugin() {
        rewriteRun(
                spec -> spec.recipe(new ReplaceTaskGetPlugin())
                        .parser(JavaParser.fromJavaVersion().classpath(JavaParser.runtimeClasspath()))
                        .typeValidationOptions(TypeValidation.none()),
                java(
                        """
                                import io.github.projectunified.minelib.scheduler.common.task.Task;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    Plugin plugin(Task task) {
                                        return task.getPlugin();
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.scheduler.common.task.Task;
                                import io.github.projectunified.minelib.spigot.scheduler.common.TaskUtils;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    Plugin plugin(Task task) {
                                        return TaskUtils.getPlugin(task);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migratesDependency() {
        rewriteRun(
                pomXml(
                        """
                                <project>
                                    <modelVersion>4.0.0</modelVersion>
                                    <groupId>com.example</groupId>
                                    <artifactId>example</artifactId>
                                    <version>1.0.0</version>
                                    <dependencies>
                                        <dependency>
                                            <groupId>io.github.projectunified</groupId>
                                            <artifactId>minelib-plugin-base</artifactId>
                                            <version>1.3.0</version>
                                        </dependency>
                                    </dependencies>
                                </project>
                                """,
                        """
                                <project>
                                    <modelVersion>4.0.0</modelVersion>
                                    <groupId>com.example</groupId>
                                    <artifactId>example</artifactId>
                                    <version>1.0.0</version>
                                    <dependencies>
                                        <dependency>
                                            <groupId>io.github.projectunified</groupId>
                                            <artifactId>minelib-spigot-plugin-base</artifactId>
                                            <version>1.3.0</version>
                                        </dependency>
                                    </dependencies>
                                </project>
                                """
                )
        );
    }
}
