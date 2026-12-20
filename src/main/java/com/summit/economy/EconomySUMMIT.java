package com.summit.economy;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class EconomySUMMIT implements ModInitializer {

    @Override
    public void onInitialize() {
        ModConfig.load();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            EconomyManager.init(server);
            AuctionManager.init(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            EconomyManager.save();
            AuctionManager.save();
        });

        registerCommands();
        registerKillSteal();
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("shop")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ShopGui.openMainShop(player);
                        return 1;
                    }));

            dispatcher.register(Commands.literal("sell")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ShopGui.openSellGui(player);
                        return 1;
                    }));

            dispatcher.register(Commands.literal("sellhand")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ItemStack hand = player.getMainHandItem();
                        if (hand.isEmpty()) {
                            player.sendSystemMessage(Component.literal("§cHold an item in your main hand to sell!"), false);
                            return 0;
                        }
                        double price = EconomyManager.getSellPrice(hand, player.level().registryAccess());
                        if (price <= 0) {
                            player.sendSystemMessage(Component.literal("§cThis item cannot be sold in the shop!"), false);
                            return 0;
                        }
                        int count = hand.getCount();
                        double earned = price * count;
                        hand.setCount(0);
                        EconomyManager.addBalance(player.getUUID(), earned);
                        String sym = ModConfig.CONFIG.currencySymbol;
                        player.sendSystemMessage(Component.literal("§aSold " + count + "x for §f" + sym + String.format("%.2f", earned) + "§a!"), false);
                        return 1;
                    }));

            dispatcher.register(Commands.literal("ah")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        MarketGui.openAuctionHouse(player, 0);
                        return 1;
                    })
                    .then(Commands.literal("sell")
                            .then(Commands.argument("price", DoubleArgumentType.doubleArg(1.0))
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        double price = DoubleArgumentType.getDouble(ctx, "price");
                                        ItemStack hand = player.getMainHandItem();
                                        if (hand.isEmpty()) {
                                            player.sendSystemMessage(Component.literal("§cHold the item you want to auction in your main hand!"), false);
                                            return 0;
                                        }
                                        String encoded = AuctionManager.encodeStack(hand.copy());
                                        if (encoded == null) {
                                            player.sendSystemMessage(Component.literal("§cFailed to list item on auction!"), false);
                                            return 0;
                                        }
                                        String itemName = hand.getHoverName().getString();
                                        int count = hand.getCount();
                                        hand.setCount(0);

                                        AuctionManager.DATA.auctions.add(new AuctionManager.AuctionListing(
                                                player.getUUID(), player.getName().getString(), encoded, price
                                        ));
                                        AuctionManager.save();

                                        String sym = ModConfig.CONFIG.currencySymbol;
                                        player.sendSystemMessage(Component.literal("§aListed §f" + count + "x " + itemName + " §aon §6/ah §afor §f" + sym + String.format("%.2f", price)), false);
                                        return 1;
                                    }))));

            dispatcher.register(Commands.literal("orders")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        MarketGui.openOrdersGui(player, 0);
                        return 1;
                    }));

            dispatcher.register(Commands.literal("order")
                    .then(Commands.argument("item", ItemArgument.item(registryAccess))
                            .then(Commands.argument("amount", IntegerArgumentType.integer(1, 2304))
                                    .then(Commands.argument("priceEach", DoubleArgumentType.doubleArg(0.1))
                                            .executes(ctx -> {
                                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                ItemInput itemInput = ItemArgument.getItem(ctx, "item");
                                                Item item = itemInput.item().value();
                                                int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                double priceEach = DoubleArgumentType.getDouble(ctx, "priceEach");
                                                double totalCost = amount * priceEach;

                                                if (!EconomyManager.removeBalance(player.getUUID(), totalCost)) {
                                                    String sym = ModConfig.CONFIG.currencySymbol;
                                                    player.sendSystemMessage(Component.literal("§cNot enough money! You need §f" + sym + String.format("%.2f", totalCost)), false);
                                                    return 0;
                                                }

                                                Identifier id = BuiltInRegistries.ITEM.getKey(item);
                                                AuctionManager.DATA.orders.add(new AuctionManager.BuyOrder(
                                                        player.getUUID(), player.getName().getString(), id.toString(), amount, priceEach
                                                ));
                                                AuctionManager.save();

                                                String sym = ModConfig.CONFIG.currencySymbol;
                                                String itemName = new ItemStack(item).getHoverName().getString();
                                                player.sendSystemMessage(Component.literal("§bCreated buy order for §f" + amount + "x " + itemName + " §bat §f" + sym + String.format("%.2f", priceEach) + " §beach!"), false);
                                                return 1;
                                            })))));

            dispatcher.register(Commands.literal("bal")
                    .executes(this::showSelfBalance)
                    .then(Commands.argument("player", EntityArgument.player())
                            .executes(this::showOtherBalance)));

            dispatcher.register(Commands.literal("balance")
                    .executes(this::showSelfBalance)
                    .then(Commands.argument("player", EntityArgument.player())
                            .executes(this::showOtherBalance)));

            dispatcher.register(Commands.literal("pay")
                    .then(Commands.argument("target", EntityArgument.player())
                            .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                    .executes(ctx -> {
                                        ServerPlayer sender = ctx.getSource().getPlayerOrException();
                                        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                        double amount = DoubleArgumentType.getDouble(ctx, "amount");

                                        if (sender.getUUID().equals(target.getUUID())) {
                                            sender.sendSystemMessage(Component.literal("§cYou cannot pay yourself!"), false);
                                            return 0;
                                        }
                                        if (EconomyManager.removeBalance(sender.getUUID(), amount)) {
                                            EconomyManager.addBalance(target.getUUID(), amount);
                                            String sym = ModConfig.CONFIG.currencySymbol;
                                            sender.sendSystemMessage(Component.literal("§aSent §f" + sym + String.format("%.2f", amount) + " §ato §e" + target.getName().getString()), false);
                                            target.sendSystemMessage(Component.literal("§aReceived §f" + sym + String.format("%.2f", amount) + " §afrom §e" + sender.getName().getString()), false);
                                            return 1;
                                        } else {
                                            sender.sendSystemMessage(Component.literal("§cInsufficient balance!"), false);
                                            return 0;
                                        }
                                    }))));

            dispatcher.register(Commands.literal("eco")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.literal("reload")
                            .executes(ctx -> {
                                ModConfig.load();
                                ctx.getSource().sendSuccess(() -> Component.literal("§aEconomy(SUMMIT) config reloaded!"), true);
                                return 1;
                            }))
                    .then(Commands.literal("give")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                            .executes(ctx -> {
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                EconomyManager.addBalance(target.getUUID(), amount);
                                                String sym = ModConfig.CONFIG.currencySymbol;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§aGave " + sym + String.format("%.2f", amount) + " to " + target.getName().getString()), true);
                                                return 1;
                                            }))))
                    .then(Commands.literal("take")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                            .executes(ctx -> {
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                EconomyManager.removeBalance(target.getUUID(), amount);
                                                String sym = ModConfig.CONFIG.currencySymbol;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§aTook " + sym + String.format("%.2f", amount) + " from " + target.getName().getString()), true);
                                                return 1;
                                            }))))
                    .then(Commands.literal("set")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                            .executes(ctx -> {
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                EconomyManager.setBalance(target.getUUID(), amount);
                                                String sym = ModConfig.CONFIG.currencySymbol;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§aSet " + target.getName().getString() + "'s balance to " + sym + String.format("%.2f", amount)), true);
                                                return 1;
                                            })))));
        });
    }

    private int showSelfBalance(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            double bal = EconomyManager.getBalance(player.getUUID());
            String sym = ModConfig.CONFIG.currencySymbol;
            player.sendSystemMessage(Component.literal("§aBalance: §f" + sym + String.format("%.2f", bal)), false);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    private int showOtherBalance(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
            double bal = EconomyManager.getBalance(target.getUUID());
            String sym = ModConfig.CONFIG.currencySymbol;
            ctx.getSource().sendSuccess(() -> Component.literal("§e" + target.getName().getString() + "'s Balance: §f" + sym + String.format("%.2f", bal)), true);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    private void registerKillSteal() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer victim && damageSource.getEntity() instanceof ServerPlayer killer) {
                if (victim.getUUID().equals(killer.getUUID())) return;

                double victimBal = EconomyManager.getBalance(victim.getUUID());
                if (victimBal >= ModConfig.CONFIG.minBalanceToSteal && ModConfig.CONFIG.killStealPercentage > 0) {
                    double stolen = victimBal * (ModConfig.CONFIG.killStealPercentage / 100.0);
                    EconomyManager.removeBalance(victim.getUUID(), stolen);
                    EconomyManager.addBalance(killer.getUUID(), stolen);

                    String sym = ModConfig.CONFIG.currencySymbol;
                    killer.sendSystemMessage(Component.literal("§a§lKILL STEAL! §aYou killed §e" + victim.getName().getString() + " §aand stole §f" + sym + String.format("%.2f", stolen) + "§a!"), false);
                    victim.sendSystemMessage(Component.literal("§c§lDEATH PENALTY! §cYou were killed by §e" + killer.getName().getString() + " §cand lost §f" + sym + String.format("%.2f", stolen) + "§c!"), false);
                }
            }
        });
    }
}
