package com.summit.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Arrays;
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
        public int quantity = 1;
        public double buyPrice;
        public double sellPrice;
        public JsonElement components;

        public ShopItemConfig(String item, double buyPrice, double sellPrice) {
            this(item, 1, buyPrice, sellPrice, null);
        }

        public ShopItemConfig(String item, int quantity, double buyPrice, double sellPrice, JsonElement components) {
            this.item = item;
            this.quantity = Math.max(1, quantity);
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
            this.components = components;
        }

        public int getSafeQuantity() {
            return quantity > 0 ? quantity : 1;
        }
    }

    private static ShopItemConfig entry(String id, double buy, double sell) {
        return new ShopItemConfig("minecraft:" + id, 1, buy, sell, null);
    }

    private static Map<String, CategoryConfig> defaultCategories() {
        Map<String, CategoryConfig> map = new LinkedHashMap<>();

        map.put("armor", new CategoryConfig("§bArmor", "minecraft:diamond_chestplate", 10, Arrays.asList(
                entry("leather_helmet", 100, 50),
                entry("leather_chestplate", 160, 80),
                entry("leather_leggings", 140, 70),
                entry("leather_boots", 80, 40),
                entry("iron_helmet", 300, 120),
                entry("iron_chestplate", 480, 190),
                entry("iron_leggings", 420, 170),
                entry("iron_boots", 240, 95),
                entry("diamond_helmet", 2500, 1000),
                entry("diamond_chestplate", 4000, 1600),
                entry("diamond_leggings", 3500, 1400),
                entry("diamond_boots", 2000, 800),
                entry("netherite_helmet", 12000, 4500),
                entry("netherite_chestplate", 18000, 7000),
                entry("netherite_leggings", 16000, 6000),
                entry("netherite_boots", 10000, 4000)
        )));

        map.put("tools", new CategoryConfig("§3Weapons & Tools", "minecraft:diamond_sword", 11, Arrays.asList(
                entry("diamond_sword", 1200, 500),
                entry("diamond_pickaxe", 1800, 700),
                entry("diamond_axe", 1800, 700),
                entry("netherite_sword", 10000, 4000),
                entry("netherite_pickaxe", 12000, 4800),
                entry("bow", 250, 100),
                entry("arrow", 10, 2),
                entry("mace", 25000, 9000),
                entry("elytra", 35000, 12000)
        )));

        map.put("pvp", new CategoryConfig("§cPvP & Combat", "minecraft:end_crystal", 12, Arrays.asList(
                entry("obsidian", 100, 25),
                entry("end_crystal", 1200, 350),
                entry("respawn_anchor", 1500, 400),
                entry("glowstone", 120, 30),
                entry("totem_of_undying", 5000, 1500),
                entry("golden_apple", 400, 120),
                entry("experience_bottle", 80, 20)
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
        try {
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(CONFIG, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
