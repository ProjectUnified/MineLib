package io.github.projectunified.minelib.rewrite.scheduler;

import org.junit.jupiter.api.Test;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

import static org.openrewrite.java.Assertions.java;

class BukkitSchedulerToFoliaTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.parser(JavaParser.fromJavaVersion().classpath(JavaParser.runtimeClasspath()));
        spec.typeValidationOptions(TypeValidation.none());
    }

    @Test
    void migratesGlobalTask() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToFolia()),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Runnable task) {
                                        Bukkit.getScheduler().runTask(plugin, task);
                                    }
                                }
                                """,
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Runnable task) {
                                        Bukkit.getGlobalRegionScheduler().run(plugin, t -> ((Runnable) task).run());
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migratesAsyncTimer() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToFolia()),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Runnable task) {
                                        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, 20L, 40L);
                                    }
                                }
                                """,
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                import java.util.concurrent.TimeUnit;

                                class A {
                                    void run(Plugin plugin, Runnable task) {
                                        Bukkit.getAsyncScheduler().runAtFixedRate(plugin, t -> ((Runnable) task).run(), 20L * 50L, 40L * 50L, TimeUnit.MILLISECONDS);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void infersEntitySchedulerFromCapturedPlayer() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToFolia()),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.entity.Player;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Player player) {
                                        Bukkit.getScheduler().runTaskLater(plugin, () -> player.sendMessage("hi"), 20L);
                                    }
                                }
                                """,
                        """
                                import org.bukkit.entity.Player;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Player player) {
                                        player.getScheduler().runDelayed(plugin, t -> ((Runnable) () -> player.sendMessage("hi")).run(), null, 20L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void usesExplicitLocationScheduler() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToFolia("location", "location")),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.Location;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Runnable task, Location location) {
                                        Bukkit.getScheduler().runTaskLater(plugin, task, 1L);
                                    }
                                }
                                """,
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.Location;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Runnable task, Location location) {
                                        Bukkit.getRegionScheduler().runDelayed(plugin, location, t -> ((Runnable) task).run(), 1L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migratesBukkitRunnable() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToFolia()),
                java(
                        """
                                import org.bukkit.plugin.Plugin;
                                import org.bukkit.scheduler.BukkitRunnable;

                                class A extends BukkitRunnable {
                                    @Override
                                    public void run() {
                                    }

                                    void start(Plugin plugin) {
                                        this.runTaskTimerAsynchronously(plugin, 20L, 40L);
                                    }
                                }
                                """,
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                import java.util.concurrent.TimeUnit;

                                class A implements Runnable {
                                    @Override
                                    public void run() {
                                    }

                                    void start(Plugin plugin) {
                                        Bukkit.getAsyncScheduler().runAtFixedRate(plugin, t -> ((Runnable) this).run(), 20L * 50L, 40L * 50L, TimeUnit.MILLISECONDS);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void passesConsumerAsScheduledTaskConsumer() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToFolia()),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin) {
                                        Bukkit.getScheduler().runTaskLater(plugin, task -> task.cancel(), 20L);
                                    }
                                }
                                """,
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin) {
                                        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> task.cancel(), 20L);
                                    }
                                }
                                """
                )
        );
    }
}
