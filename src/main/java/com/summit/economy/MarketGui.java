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

public class MarketGui {

    private static ItemStack createGrayGlass() {
        Identifier id = Identifier.tryParse("minecraft:gray_stained_glass_pane");
        Item item = id != null ? BuiltInRegistries.ITEM.getOptional(id).orElse(Items.BARRIER) : Items.BARRIER;
        ItemStack pane = new ItemStack(item);
        pane.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
        return pane;
    }

    private static ItemStack createCloseButton() {
        ItemStack barrier = new ItemStack(Items.BARRIER);
        barrier.set(DataComponents.CUSTOM_NAME, Component.literal("§c§lClose"));
        return barrier;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack);
            player.level().addFreshEntity(entity);
        }
    }

    private static String formatMoney(double val) {
        if (val == Math.floor(val)) {
            return String.format("%.0f", val);
        }
        return String.format("%.2f", val);
    }

    public static void openAuctionHouse(ServerPlayer player, int page) {
        SimpleContainer inv = new SimpleContainer(54);
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, createGrayGlass());
        }

        List<AuctionManager.AuctionListing> listings = new ArrayList<>(AuctionManager.DATA.auctions);
        int perPage = 45;
        int totalPages = Math.max(1, (int) Math.ceil((double) listings.size() / perPage));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int start = safePage * perPage;
        int end = Math.min(start + perPage, listings.size());

        String sym = ModConfig.CONFIG.currencySymbol;
        for (int i = start; i < end; i++) {
            AuctionManager.AuctionListing listing = listings.get(i);
            ItemStack display = AuctionManager.decodeStack(listing.itemBase64);
            if (display.isEmpty()) continue;

            List<Component> lore = new ArrayList<>();
            ItemLore existingLore = display.get(DataComponents.LORE);
            if (existingLore != null) {
                lore.addAll(existingLore.lines());
            }
            lore.add(Component.literal("§8-----------------------"));
            lore.add(Component.literal("§7Seller: §e" + listing.sellerName));
            lore.add(Component.literal("§7Price: §a" + sym + formatMoney(listing.price)));
            if (listing.sellerUuid.equals(player.getUUID())) {
                lore.add(Component.literal("§cClick to cancel & reclaim item"));
            } else {
                lore.add(Component.literal("§aClick to purchase"));
            }
            display.set(DataComponents.LORE, new ItemLore(lore));
            inv.setItem(i - start, display);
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

        ItemStack info = new ItemStack(Items.GOLD_INGOT);
        info.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lHow to Sell on /ah"));
        info.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("§7Hold an item and run:"),
                Component.literal("§e/ah sell <price>"),
                Component.literal("§7Balance: §a" + sym + formatMoney(EconomyManager.getBalance(player.getUUID())))
        )));
        inv.setItem(49, info);
        inv.setItem(53, createCloseButton());

        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x6, containerId, playerInventory, inv, 6) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (!(clicker instanceof ServerPlayer sp)) return;
                        if (slotId == 53) {
                            sp.closeContainer();
                            return;
                        }
                        if (slotId == 45 && safePage > 0) {
                            openAuctionHouse(sp, safePage - 1);
                            return;
                        }
                        if (slotId == 46 && safePage < totalPages - 1) {
                            openAuctionHouse(sp, safePage + 1);
                            return;
                        }
                        if (slotId >= 0 && slotId < 45) {
                            int idx = start + slotId;
                            if (idx < listings.size()) {
                                handleAuctionClick(sp, listings.get(idx), safePage);
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMoveStack(Player p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Component.literal("§6§lAuction House §8(Page " + (safePage + 1) + "/" + totalPages + ")")));
    }

    private static void handleAuctionClick(ServerPlayer player, AuctionManager.AuctionListing target, int page) {
        AuctionManager.AuctionListing live = AuctionManager.DATA.auctions.stream()
                .filter(a -> a.id.equals(target.id))
                .findFirst()
                .orElse(null);

        if (live == null) {
            player.sendSystemMessage(Component.literal("§cThat auction listing is no longer available!"), true);
            openAuctionHouse(player, page);
            return;
        }

        ItemStack realItem = AuctionManager.decodeStack(live.itemBase64);
        String sym = ModConfig.CONFIG.currencySymbol;

        if (live.sellerUuid.equals(player.getUUID())) {
            AuctionManager.DATA.auctions.remove(live);
            AuctionManager.save();
            giveOrDrop(player, realItem);
            player.sendSystemMessage(Component.literal("§eCancelled your auction listing and returned the item."), false);
            openAuctionHouse(player, page);
            return;
        }

        if (EconomyManager.removeBalance(player.getUUID(), live.price)) {
            AuctionManager.DATA.auctions.remove(live);
            AuctionManager.save();
            EconomyManager.addBalance(live.sellerUuid, live.price);
            giveOrDrop(player, realItem);

            String itemName = realItem.getHoverName().getString();
            player.sendSystemMessage(Component.literal("§aBought §f" + realItem.getCount() + "x " + itemName + " §afor §f" + sym + formatMoney(live.price)), false);

            ServerPlayer seller = player.level().getServer().getPlayerList().getPlayer(live.sellerUuid);
            if (seller != null) {
                seller.sendSystemMessage(Component.literal("§a§lAUCTION SOLD! §e" + player.getName().getString() + " §abought your §f" + itemName + " §afor §f" + sym + formatMoney(live.price)), false);
            }
        } else {
            player.sendSystemMessage(Component.literal("§cNot enough money! Need " + sym + formatMoney(live.price)), true);
        }
        openAuctionHouse(player, page);
    }
    public static void openOrdersGui(ServerPlayer player, int page) {
        SimpleContainer inv = new SimpleContainer(54);
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, createGrayGlass());
        }

        List<AuctionManager.BuyOrder> orders = new ArrayList<>(AuctionManager.DATA.orders);
        int perPage = 45;
        int totalPages = Math.max(1, (int) Math.ceil((double) orders.size() / perPage));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int start = safePage * perPage;
        int end = Math.min(start + perPage, orders.size());

        String sym = ModConfig.CONFIG.currencySymbol;
        for (int i = start; i < end; i++) {
            AuctionManager.BuyOrder order = orders.get(i);
            Item item = AuctionManager.getItem(order.itemId);
            ItemStack icon = new ItemStack(item);

            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal("§7Buyer: §e" + order.buyerName));
            lore.add(Component.literal("§7Paying: §a" + sym + formatMoney(order.pricePerItem) + " §7each"));
            lore.add(Component.literal("§7Progress: §f" + order.amountFilled + "§7/§f" + order.amountNeeded));

            if (order.buyerUuid.equals(player.getUUID())) {
                lore.add(Component.literal("§bUnclaimed items: §f" + order.getUnclaimedItems()));
                lore.add(Component.literal("§aLeft-Click: Claim delivered items"));
                lore.add(Component.literal("§cRight-Click: Cancel & refund remaining"));
            } else if (order.getRemainingNeeded() > 0) {
                lore.add(Component.literal("§aLeft-Click: Deliver 1 §8| §aShift+Left: Deliver 64"));
            } else {
                lore.add(Component.literal("§7Order completed (awaiting buyer claim)"));
            }

            icon.set(DataComponents.LORE, new ItemLore(lore));
            inv.setItem(i - start, icon);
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

        ItemStack info = new ItemStack(Items.WRITABLE_BOOK);
        info.set(DataComponents.CUSTOM_NAME, Component.literal("§b§lHow to Create an Order"));
        info.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("§7Run command:"),
                Component.literal("§e/order <item> <amount> <priceEach>"),
                Component.literal("§8Example: /order minecraft:diamond 64 200")
        )));
        inv.setItem(49, info);
        inv.setItem(53, createCloseButton());

        player.openMenu(new SimpleMenuProvider((containerId, playerInventory, p) ->
                new ChestMenu(MenuType.GENERIC_9x6, containerId, playerInventory, inv, 6) {
                    @Override
                    public void clicked(int slotId, int button, ContainerInput input, Player clicker) {
                        if (!(clicker instanceof ServerPlayer sp)) return;
                        if (slotId == 53) {
                            sp.closeContainer();
                            return;
                        }
                        if (slotId == 45 && safePage > 0) {
                            openOrdersGui(sp, safePage - 1);
                            return;
                        }
                        if (slotId == 46 && safePage < totalPages - 1) {
                            openOrdersGui(sp, safePage + 1);
                            return;
                        }
                        if (slotId >= 0 && slotId < 45) {
                            int idx = start + slotId;
                            if (idx < orders.size()) {
                                handleOrderClick(sp, orders.get(idx), button, input == ContainerInput.QUICK_MOVE, safePage);
                            }
                        }
                    }

                    @Override
                    public ItemStack quickMoveStack(Player p, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Component.literal("§b§lBuy Orders §8(Page " + (safePage + 1) + "/" + totalPages + ")")));
    }

    private static void handleOrderClick(ServerPlayer player, AuctionManager.BuyOrder target, int button, boolean isShift, int page) {
        AuctionManager.BuyOrder live = AuctionManager.DATA.orders.stream()
                .filter(o -> o.id.equals(target.id))
                .findFirst()
                .orElse(null);

        if (live == null) {
            player.sendSystemMessage(Component.literal("§cThat order no longer exists!"), true);
            openOrdersGui(player, page);
            return;
        }

        Item item = AuctionManager.getItem(live.itemId);
        String sym = ModConfig.CONFIG.currencySymbol;

        if (live.buyerUuid.equals(player.getUUID())) {
            if (button == 0) {
                int unclaimed = live.getUnclaimedItems();
                if (unclaimed <= 0) {
                    player.sendSystemMessage(Component.literal("§cNo delivered items to claim yet!"), true);
                    return;
                }
                live.amountClaimed += unclaimed;
                int remainingToGive = unclaimed;
                int maxStack = new ItemStack(item).getMaxStackSize();
                while (remainingToGive > 0) {
                    int batch = Math.min(maxStack, remainingToGive);
                    giveOrDrop(player, new ItemStack(item, batch));
                    remainingToGive -= batch;
                }
                if (live.amountClaimed >= live.amountNeeded) {
                    AuctionManager.DATA.orders.remove(live);
                }
                AuctionManager.save();
                player.sendSystemMessage(Component.literal("§aClaimed §f" + unclaimed + "x §aitems from your order!"), false);
            } else if (button == 1) {
                int unclaimed = live.getUnclaimedItems();
                if (unclaimed > 0) {
                    int remainingToGive = unclaimed;
                    int maxStack = new ItemStack(item).getMaxStackSize();
                    while (remainingToGive > 0) {
                        int batch = Math.min(maxStack, remainingToGive);
                        giveOrDrop(player, new ItemStack(item, batch));
                        remainingToGive -= batch;
                    }
                }
                int unfilled = live.getRemainingNeeded();
                double refund = unfilled * live.pricePerItem;
                AuctionManager.DATA.orders.remove(live);
                AuctionManager.save();
                if (refund > 0) {
                    EconomyManager.addBalance(player.getUUID(), refund);
                }
                player.sendSystemMessage(Component.literal("§eCancelled order and refunded §f" + sym + formatMoney(refund)), false);
            }
            openOrdersGui(player, page);
            return;
        }

        int needed = live.getRemainingNeeded();
        if (needed <= 0) {
            player.sendSystemMessage(Component.literal("§cThis order is already completely filled!"), true);
            return;
        }

        int maxDeliver = Math.min(needed, isShift ? 64 : 1);
        int delivered = removeItems(player.getInventory(), item, maxDeliver);
        if (delivered <= 0) {
            player.sendSystemMessage(Component.literal("§cYou don't have that item in your inventory!"), true);
            return;
        }

        live.amountFilled += delivered;
        AuctionManager.save();

        double earned = delivered * live.pricePerItem;
        EconomyManager.addBalance(player.getUUID(), earned);
        player.sendSystemMessage(Component.literal("§aDelivered §f" + delivered + "x §aand earned §f" + sym + formatMoney(earned)), true);

        ServerPlayer buyer = player.level().getServer().getPlayerList().getPlayer(live.buyerUuid);
        if (buyer != null) {
            buyer.sendSystemMessage(Component.literal("§b§lORDER FILLED! §e" + player.getName().getString() + " §bdelivered §f" + delivered + "x §bto your order! Claim in §e/orders"), false);
        }
        openOrdersGui(player, page);
    }

    private static int removeItems(Inventory inv, Item target, int maxAmount) {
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
}
