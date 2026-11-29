package com.betterpvp.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("betterpvp.json");

    public boolean enableQuickSwitch = true;
    public List<QuickSwitchInstance> instances = new ArrayList<>();

    public static class QuickSwitchInstance {
        public String name;
        public int startSlot; // 1-9
        public int targetSlot; // 1-9
        public boolean switchBack;
        public boolean switchOnMiss = true; // 新增：空挥时是否切换（默认开启）

        public QuickSwitchInstance(String name, int startSlot, int targetSlot, boolean switchBack) {
            this.name = name;
            this.startSlot = startSlot;
            this.targetSlot = targetSlot;
            this.switchBack = switchBack;
            this.switchOnMiss = true;
        }
    }

    public static ModConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try (FileReader reader = new FileReader(CONFIG_PATH.toFile())) {
                ModConfig config = GSON.fromJson(reader, ModConfig.class);
                if (config.instances == null) config.instances = new ArrayList<>();
                return config;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        ModConfig config = new ModConfig();
        config.instances.add(new QuickSwitchInstance("默认配置", 1, 7, true));
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (FileWriter writer = new FileWriter(CONFIG_PATH.toFile())) {
                GSON.toJson(this, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}