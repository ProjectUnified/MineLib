package io.github.projectunified.minelib.rewrite.scheduler;

import org.junit.jupiter.api.Test;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

import static org.openrewrite.java.Assertions.java;

class BukkitSchedulerToMineLibTest implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.parser(JavaParser.fromJavaVersion().classpath(JavaParser.runtimeClasspath()));
        spec.typeValidationOptions(TypeValidation.none());
    }

    @Test
    void migratesGlobalTask() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib()),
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
                                import io.github.projectunified.minelib.spigot.scheduler.global.GlobalScheduler;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Runnable task) {
                                        GlobalScheduler.get(plugin).run(task);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migratesAsyncTimer() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib()),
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
                                import io.github.projectunified.minelib.spigot.scheduler.async.AsyncScheduler;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Runnable task) {
                                        AsyncScheduler.get(plugin).runTimer(task, 20L, 40L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void infersEntitySchedulerFromCapturedPlayer() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib()),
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
                                import io.github.projectunified.minelib.spigot.scheduler.entity.EntityScheduler;
                                import org.bukkit.entity.Player;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Player player) {
                                        EntityScheduler.get(plugin, player).runLater(() -> player.sendMessage("hi"), 20L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void usesExplicitLocationScheduler() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib("location", "location")),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.Location;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Location location) {
                                        Bukkit.getScheduler().runTaskLater(plugin, () -> System.out.println(location), 1L);
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.scheduler.location.LocationScheduler;
                                import org.bukkit.Location;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin, Location location) {
                                        LocationScheduler.get(plugin, location).runLater(() -> System.out.println(location), 1L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migratesBukkitRunnable() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib()),
                java(
                        """
                                import org.bukkit.plugin.Plugin;
                                import org.bukkit.scheduler.BukkitRunnable;

                                class A extends BukkitRunnable {
                                    @Override
                                    public void run() {
                                    }

                                    void start(Plugin plugin) {
                                        this.runTaskTimer(plugin, 20L, 40L);
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.scheduler.global.GlobalScheduler;
                                import org.bukkit.plugin.Plugin;

                                class A implements Runnable {
                                    @Override
                                    public void run() {
                                    }

                                    void start(Plugin plugin) {
                                        GlobalScheduler.get(plugin).runTimer(this, 20L, 40L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void migratesSelfCancellingBukkitRunnable() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib()),
                java(
                        """
                                import org.bukkit.plugin.Plugin;
                                import org.bukkit.scheduler.BukkitRunnable;

                                class A extends BukkitRunnable {
                                    @Override
                                    public void run() {
                                        cancel();
                                    }

                                    void start(Plugin plugin) {
                                        this.runTaskTimer(plugin, 20L, 40L);
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.scheduler.global.GlobalScheduler;
                                import org.bukkit.plugin.Plugin;

                                import java.util.function.BooleanSupplier;

                                class A implements BooleanSupplier {

                                    @Override
                                    public boolean getAsBoolean() {
                                        boolean shouldContinue = true;
                                        shouldContinue = false;
                                        return shouldContinue;
                                    }

                                    void start(Plugin plugin) {
                                        GlobalScheduler.get(plugin).runTimer(this, 20L, 40L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void convertsUnusedConsumerToRunnable() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib()),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin) {
                                        Bukkit.getScheduler().runTaskLater(plugin, task -> System.out.println("x"), 20L);
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.scheduler.global.GlobalScheduler;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin) {
                                        GlobalScheduler.get(plugin).runLater(() -> (task -> System.out.println("x")).accept(null), 20L);
                                    }
                                }
                                """
                )
        );
    }

    @Test
    void convertsSelfCancellingConsumerToBooleanSupplier() {
        rewriteRun(
                spec -> spec.recipe(new BukkitSchedulerToMineLib()),
                java(
                        """
                                import org.bukkit.Bukkit;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin) {
                                        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
                                            System.out.println("x");
                                            task.cancel();
                                        }, 20L, 40L);
                                    }
                                }
                                """,
                        """
                                import io.github.projectunified.minelib.spigot.scheduler.global.GlobalScheduler;
                                import org.bukkit.plugin.Plugin;

                                class A {
                                    void run(Plugin plugin) {
                                        GlobalScheduler.get(plugin).runTimer(() -> {
                                            boolean shouldContinue = true;
                                            System.out.println("x");
                                            shouldContinue = false;
                                            return shouldContinue;
                                        }, 20L, 40L);
                                    }
                                }
                                """
                )
        );
    }
}
