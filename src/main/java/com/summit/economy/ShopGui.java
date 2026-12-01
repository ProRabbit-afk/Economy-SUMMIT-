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

    private static ItemStack createGrayGlass() {
        ItemStack pane = new ItemStack(getItemFromString("minecraft:gray_stained_glass_pane"));
        pane.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
        return pane;
    }

    private static ItemStack createCloseButton() {
        ItemStack barrier = new ItemStack(Items.BARRIER);
        barrier.set(DataComponents.CUSTOM_NAME, Component.literal("§c§lClose"));
        return barrier;
    }

    private static void dropAtPlayer(ServerPlayer player, ItemStack stack) {
        ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack);
        player.level().addFreshEntity(entity);
    }

    private static String formatMoney(double val) {
        if (val == Math.floor(val)) {
            return String.format("%.0f", val);
        }
        return String.format("%.2f", val);
    }

    public static void openMainShop(ServerPlayer player) {
        SimpleContainer inv = new SimpleContainer(54);
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, createGrayGlass());
        }

        String sym = ModConfig.CONFIG.currencySymbol;
        ItemStack balIcon = new ItemStack(Items.SUNFLOWER);
        balIcon.set(DataComponents.CUSTOM_NAME, Component.literal("§e§lBalance: §f" + sym + formatMoney(EconomyManager.getBalance(player.getUUID()))));
        inv.setItem(49, balIcon);
        inv.setItem(53, createCloseButton());

        List<Map.Entry<String, ModConfig.CategoryConfig>> entries = new ArrayList<>(ModConfig.CONFIG.shopCategories.entrySet());
        for (Map.Entry<String, ModConfig.CategoryConfig> entry : entries) {
            ModConfig.CategoryConfig cat = entry.getValue();
            if (cat.slot >= 0 && cat.slot < 45) {
                ItemStack icon = new ItemStack(getItemFromString(cat.icon));
                icon.set(DataComponents.CUSTOM_NAME, Component.literal(cat.displayName));
                icon.set(DataComponents.LORE, new ItemLore(List.of(
                        Component.literal("§7" + cat.items.size() + " item(s)"),
                        Component.literal("§8Click to browse")
                )));
                inv.setItem(cat.slot, icon);
            }
        }

        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x6, containerId, playerInventory, inv, 6) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (!(clicker instanceof ServerPlayer sp)) return;
                        if (slotId == 53) {
                            sp.closeContainer();
                            return;
                        }
                        if (slotId >= 0 && slotId < 45) {
                            for (Map.Entry<String, ModConfig.CategoryConfig> entry : entries) {
                                if (entry.getValue().slot == slotId) {
                                    openCategoryShop(sp, entry.getValue(), 0);
                                    return;
                                }
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMoveStack(Player p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Component.literal("§2§lShop")));
    }

    public static void openCategoryShop(ServerPlayer player, ModConfig.CategoryConfig category, int page) {
        SimpleContainer inv = new SimpleContainer(54);
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, createGrayGlass());
        }

        int itemsPerPage = 45;
        int totalPages = Math.max(1, (int) Math.ceil((double) category.items.size() / itemsPerPage));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int startIndex = safePage * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, category.items.size());

        String sym = ModConfig.CONFIG.currencySymbol;
        for (int i = startIndex; i < endIndex; i++) {
            ModConfig.ShopItemConfig shopItem = category.items.get(i);
            int guiSlot = i - startIndex;
            Item item = getItemFromString(shopItem.item);
            ItemStack stack = new ItemStack(item);
            List<Component> lore = new ArrayList<>();
            if (shopItem.buyPrice > 0) {
                lore.add(Component.literal("§7Buy: §c" + sym + formatMoney(shopItem.buyPrice)));
            } else {
                lore.add(Component.literal("§cBuying Disabled"));
            }
            if (shopItem.sellPrice > 0) {
                lore.add(Component.literal("§7Sell: §a" + sym + formatMoney(shopItem.sellPrice)));
            } else {
                lore.add(Component.literal("§cSelling Disabled"));
            }
            lore.add(Component.literal("§8Click to buy / sell"));
            lore.add(Component.literal("§8(Left: Buy 1 | Shift+Left: 64 | Right: Sell)"));
            stack.set(DataComponents.LORE, new ItemLore(lore));
            inv.setItem(guiSlot, stack);
        }

        if (safePage > 0) {
            ItemStack prev = new ItemStack(Items.ARROW);
            prev.set(DataComponents.CUSTOM_NAME, Component.literal("§e§lPrevious Page"));
            inv.setItem(45, prev);
        }
        if (safePage < totalPages - 1) {
            ItemStack next = new ItemStack(Items.ARROW);
            next.set(DataComponents.CUSTOM_NAME, Component.literal("§e§lNext Page"));
            inv.setItem(46, next);
        }

        ItemStack backBtn = new ItemStack(Items.CHEST);
        backBtn.set(DataComponents.CUSTOM_NAME, Component.literal("§e§lBack to Categories"));
        inv.setItem(49, backBtn);
        inv.setItem(53, createCloseButton());

        String cleanTitle = category.displayName.replaceAll("§.", "");
        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x6, containerId, playerInventory, inv, 6) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (!(clicker instanceof ServerPlayer sp)) return;
                        if (slotId == 53) {
                            sp.closeContainer();
                            return;
                        }
                        if (slotId == 49) {
                            openMainShop(sp);
                            return;
                        }
                        if (slotId == 45 && safePage > 0) {
                            openCategoryShop(sp, category, safePage - 1);
                            return;
                        }
                        if (slotId == 46 && safePage < totalPages - 1) {
                            openCategoryShop(sp, category, safePage + 1);
                            return;
                        }
                        if (slotId >= 0 && slotId < 45) {
                            int itemIndex = startIndex + slotId;
                            if (itemIndex < category.items.size()) {
                                handleTransaction(sp, category.items.get(itemIndex), button, input == ContainerInput.QUICK_MOVE);
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMoveStack(Player p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Component.literal("§2Shop — " + cleanTitle)));
    }
    private static void handleTransaction(ServerPlayer player, ModConfig.ShopItemConfig shopItem, int button, boolean isShift) {
        Item item = getItemFromString(shopItem.item);
        if (item == Items.BARRIER) return;
        String sym = ModConfig.CONFIG.currencySymbol;
        ItemStack sample = new ItemStack(item);
        String itemName = sample.getHoverName().getString();

        if (button == 0) {
            if (shopItem.buyPrice <= 0) {
                player.sendSystemMessage(Component.literal("§cBuying is disabled for " + itemName + "!"), true);
                return;
            }
            int amount = isShift ? Math.min(64, sample.getMaxStackSize()) : 1;
            double totalCost = shopItem.buyPrice * amount;
            if (EconomyManager.removeBalance(player.getUUID(), totalCost)) {
                ItemStack purchased = new ItemStack(item, amount);
                if (!player.getInventory().add(purchased)) {
                    dropAtPlayer(player, purchased);
                }
                player.sendSystemMessage(Component.literal("§aBought " + amount + "x " + itemName + " for " + sym + formatMoney(totalCost)), true);
            } else {
                player.sendSystemMessage(Component.literal("§cNot enough money! Need " + sym + formatMoney(totalCost)), true);
            }
        } else if (button == 1) {
            if (shopItem.sellPrice <= 0) {
                player.sendSystemMessage(Component.literal("§cSelling is disabled for " + itemName + "!"), true);
                return;
            }
            int maxToSell = isShift ? 2304 : 1;
            int soldCount = removeItemsFromInventory(player.getInventory(), item, maxToSell);
            if (soldCount > 0) {
                double earned = soldCount * shopItem.sellPrice;
                EconomyManager.addBalance(player.getUUID(), earned);
                player.sendSystemMessage(Component.literal("§aSold " + soldCount + "x " + itemName + " for " + sym + formatMoney(earned)), true);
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

    private static double calculateSellContainerTotal(SimpleContainer sellInv) {
        double total = 0.0;
        for (int i = 0; i < 45; i++) {
            ItemStack stack = sellInv.getItem(i);
            if (!stack.isEmpty()) {
                double price = EconomyManager.getSellPrice(stack.getItem());
                if (price > 0) {
                    total += price * stack.getCount();
                }
            }
        }
        return total;
    }

    private static void updateSellButton(SimpleContainer sellInv) {
        for (int i = 45; i < 53; i++) {
            sellInv.setItem(i, createGrayGlass());
        }
        double total = calculateSellContainerTotal(sellInv);
        String sym = ModConfig.CONFIG.currencySymbol;
        ItemStack confirm = new ItemStack(getItemFromString("minecraft:lime_stained_glass_pane"));
        confirm.set(DataComponents.CUSTOM_NAME, Component.literal("§a§l✔ Sell"));
        confirm.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("§7Sell everything above for §a" + sym + formatMoney(total)),
                Component.literal("§8The menu stays open — keep loading items in")
        )));
        sellInv.setItem(53, confirm);
    }

    public static void openSellGui(ServerPlayer player) {
        SimpleContainer sellInv = new SimpleContainer(54);
        updateSellButton(sellInv);

        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x6, containerId, playerInventory, sellInv, 6) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (slotId >= 45 && slotId < 54) {
                            if (slotId == 53 && clicker instanceof ServerPlayer sp) {
                                sellItemsInGui(sp, sellInv);
                                updateSellButton(sellInv);
                            }
                            return;
                        }
                        super.clicked(slotId, button, input, clicker);
                        updateSellButton(sellInv);
                    }

                    @Override
                    public ItemStack quickMoveStack(Player p, int slot) {
                        ItemStack moved = super.quickMoveStack(p, slot);
                        updateSellButton(sellInv);
                        return moved;
                    }

                    @Override
                    public void removed(Player closingPlayer) {
                        super.removed(closingPlayer);
                        if (closingPlayer instanceof ServerPlayer sp) {
                            sellItemsInGui(sp, sellInv);
                            for (int i = 0; i < 45; i++) {
                                ItemStack stack = sellInv.getItem(i);
                                if (!stack.isEmpty()) {
                                    if (!sp.getInventory().add(stack)) {
                                        dropAtPlayer(sp, stack);
                                    }
                                    sellInv.setItem(i, ItemStack.EMPTY);
                                }
                            }
                        }
                    }
                }, Component.literal("§2§lSell Items")));
    }

    private static void sellItemsInGui(ServerPlayer sp, SimpleContainer sellInv) {
        double totalEarned = 0.0;
        int totalItems = 0;
        for (int i = 0; i < 45; i++) {
            ItemStack stack = sellInv.getItem(i);
            if (!stack.isEmpty()) {
                double price = EconomyManager.getSellPrice(stack.getItem());
                if (price > 0) {
                    totalEarned += price * stack.getCount();
                    totalItems += stack.getCount();
                    sellInv.setItem(i, ItemStack.EMPTY);
                }
            }
        }
        if (totalEarned > 0) {
            EconomyManager.addBalance(sp.getUUID(), totalEarned);
            String sym = ModConfig.CONFIG.currencySymbol;
            sp.sendSystemMessage(Component.literal("§aSold " + totalItems + " items for §f" + sym + formatMoney(totalEarned) + "§a!"), false);
        }
    }
}
