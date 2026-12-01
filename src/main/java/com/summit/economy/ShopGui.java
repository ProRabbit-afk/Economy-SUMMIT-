package com.summit.economy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopGui {

    private static Item getItemFromString(String idStr) {
        Identifier id = Identifier.tryParse(idStr);
        if (id != null && Registries.ITEM.containsId(id)) {
            return Registries.ITEM.get(id);
        }
        return Items.BARRIER;
    }

    private static ItemStack createFiller() {
        ItemStack pane = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        pane.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
        return pane;
    }

    public static void openMainShop(ServerPlayerEntity player) {
        SimpleInventory inv = new SimpleInventory(27);
        for (int i = 0; i < 27; i++) {
            inv.setStack(i, createFiller());
        }

        List<Map.Entry<String, ModConfig.CategoryConfig>> entries = new ArrayList<>(ModConfig.CONFIG.shopCategories.entrySet());
        for (Map.Entry<String, ModConfig.CategoryConfig> entry : entries) {
            ModConfig.CategoryConfig cat = entry.getValue();
            if (cat.slot >= 0 && cat.slot < 27) {
                ItemStack icon = new ItemStack(getItemFromString(cat.icon));
                icon.set(DataComponentTypes.CUSTOM_NAME, Text.literal(cat.displayName));
                icon.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                        Text.literal("§7Click to browse " + cat.displayName)
                )));
                inv.setStack(cat.slot, icon);
            }
        }

        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInventory, p) ->
                new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X3, syncId, playerInventory, inv, 3) {
                    @Override
                    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clicker) {
                        if (slotIndex >= 0 && slotIndex < 27 && clicker instanceof ServerPlayerEntity sp) {
                            for (Map.Entry<String, ModConfig.CategoryConfig> entry : entries) {
                                if (entry.getValue().slot == slotIndex) {
                                    openCategoryShop(sp, entry.getValue());
                                    return;
                                }
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMove(PlayerEntity p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Text.literal("§8§lEconomy(SUMMIT) §7- §0Shop")));
    }

    public static void openCategoryShop(ServerPlayerEntity player, ModConfig.CategoryConfig category) {
        SimpleInventory inv = new SimpleInventory(54);
        for (int i = 0; i < 54; i++) {
            inv.setStack(i, createFiller());
        }

        String sym = ModConfig.CONFIG.currencySymbol;
        for (ModConfig.ShopItemConfig shopItem : category.items) {
            if (shopItem.slot >= 0 && shopItem.slot < 45) {
                Item item = getItemFromString(shopItem.item);
                ItemStack stack = new ItemStack(item);
                List<Text> lore = new ArrayList<>();
                if (shopItem.buyPrice > 0) {
                    lore.add(Text.literal("§aBuy Price: §f" + sym + String.format("%.2f", shopItem.buyPrice)));
                    lore.add(Text.literal("§7Left-Click: §eBuy 1 §8| §7Shift+Left: §eBuy 64"));
                } else {
                    lore.add(Text.literal("§cNot Buyable"));
                }
                if (shopItem.sellPrice > 0) {
                    lore.add(Text.literal("§6Sell Price: §f" + sym + String.format("%.2f", shopItem.sellPrice)));
                    lore.add(Text.literal("§7Right-Click: §eSell 1 §8| §7Shift+Right: §eSell All"));
                } else {
                    lore.add(Text.literal("§cNot Sellable"));
                }
                stack.set(DataComponentTypes.LORE, new LoreComponent(lore));
                inv.setStack(shopItem.slot, stack);
            }
        }

        ItemStack backBtn = new ItemStack(Items.ARROW);
        backBtn.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§c§lBack to Categories"));
        inv.setStack(49, backBtn);

        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInventory, p) ->
                new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X6, syncId, playerInventory, inv, 6) {
                    @Override
                    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clicker) {
                        if (!(clicker instanceof ServerPlayerEntity sp)) return;
                        if (slotIndex == 49) {
                            openMainShop(sp);
                            return;
                        }
                        if (slotIndex >= 0 && slotIndex < 45) {
                            for (ModConfig.ShopItemConfig shopItem : category.items) {
                                if (shopItem.slot == slotIndex) {
                                    handleTransaction(sp, shopItem, button, actionType == SlotActionType.QUICK_MOVE);
                                    return;
                                }
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMove(PlayerEntity p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Text.literal(category.displayName)));
    }

    private static void handleTransaction(ServerPlayerEntity player, ModConfig.ShopItemConfig shopItem, int button, boolean isShift) {
        Item item = getItemFromString(shopItem.item);
        if (item == Items.BARRIER) return;
        String sym = ModConfig.CONFIG.currencySymbol;

        if (button == 0 && shopItem.buyPrice > 0) {
            int amount = isShift ? Math.min(64, item.getMaxCount()) : 1;
            double totalCost = shopItem.buyPrice * amount;
            if (EconomyManager.removeBalance(player.getUuid(), totalCost)) {
                ItemStack purchased = new ItemStack(item, amount);
                if (!player.getInventory().insertStack(purchased)) {
                    player.dropItem(purchased, false);
                }
                player.sendMessage(Text.literal("§aBought " + amount + "x " + item.getName().getString() + " for " + sym + String.format("%.2f", totalCost)), true);
            } else {
                player.sendMessage(Text.literal("§cNot enough money! Need " + sym + String.format("%.2f", totalCost)), true);
            }
        } else if (button == 1 && shopItem.sellPrice > 0) {
            int maxToSell = isShift ? 2304 : 1;
            int soldCount = removeItemsFromInventory(player.getInventory(), item, maxToSell);
            if (soldCount > 0) {
                double earned = soldCount * shopItem.sellPrice;
                EconomyManager.addBalance(player.getUuid(), earned);
                player.sendMessage(Text.literal("§aSold " + soldCount + "x " + item.getName().getString() + " for " + sym + String.format("%.2f", earned)), true);
            } else {
                player.sendMessage(Text.literal("§cYou don't have any " + item.getName().getString() + " to sell!"), true);
            }
        }
    }

    private static int removeItemsFromInventory(PlayerInventory inv, Item target, int maxAmount) {
        int remaining = maxAmount;
        int removed = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(target)) {
                int take = Math.min(remaining, stack.getCount());
                stack.decrement(take);
                removed += take;
                remaining -= take;
                if (remaining <= 0) break;
            }
        }
        return removed;
    }

    public static void openSellGui(ServerPlayerEntity player) {
        SimpleInventory sellInv = new SimpleInventory(36);
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInventory, p) ->
                new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X4, syncId, playerInventory, sellInv, 4) {
                    @Override
                    public void onClosed(PlayerEntity closingPlayer) {
                        super.onClosed(closingPlayer);
                        if (closingPlayer instanceof ServerPlayerEntity sp) {
                            double totalEarned = 0.0;
                            int totalItems = 0;
                            for (int i = 0; i < sellInv.size(); i++) {
                                ItemStack stack = sellInv.getStack(i);
                                if (!stack.isEmpty()) {
                                    double price = EconomyManager.getSellPrice(stack.getItem());
                                    if (price > 0) {
                                        totalEarned += price * stack.getCount();
                                        totalItems += stack.getCount();
sellInv.setStack(i, ItemStack.EMPTY);
} else {
if (!sp.getInventory().insertStack(stack)) {
sp.dropItem(stack, false);
}
sellInv.setStack(i, ItemStack.EMPTY);
}
}
}
if (totalEarned > 0) {
EconomyManager.addBalance(sp.getUuid(), totalEarned);
String sym = ModConfig.CONFIG.currencySymbol;
sp.sendMessage(Text.literal("§aSold " + totalItems + " items for §f" + sym + String.format("%.2f", totalEarned) + "§a!"), false);
}
}
}
}, Text.literal("§8§lPlace Items to Sell")));
}
}
