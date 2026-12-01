package com.summit.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.serialization.DataResult;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public class AuctionManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static File marketFile;
    private static HolderLookup.Provider registryAccess;
    public static MarketData DATA = new MarketData();

    public static class MarketData {
        public List<AuctionListing> auctions = new ArrayList<>();
        public List<BuyOrder> orders = new ArrayList<>();
    }

    public static class AuctionListing {
        public String id;
        public UUID sellerUuid;
        public String sellerName;
        public String itemBase64;
        public double price;
        public long timestamp;

        public AuctionListing(UUID sellerUuid, String sellerName, String itemBase64, double price) {
            this.id = UUID.randomUUID().toString();
            this.sellerUuid = sellerUuid;
            this.sellerName = sellerName;
            this.itemBase64 = itemBase64;
            this.price = price;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static class BuyOrder {
        public String id;
        public UUID buyerUuid;
        public String buyerName;
        public String itemId;
        public int amountNeeded;
        public int amountFilled;
        public int amountClaimed;
        public double pricePerItem;

        public BuyOrder(UUID buyerUuid, String buyerName, String itemId, int amountNeeded, double pricePerItem) {
            this.id = UUID.randomUUID().toString();
            this.buyerUuid = buyerUuid;
            this.buyerName = buyerName;
            this.itemId = itemId;
            this.amountNeeded = amountNeeded;
            this.amountFilled = 0;
            this.amountClaimed = 0;
            this.pricePerItem = pricePerItem;
        }

        public int getRemainingNeeded() {
            return Math.max(0, amountNeeded - amountFilled);
        }

        public int getUnclaimedItems() {
            return Math.max(0, amountFilled - amountClaimed);
        }
    }

    public static void init(MinecraftServer server) {
        registryAccess = server.registryAccess();
        marketFile = server.getWorldPath(LevelResource.ROOT).resolve("economysummit_market.json").toFile();
        load();
    }

    public static void load() {
        try {
            if (marketFile != null && marketFile.exists()) {
                try (FileReader reader = new FileReader(marketFile)) {
                    MarketData loaded = GSON.fromJson(reader, MarketData.class);
                    if (loaded != null) {
                        DATA = loaded;
                        if (DATA.auctions == null) DATA.auctions = new ArrayList<>();
                        if (DATA.orders == null) DATA.orders = new ArrayList<>();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            if (marketFile != null) {
                try (FileWriter writer = new FileWriter(marketFile)) {
                    GSON.toJson(DATA, writer);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String encodeStack(ItemStack stack) {
        try {
            DataResult<Tag> encoded = ItemStack.CODEC.encodeStart(registryAccess.createSerializationContext(NbtOps.INSTANCE), stack);
            Tag tag = encoded.getOrThrow();
            CompoundTag wrapper = new CompoundTag();
            wrapper.put("item", tag);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            NbtIo.writeCompressed(wrapper, baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static ItemStack decodeStack(String base64) {
        try {
            byte[] bytes = Base64.getDecoder().decode(base64);
            CompoundTag wrapper = NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtAccounter.unlimitedHeap());
            Tag tag = wrapper.get("item");
            if (tag == null) return ItemStack.EMPTY;
            return ItemStack.CODEC.parse(registryAccess.createSerializationContext(NbtOps.INSTANCE), tag)
                    .result()
                    .orElse(ItemStack.EMPTY);
        } catch (Exception e) {
            e.printStackTrace();
            return ItemStack.EMPTY;
        }
    }

    public static Item getItem(String idStr) {
        Identifier id = Identifier.tryParse(idStr);
        if (id != null) {
            return BuiltInRegistries.ITEM.getOptional(id).orElse(Items.BARRIER);
        }
        return Items.BARRIER;
    }
}
