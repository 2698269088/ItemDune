package top.mcocet.itemDume;

import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;

public class SchedulerCompat {

    private final JavaPlugin plugin;
    private final boolean isFolia;
    private Object globalRegionScheduler;
    private Object regionScheduler;
    private Method runAtFixedRateMethod;
    private Method executeMethod;
    private Method cancelTasksMethod;
    private Object scheduledTask;

    public SchedulerCompat(JavaPlugin plugin, boolean isFolia) {
        this.plugin = plugin;
        this.isFolia = isFolia;
        if (isFolia) {
            initFolia();
        }
    }

    public SchedulerCompat(JavaPlugin plugin) {
        this(plugin, detectFolia(plugin));
    }

    private static boolean detectFolia(JavaPlugin plugin) {
        try {
            Class.forName("io.papermc.paper.threadedregions.scheduler.RegionScheduler");
            plugin.getServer().getClass().getMethod("getGlobalRegionScheduler");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void initFolia() {
        try {
            Class<?> regionSchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.RegionScheduler");
            Class<?> globalRegionSchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");

            Method getGlobalScheduler = plugin.getServer().getClass().getMethod("getGlobalRegionScheduler");
            globalRegionScheduler = getGlobalScheduler.invoke(plugin.getServer());

            Method getRegionScheduler = plugin.getServer().getClass().getMethod("getRegionScheduler");
            regionScheduler = getRegionScheduler.invoke(plugin.getServer());

            runAtFixedRateMethod = findMethod(globalRegionSchedulerClass, "runAtFixedRate", 4);
            executeMethod = regionSchedulerClass.getMethod("execute", Plugin.class, Location.class, Runnable.class);
            cancelTasksMethod = findMethod(globalRegionSchedulerClass, "cancelTasks", 1);
        } catch (Exception e) {
            plugin.getLogger().severe("Folia 调度器初始化失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Method findMethod(Class<?> clazz, String methodName, int parameterCount) {
        for (Method method : clazz.getMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == parameterCount) {
                return method;
            }
        }
        return null;
    }

    public boolean isFolia() {
        return isFolia;
    }

    public void runTaskTimer(Runnable task, long delay, long period) {
        if (isFolia) {
            try {
                Class<?> consumerClass = Class.forName("java.util.function.Consumer");
                Object consumer = java.lang.reflect.Proxy.newProxyInstance(
                        consumerClass.getClassLoader(),
                        new Class<?>[]{consumerClass},
                        (proxy, method, args) -> {
                            if (method.getName().equals("accept")) {
                                task.run();
                            }
                            return null;
                        });
                scheduledTask = runAtFixedRateMethod.invoke(
                        globalRegionScheduler, plugin, consumer, Math.max(1L, delay), period);
            } catch (Exception e) {
                plugin.getLogger().severe("Folia调度器调用失败: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            plugin.getServer().getScheduler().runTaskTimer(plugin, task, delay, period);
        }
    }

    public void runTask(Location location, Runnable task) {
        if (isFolia) {
            try {
                executeMethod.invoke(regionScheduler, plugin, location, task);
            } catch (Exception e) {
                plugin.getLogger().warning("Folia区域调度器调用失败: " + e.getMessage());
                task.run();
            }
        } else {
            task.run();
        }
    }

    public void cancelAllTasks() {
        if (isFolia) {
            try {
                if (scheduledTask != null) {
                    Class<?> scheduledTaskClass = Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");
                    Method cancelMethod = scheduledTaskClass.getMethod("cancel");
                    cancelMethod.invoke(scheduledTask);
                    scheduledTask = null;
                }
                cancelTasksMethod.invoke(globalRegionScheduler, plugin);
            } catch (Exception e) {
                plugin.getLogger().warning("取消Folia任务失败: " + e.getMessage());
            }
        } else {
            plugin.getServer().getScheduler().cancelTasks(plugin);
        }
    }
}
