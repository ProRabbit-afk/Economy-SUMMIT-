package com.summit.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
        public double buyPrice;
        public double sellPrice;

        public ShopItemConfig(String item, double buyPrice, double sellPrice) {
            this.item = item;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
        }
    }

    private static ShopItemConfig entry(String id, double buy, double sell) {
        return new ShopItemConfig("minecraft:" + id, buy, sell);
    }

    private static Map<String, CategoryConfig> defaultCategories() {
        Map<String, CategoryConfig> map = new LinkedHashMap<>();

        map.put("armor", new CategoryConfig("§bArmor", "minecraft:diamond_chestplate", 10, Arrays.asList(
                entry("leather_helmet", 100, 50),
                entry("leather_chestplate", 160, 80),
                entry("leather_leggings", 140, 70),
                entry("leather_boots", 80, 40),
                entry("chainmail_helmet", 250, 100),
                entry("chainmail_chestplate", 400, 160),
                entry("chainmail_leggings", 350, 140),
                entry("chainmail_boots", 200, 80),
                entry("iron_helmet", 300, 120),
                entry("iron_chestplate", 480, 190),
                entry("iron_leggings", 420, 170),
                entry("iron_boots", 240, 95),
                entry("golden_helmet", 400, 160),
                entry("golden_chestplate", 640, 250),
                entry("golden_leggings", 560, 220),
                entry("golden_boots", 320, 130),
                entry("diamond_helmet", 2500, 1000),
                entry("diamond_chestplate", 4000, 1600),
                entry("diamond_leggings", 3500, 1400),
                entry("diamond_boots", 2000, 800),
                entry("netherite_helmet", 12000, 4500),
                entry("netherite_chestplate", 18000, 7000),
                entry("netherite_leggings", 16000, 6000),
                entry("netherite_boots", 10000, 4000),
                entry("turtle_helmet", 1500, 500),
                entry("shield", 200, 80)
        )));

        map.put("tools", new CategoryConfig("§3Weapons & Tools", "minecraft:diamond_sword", 11, Arrays.asList(
                entry("iron_sword", 150, 60),
                entry("iron_pickaxe", 200, 80),
                entry("iron_axe", 200, 80),
                entry("iron_shovel", 100, 40),
                entry("diamond_sword", 1200, 500),
                entry("diamond_pickaxe", 1800, 700),
                entry("diamond_axe", 1800, 700),
                entry("diamond_shovel", 700, 250),
                entry("netherite_sword", 10000, 4000),
                entry("netherite_pickaxe", 12000, 4800),
                entry("netherite_axe", 12000, 4800),
                entry("netherite_shovel", 8000, 3000),
                entry("bow", 250, 100),
                entry("crossbow", 450, 180),
                entry("arrow", 10, 2),
                entry("spectral_arrow", 35, 10),
                entry("trident", 8500, 3000),
                entry("mace", 25000, 9000),
                entry("flint_and_steel", 120, 40),
                entry("shears", 120, 45),
                entry("fishing_rod", 150, 50),
                entry("elytra", 35000, 12000),
                entry("firework_rocket", 40, 10)
        )));

        map.put("pvp", new CategoryConfig("§cPvP & Combat", "minecraft:end_crystal", 12, Arrays.asList(
                entry("obsidian", 100, 25),
                entry("crying_obsidian", 250, 60),
                entry("end_crystal", 1200, 350),
                entry("respawn_anchor", 1500, 400),
                entry("glowstone", 120, 30),
                entry("totem_of_undying", 5000, 1500),
                entry("golden_apple", 400, 120),
                entry("enchanted_golden_apple", 15000, 5000),
                entry("experience_bottle", 80, 20),
                entry("ender_pearl", 150, 40),
                entry("cobweb", 250, 60),
                entry("tnt", 200, 50)
        )));

        map.put("ores", new CategoryConfig("§eOres & Minerals", "minecraft:diamond", 13, Arrays.asList(
                entry("coal", 15, 5),
                entry("charcoal", 15, 5),
                entry("copper_ingot", 25, 8),
                entry("iron_ingot", 60, 20),
                entry("gold_ingot", 80, 28),
                entry("lapis_lazuli", 30, 10),
                entry("redstone", 25, 8),
                entry("emerald", 250, 80),
                entry("diamond", 500, 180),
                entry("quartz", 25, 8),
                entry("amethyst_shard", 45, 15),
                entry("ancient_debris", 3500, 1200),
                entry("netherite_scrap", 4000, 1400),
                entry("netherite_ingot", 16000, 5500),
                entry("coal_block", 135, 45),
                entry("iron_block", 540, 180),
                entry("gold_block", 720, 250),
                entry("diamond_block", 4500, 1620),
                entry("emerald_block", 2250, 720)
        )));

        map.put("blocks", new CategoryConfig("§6Building Blocks", "minecraft:bricks", 14, Arrays.asList(
                entry("cobblestone", 5, 1),
                entry("stone", 10, 3),
                entry("smooth_stone", 15, 4),
                entry("stone_bricks", 15, 4),
                entry("deepslate", 10, 2),
                entry("cobbled_deepslate", 8, 2),
                entry("deepslate_bricks", 18, 5),
                entry("dirt", 5, 1),
                entry("grass_block", 15, 3),
                entry("sand", 10, 3),
                entry("red_sand", 12, 3),
                entry("gravel", 10, 3),
                entry("glass", 15, 4),
                entry("tinted_glass", 60, 15),
                entry("white_wool", 25, 8),
                entry("white_concrete", 20, 6),
                entry("black_concrete", 20, 6),
                entry("terracotta", 18, 5),
                entry("bricks", 30, 10),
                entry("bookshelf", 150, 45),
                entry("sea_lantern", 180, 50),
                entry("lantern", 80, 25)
        )));

        map.put("wood", new CategoryConfig("§2Wood & Logs", "minecraft:oak_log", 15, Arrays.asList(
                entry("oak_log", 20, 6),
                entry("spruce_log", 20, 6),
                entry("birch_log", 20, 6),
                entry("jungle_log", 22, 7),
                entry("acacia_log", 22, 7),
                entry("dark_oak_log", 22, 7),
                entry("mangrove_log", 25, 8),
                entry("cherry_log", 28, 9),
                entry("bamboo_block", 20, 6),
                entry("crimson_stem", 35, 10),
                entry("warped_stem", 35, 10)
        )));

        map.put("redstone", new CategoryConfig("§4Redstone & Tech", "minecraft:redstone_block", 16, Arrays.asList(
                entry("redstone", 25, 8),
                entry("redstone_torch", 30, 8),
                entry("redstone_block", 225, 72),
                entry("repeater", 90, 25),
                entry("comparator", 130, 35),
                entry("piston", 140, 40),
                entry("sticky_piston", 220, 65),
                entry("observer", 160, 45),
                entry("hopper", 450, 130),
                entry("dropper", 80, 20),
                entry("dispenser", 120, 30),
                entry("crafter", 250, 70),
                entry("slime_block", 350, 100),
                entry("honey_block", 350, 100),
                entry("target", 120, 30),
                entry("lever", 15, 3),
                entry("tripwire_hook", 45, 12)
        )));

        map.put("food", new CategoryConfig("§aFood & Farming", "minecraft:golden_carrot", 19, Arrays.asList(
                entry("golden_carrot", 40, 12),
                entry("cooked_beef", 20, 6),
                entry("cooked_porkchop", 20, 6),
                entry("cooked_chicken", 15, 4),
                entry("cooked_mutton", 15, 4),
                entry("cooked_salmon", 18, 5),
                entry("bread", 12, 3),
                entry("baked_potato", 12, 3),
                entry("apple", 15, 4),
                entry("melon_slice", 8, 2),
                entry("sweet_berries", 10, 3),
                entry("chorus_fruit", 40, 12),
                entry("wheat", 15, 5),
                entry("wheat_seeds", 5, 1),
                entry("carrot", 12, 4),
                entry("potato", 12, 4),
                entry("beetroot", 12, 4),
                entry("sugar_cane", 20, 6),
                entry("cactus", 15, 4),
                entry("bamboo", 12, 3),
entry("pumpkin", 25, 8),
entry("melon", 45, 15),
entry("bone_meal", 15, 4)
)));
map.put("mobs", new CategoryConfig("§dSpawners & Drops", "minecraft:spawner", 20, Arrays.asList(
entry("spawner", 50000, 15000),
entry("rotten_flesh", 10, 3),
entry("bone", 20, 6),
entry("string", 18, 5),
entry("spider_eye", 25, 8),
entry("gunpowder", 45, 14),
entry("slime_ball", 40, 12),
entry("magma_cream", 75, 22),
entry("leather", 35, 10),
entry("feather", 15, 4),
entry("ink_sac", 25, 8),
entry("glow_ink_sac", 60, 18),
entry("prismarine_shard", 40, 12),
entry("prismarine_crystals", 50, 15),
entry("phantom_membrane", 250, 75),
entry("nautilus_shell", 800, 250)
)));
map.put("nether", new CategoryConfig("§cNether", "minecraft:netherrack", 21, Arrays.asList(
entry("netherrack", 8, 2),
entry("soul_sand", 25, 7),
entry("soul_soil", 25, 7),
entry("basalt", 15, 4),
entry("blackstone", 18, 5),
entry("nether_bricks", 25, 7),
entry("glowstone_dust", 30, 8),
entry("blaze_rod", 300, 90),
entry("ghast_tear", 800, 250),
entry("nether_wart", 50, 15),
entry("warped_fungus", 40, 10),
entry("crimson_fungus", 40, 10),
entry("nether_star", 25000, 8000),
entry("beacon", 30000, 10000)
)));map.put("end", new CategoryConfig("§5The End", "minecraft:end_stone", 22, Arrays.asList(
entry("end_stone", 15, 4),
entry("end_stone_bricks", 22, 6),
entry("purpur_block", 25, 7),
entry("end_rod", 120, 35),
entry("shulker_shell", 2500, 800),
entry("shulker_box", 5500, 1700),
entry("dragon_breath", 1200, 350),
entry("dragon_egg", 100000, 30000)
)));
map.put("misc", new CategoryConfig("§fMisc & Utility", "minecraft:chest", 23, Arrays.asList(
entry("chest", 40, 12),
entry("ender_chest", 1200, 350),
entry("barrel", 35, 10),
entry("crafting_table", 20, 5),
entry("furnace", 30, 8),
entry("blast_furnace", 250, 70),
entry("smoker", 120, 30),
entry("anvil", 1600, 450),
entry("enchanting_table", 2500, 750),
entry("brewing_stand", 400, 110),
entry("cauldron", 350, 90),
entry("water_bucket", 150, 40),
entry("lava_bucket", 200, 55),
entry("milk_bucket", 160, 40),
entry("name_tag", 600, 180),
entry("saddle", 500, 150),
entry("lead", 120, 30),
entry("torch", 10, 2)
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
}} catch (Exception e) {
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
