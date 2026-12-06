package com.xzavier0722.mc.plugin.slimefun4.storage.controller;

import io.github.thebusybiscuit.slimefun4.core.config.SlimefunDatabaseManager;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;

/** In-memory block-data fixture. Tests exercise machine processing, not database durability. */
public final class SupremeTestStorage extends SlimefunDatabaseManager {
    private final Map<Location, SlimefunBlockData> records = new HashMap<>();
    private final BlockDataController blocks = new BlockDataController() {
        @Override public SlimefunBlockData getBlockData(Location at) { return records.get(at); }
        @Override public SlimefunBlockData getBlockDataFromCache(Location at) { return records.get(at); }
    };
    public SupremeTestStorage(Slimefun plugin) throws Exception {
        super(plugin);
        Field field = Slimefun.class.getDeclaredField("databaseManager");
        field.setAccessible(true);
        field.set(plugin, this);
    }
    public SlimefunBlockData record(Location at, String id, int durability) {
        SlimefunBlockData data = new SlimefunBlockData(at, id) {
            { setIsDataLoaded(true); }
            @Override public void scheduleUpdateData(String key) {}
        };
        data.setData("durability", Integer.toString(durability));
        records.put(at, data);
        return data;
    }
    public void menu(Location at, BlockMenu menu) {
        records.get(at).setBlockMenu(menu);
    }
    @Override public BlockDataController getBlockDataController() { return blocks; }
    @Override public void shutdown() {}
}
