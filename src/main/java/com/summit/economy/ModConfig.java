package com.summit.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "economysummit.json");
    public static ConfigData CONFIG = new ConfigData();

    public static class ConfigData {
        public double startingBalance = 1000.0;
        public double killStealPercentage = 10.0;
        public double minBalanceToSteal = 100.0;
        public String currencySymbol = "$";
        public Map<String, CategoryConfig> shopCategories = defaultCategories();
    }

    public static class CategoryConfig {
        public String displayName;
        public String icon;
        public int slot;
        public List<ShopItemConfig> items;

        public CategoryConfig(String displayName, String icon, int slot, List<ShopItemConfig> items) {
            this.displayName = displayName;
            this.icon = icon;
            this.slot = slot;
            this.items = items;
        }
    }

    public static class ShopItemConfig {
        public String item;
        public double buyPrice;
        public double sellPrice;
        public int slot;

        public ShopItemConfig(String item, double buyPrice, double sellPrice, int slot) {
            this.item = item;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
            this.slot = slot;
        }
    }

    private static Map<String, CategoryConfig> defaultCategories() {
        Map<String, CategoryConfig> map = new LinkedHashMap<>();

        map.put("end", new CategoryConfig("§5§lEnd Shop", "minecraft:end_stone", 10, List.of(
                new ShopItemConfig("minecraft:end_stone", 15.0, 5.0, 10),
                new ShopItemConfig("minecraft:ender_pearl", 150.0, 30.0, 11),
                new ShopItemConfig("minecraft:shulker_shell", 2500.0, 600.0, 12),
                new ShopItemConfig("minecraft:chorus_fruit", 40.0, 10.0, 13),
                new ShopItemConfig("minecraft:purpur_block", 25.0, 6.0, 14)
        )));

        map.put("nether", new CategoryConfig("§c§lNether Shop", "minecraft:netherrack", 11, List.of(
                new ShopItemConfig("minecraft:blaze_rod", 300.0, 75.0, 10),
                new ShopItemConfig("minecraft:quartz", 20.0, 5.0, 11),
                new ShopItemConfig("minecraft:glowstone_dust", 35.0, 8.0, 12),
                new ShopItemConfig("minecraft:soul_sand", 25.0, 6.0, 13),
                new ShopItemConfig("minecraft:ghast_tear", 800.0, 200.0, 14),
                new ShopItemConfig("minecraft:nether_wart", 50.0, 12.0, 15)
        )));

        map.put("gear", new CategoryConfig("§b§lGear & PvP", "minecraft:diamond_sword", 12, List.of(
                new ShopItemConfig("minecraft:obsidian", 100.0, 20.0, 10),
                new ShopItemConfig("minecraft:end_crystal", 1200.0, 300.0, 11),
                new ShopItemConfig("minecraft:totem_of_undying", 5000.0, 1000.0, 12),
                new ShopItemConfig("minecraft:golden_apple", 400.0, 100.0, 13),
                new ShopItemConfig("minecraft:experience_bottle", 80.0, 20.0, 14),
                new ShopItemConfig("minecraft:respawn_anchor", 1500.0, 350.0, 15)
        )));

        map.put("food", new CategoryConfig("§6§lFood & Farming", "minecraft:golden_carrot", 13, List.of(
                new ShopItemConfig("minecraft:golden_carrot", 40.0, 10.0, 10),
                new ShopItemConfig("minecraft:cooked_beef", 15.0, 4.0, 11),
                new ShopItemConfig("minecraft:sugar_cane", 20.0, 5.0, 12),
                new ShopItemConfig("minecraft:melon_slice", 10.0, 2.0, 13),
                new ShopItemConfig("minecraft:cactus", 15.0, 3.0, 14),
                new ShopItemConfig("minecraft:bamboo", 12.0, 3.0, 15)
        )));

        map.put("redstone", new CategoryConfig("§4§lBlocks & Redstone", "minecraft:redstone", 14, List.of(
                new ShopItemConfig("minecraft:redstone", 25.0, 6.0, 10),
                new ShopItemConfig("minecraft:hopper", 450.0, 100.0, 11),
                new ShopItemConfig("minecraft:piston", 120.0, 30.0, 12),
                new ShopItemConfig("minecraft:observer", 150.0, 35.0, 13),
                new ShopItemConfig("minecraft:slime_block", 350.0, 80.0, 14),
                new ShopItemConfig("minecraft:tnt", 200.0, 45.0, 15)
        )));

        map.put("ores", new CategoryConfig("§3§lOres & Minerals", "minecraft:diamond", 15, List.of(
                new ShopItemConfig("minecraft:coal", 15.0, 4.0, 10),
                new ShopItemConfig("minecraft:iron_ingot", 60.0, 15.0, 11),
                new ShopItemConfig("minecraft:gold_ingot", 80.0, 20.0, 12),
                new ShopItemConfig("minecraft:diamond", 500.0, 125.0, 13),
                new ShopItemConfig("minecraft:emerald", 250.0, 60.0, 14),
                new ShopItemConfig("minecraft:netherite_ingot", 8000.0, 2000.0, 15)
        )));

        map.put("spawners", new CategoryConfig("§d§lSpawners & Mob Drops", "minecraft:spawner", 16, List.of(
                new ShopItemConfig("minecraft:spawner", 50000.0, 10000.0, 10),
                new ShopItemConfig("minecraft:gunpowder", 45.0, 10.0, 11),
                new ShopItemConfig("minecraft:bone", 20.0, 5.0, 12),
                new ShopItemConfig("minecraft:string", 15.0, 4.0, 13),
                new ShopItemConfig("minecraft:rotten_flesh", 10.0, 2.0, 14)
        )));

        map.put("misc", new CategoryConfig("§e§lBuilding & Misc", "minecraft:oak_log", 22, List.of(
                new ShopItemConfig("minecraft:oak_log", 20.0, 5.0, 10),
                new ShopItemConfig("minecraft:glass", 15.0, 4.0, 11),
                new ShopItemConfig("minecraft:white_wool", 25.0, 6.0, 12),
                new ShopItemConfig("minecraft:water_bucket", 100.0, 25.0, 13),
                new ShopItemConfig("minecraft:lava_bucket", 150.0, 35.0, 14),
                new ShopItemConfig("minecraft:name_tag", 600.0, 150.0, 15)
        )));

        return map;
    }

    public static void load() {
        try {
            if (!CONFIG_FILE.exists()) {
                CONFIG_FILE.getParentFile().mkdirs();
                save();
            } else {
                try (FileReader reader = new FileReader(CONFIG_FILE)) {
                    ConfigData loaded = GSON.fromJson(reader, ConfigData.class);
                    if (loaded != null) {
                        CONFIG = loaded;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(CONFIG, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
