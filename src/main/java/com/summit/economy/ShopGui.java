package com.summit.economy;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopGui {

    private static Item getItemFromString(String idStr) {
        Identifier id = Identifier.tryParse(idStr);
        if (id != null) {
            return BuiltInRegistries.ITEM.getOptional(id).orElse(Items.BARRIER);
        }
        return Items.BARRIER;
    }

    private static ItemStack createFiller() {
        ItemStack pane = new ItemStack(getItemFromString("minecraft:gray_stained_glass_pane"));
        pane.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
        return pane;
    }

    private static void dropAtPlayer(ServerPlayer player, ItemStack stack) {
        ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack);
        player.level().addFreshEntity(entity);
    }

    public static void openMainShop(ServerPlayer player) {
        SimpleContainer inv = new SimpleContainer(27);
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, createFiller());
        }

        List<Map.Entry<String, ModConfig.CategoryConfig>> entries = new ArrayList<>(ModConfig.CONFIG.shopCategories.entrySet());
        for (Map.Entry<String, ModConfig.CategoryConfig> entry : entries) {
            ModConfig.CategoryConfig cat = entry.getValue();
            if (cat.slot >= 0 && cat.slot < 27) {
                ItemStack icon = new ItemStack(getItemFromString(cat.icon));
                icon.set(DataComponents.CUSTOM_NAME, Component.literal(cat.displayName));
                icon.set(DataComponents.LORE, new ItemLore(List.of(
                        Component.literal("§7Click to browse " + cat.displayName)
                )));
                inv.setItem(cat.slot, icon);
            }
        }

        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x3, containerId, playerInventory, inv, 3) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (slotId >= 0 && slotId < 27 && clicker instanceof ServerPlayer sp) {
                            for (Map.Entry<String, ModConfig.CategoryConfig> entry : entries) {
                                if (entry.getValue().slot == slotId) {
                                    openCategoryShop(sp, entry.getValue());
                                    return;
                                }
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMoveStack(Player p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Component.literal("§8§lEconomy(SUMMIT) §7- §0Shop")));
    }

    public static void openCategoryShop(ServerPlayer player, ModConfig.CategoryConfig category) {
        SimpleContainer inv = new SimpleContainer(54);
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, createFiller());
        }

        String sym = ModConfig.CONFIG.currencySymbol;
        for (ModConfig.ShopItemConfig shopItem : category.items) {
            if (shopItem.slot >= 0 && shopItem.slot < 45) {
                Item item = getItemFromString(shopItem.item);
                ItemStack stack = new ItemStack(item);
                List<Component> lore = new ArrayList<>();
                if (shopItem.buyPrice > 0) {
                    lore.add(Component.literal("§aBuy Price: §f" + sym + String.format("%.2f", shopItem.buyPrice)));
                    lore.add(Component.literal("§7Left-Click: §eBuy 1 §8| §7Shift+Left: §eBuy 64"));
                } else {
                    lore.add(Component.literal("§cNot Buyable"));
                }
                if (shopItem.sellPrice > 0) {
                    lore.add(Component.literal("§6Sell Price: §f" + sym + String.format("%.2f", shopItem.sellPrice)));
                    lore.add(Component.literal("§7Right-Click: §eSell 1 §8| §7Shift+Right: §eSell All"));
                } else {
                    lore.add(Component.literal("§cNot Sellable"));
                }
                stack.set(DataComponents.LORE, new ItemLore(lore));
                inv.setItem(shopItem.slot, stack);
            }
        }

        ItemStack backBtn = new ItemStack(Items.ARROW);
        backBtn.set(DataComponents.CUSTOM_NAME, Component.literal("§c§lBack to Categories"));
        inv.setItem(49, backBtn);

        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x6, containerId, playerInventory, inv, 6) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (!(clicker instanceof ServerPlayer sp)) return;
                        if (slotId == 49) {
                            openMainShop(sp);
                            return;
                        }
                        if (slotId >= 0 && slotId < 45) {
                            for (ModConfig.ShopItemConfig shopItem : category.items) {
                                if (shopItem.slot == slotId) {
                                    handleTransaction(sp, shopItem, button, input == ContainerInput.QUICK_MOVE);
                                    return;
                                }
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMoveStack(Player p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Component.literal(category.displayName)));
    }

    private static void handleTransaction(ServerPlayer player, ModConfig.ShopItemConfig shopItem, int button, boolean isShift) {
        Item item = getItemFromString(shopItem.item);
        if (item == Items.BARRIER) return;
        String sym = ModConfig.CONFIG.currencySymbol;
        ItemStack sample = new ItemStack(item);
        String itemName = sample.getHoverName().getString();

        if (button == 0 && shopItem.buyPrice > 0) {
            int amount = isShift ? Math.min(64, sample.getMaxStackSize()) : 1;
            double totalCost = shopItem.buyPrice * amount;
            if (EconomyManager.removeBalance(player.getUUID(), totalCost)) {
                ItemStack purchased = new ItemStack(item, amount);
                if (!player.getInventory().add(purchased)) {
                    dropAtPlayer(player, purchased);
                }
                player.sendSystemMessage(Component.literal("§aBought " + amount + "x " + itemName + " for " + sym + String.format("%.2f", totalCost)), true);
            } else {
                player.sendSystemMessage(Component.literal("§cNot enough money! Need " + sym + String.format("%.2f", totalCost)), true);
            }
        } else if (button == 1 && shopItem.sellPrice > 0) {
            int maxToSell = isShift ? 2304 : 1;
            int soldCount = removeItemsFromInventory(player.getInventory(), item, maxToSell);
            if (soldCount > 0) {
                double earned = soldCount * shopItem.sellPrice;
                EconomyManager.addBalance(player.getUUID(), earned);
                player.sendSystemMessage(Component.literal("§aSold " + soldCount + "x " + itemName + " for " + sym + String.format("%.2f", earned)), true);
            } else {
                player.sendSystemMessage(Component.literal("§cYou don't have any " + itemName + " to sell!"), true);
            }
        }
    }

    private static int removeItemsFromInventory(Inventory inv, Item target, int maxAmount) {
        int remaining = maxAmount;
        int removed = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(target)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                removed += take;
                remaining -= take;
                if (remaining <= 0) break;
            }
        }
        return removed;
    }

    public static void openSellGui(ServerPlayer player) {
        SimpleContainer sellInv = new SimpleContainer(36);
        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x4, containerId, playerInventory, sellInv, 4) {
                    @Override
                    public void removed(Player closingPlayer) {
                        super.removed(closingPlayer);
                        if (closingPlayer instanceof ServerPlayer sp) {
                            double totalEarned = 0.0;
                            int totalItems = 0;
                            for (int i = 0; i < sellInv.getContainerSize(); i++) {
                                ItemStack stack = sellInv.getItem(i);
                                if (!stack.isEmpty()) {
double price = EconomyManager.getSellPrice(stack.getItem());
if (price > 0) {
totalEarned += price * stack.getCount();
totalItems += stack.getCount();
sellInv.setItem(i, ItemStack.EMPTY);
} else {
if (!sp.getInventory().add(stack)) {
dropAtPlayer(sp, stack);
}
sellInv.setItem(i, ItemStack.EMPTY);
}
}
}
if (totalEarned > 0) {
EconomyManager.addBalance(sp.getUUID(), totalEarned);
String sym = ModConfig.CONFIG.currencySymbol;
sp.sendSystemMessage(Component.literal("§aSold " + totalItems + " items for §f" + sym + String.format("%.2f", totalEarned) + "§a!"), false);
}
}
}
}, Component.literal("§8§lPlace Items to Sell")));
}
}
