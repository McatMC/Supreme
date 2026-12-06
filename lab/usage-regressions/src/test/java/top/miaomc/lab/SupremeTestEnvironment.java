package top.miaomc.lab;

import com.xzavier0722.mc.plugin.slimefun4.storage.controller.SupremeTestStorage;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import java.nio.file.Path;
import java.util.jar.JarFile;
import com.github.relativobr.supreme.Supreme;
import org.bukkit.World;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

abstract class SupremeTestEnvironment {
    @TempDir Path directory;
    ServerMock server;
    World world;
    TestSupreme plugin;
    SupremeTestStorage storage;

    @BeforeEach void start() throws Exception {
        server = MockBukkit.mock();
        Slimefun slimefun;
        try (JarFile jar = new JarFile(Path.of(Slimefun.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toFile())) {
            slimefun = new Slimefun(new JavaPluginLoader(server),
                new PluginDescriptionFile(jar.getInputStream(jar.getJarEntry("plugin.yml"))),
                directory.resolve("Slimefun").toFile(), directory.resolve("Slimefun.jar").toFile());
        }
        server.getPluginManager().registerLoadedPlugin(slimefun);
        server.getPluginManager().enablePlugin(slimefun);
        Slimefun.getCfg().setValue("URID.enable-tickers", true);
        storage = new SupremeTestStorage(slimefun);
        plugin = MockBukkit.loadWith(TestSupreme.class, new PluginDescriptionFile(new java.io.StringReader(
            "name: SupremeUsageTests\nversion: 1.0\nmain: top.miaomc.lab.SupremeTestEnvironment$TestSupreme\napi-version: '1.21'\ndepend: [Slimefun]\n")));
        world = server.addSimpleWorld("supreme_usage_tests");
    }
    @AfterEach void stop() { MockBukkit.unmock(); }

    static void setStatic(String fieldName, Object value) {
        try {
            var field = Supreme.class.getDeclaredField(fieldName);
            field.setAccessible(true);field.set(null,value);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    public static class TestSupreme extends Supreme {
        @Override public void onEnable() { setStatic("instance", this); }
        @Override public void onDisable() { setStatic("instance", null);setStatic("localization", null); }
    }
}
