package com.summit.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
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

    public static void init(MinecraftServer server) {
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

    public static double getSellPrice(Item item) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        if (id == null) return 0.0;
        String idStr = id.toString();

        for (ModConfig.CategoryConfig category : ModConfig.CONFIG.shopCategories.values()) {
            for (ModConfig.ShopItemConfig shopItem : category.items) {
                if (shopItem.item.equals(idStr) && shopItem.sellPrice > 0) {
                    return shopItem.sellPrice;
                }
            }
        }
        return 0.0;
    }
}
