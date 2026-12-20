package com.summit.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EconomyManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<UUID, Double> balances = new HashMap<>();
    private static File balanceFile;
    private static HolderLookup.Provider registryAccess;

    public static void init(MinecraftServer server) {
        registryAccess = server.registryAccess();
        balanceFile = server.getWorldPath(LevelResource.ROOT).resolve("economysummit_balances.json").toFile();
        load();
    }

    public static void load() {
        try {
            if (balanceFile != null && balanceFile.exists()) {
                try (FileReader reader = new FileReader(balanceFile)) {
                    Type type = new TypeToken<Map<UUID, Double>>() {}.getType();
                    Map<UUID, Double> loaded = GSON.fromJson(reader, type);
                    if (loaded != null) {
                        balances = loaded;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            if (balanceFile != null) {
                try (FileWriter writer = new FileWriter(balanceFile)) {
                    GSON.toJson(balances, writer);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static double getBalance(UUID uuid) {
        return balances.computeIfAbsent(uuid, k -> ModConfig.CONFIG.startingBalance);
    }

    public static void setBalance(UUID uuid, double amount) {
        balances.put(uuid, Math.max(0.0, amount));
        save();
    }

    public static void addBalance(UUID uuid, double amount) {
        setBalance(uuid, getBalance(uuid) + amount);
    }

    public static boolean removeBalance(UUID uuid, double amount) {
        double current = getBalance(uuid);
        if (current < amount) return false;
        setBalance(uuid, current - amount);
        return true;
    }

    public static double getSellPrice(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.isEmpty()) return 0.0;
        HolderLookup.Provider reg = registries != null ? registries : registryAccess;
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) return 0.0;
        String idStr = id.toString();

        // Pass 1: Match items with components (enchanted books, spawners, etc.) exactly
        for (ModConfig.CategoryConfig category : ModConfig.CONFIG.shopCategories.values()) {
            for (ModConfig.ShopItemConfig shopItem : category.items) {
                if (shopItem.components != null && shopItem.sellPrice > 0 && shopItem.item.equals(idStr)) {
                    ItemStack expected = ShopGui.createShopStack(shopItem, 1, reg);
                    if (ItemStack.isSameItemSameComponents(stack, expected)) {
                        return shopItem.sellPrice / shopItem.getSafeQuantity();
                    }
                }
            }
        }

        // Pass 2: Fall back to plain item ID entries (no components)
        for (ModConfig.CategoryConfig category : ModConfig.CONFIG.shopCategories.values()) {
            for (ModConfig.ShopItemConfig shopItem : category.items) {
                if (shopItem.components == null && shopItem.sellPrice > 0 && shopItem.item.equals(idStr)) {
                    return shopItem.sellPrice / shopItem.getSafeQuantity();
                }
            }
        }

        return 0.0;
    }

    public static double getSellPrice(Item item) {
        return getSellPrice(new ItemStack(item), registryAccess);
    }
}
