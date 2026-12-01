package com.summit.economy;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class EconomySUMMIT implements ModInitializer {

    @Override
    public void onInitialize() {
        ModConfig.load();

        ServerLifecycleEvents.SERVER_STARTED.register(EconomyManager::init);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> EconomyManager.save());

        registerCommands();
        registerKillSteal();
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            // /shop
            dispatcher.register(CommandManager.literal("shop")
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        ShopGui.openMainShop(player);
                        return 1;
                    }));

            // /sell
            dispatcher.register(CommandManager.literal("sell")
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        ShopGui.openSellGui(player);
                        return 1;
                    }));

            // /sellhand
            dispatcher.register(CommandManager.literal("sellhand")
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        ItemStack hand = player.getMainHandStack();
                        if (hand.isEmpty()) {
                            player.sendMessage(Text.literal("§cHold an item in your main hand to sell!"), false);
                            return 0;
                        }
                        double price = EconomyManager.getSellPrice(hand.getItem());
                        if (price <= 0) {
                            player.sendMessage(Text.literal("§cThis item cannot be sold in the shop!"), false);
                            return 0;
                        }
                        int count = hand.getCount();
                        double earned = price * count;
                        hand.setCount(0);
                        EconomyManager.addBalance(player.getUuid(), earned);
                        String sym = ModConfig.CONFIG.currencySymbol;
                        player.sendMessage(Text.literal("§aSold " + count + "x for §f" + sym + String.format("%.2f", earned) + "§a!"), false);
                        return 1;
                    }));

            // /bal and /balance
            dispatcher.register(CommandManager.literal("bal")
                    .executes(this::showSelfBalance)
                    .then(CommandManager.argument("player", EntityArgumentType.player())
                            .executes(this::showOtherBalance)));

            dispatcher.register(CommandManager.literal("balance")
                    .executes(this::showSelfBalance)
                    .then(CommandManager.argument("player", EntityArgumentType.player())
                            .executes(this::showOtherBalance)));

            // /pay <player> <amount>
            dispatcher.register(CommandManager.literal("pay")
                    .then(CommandManager.argument("target", EntityArgumentType.player())
                            .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                    .executes(ctx -> {
                                        ServerPlayerEntity sender = ctx.getSource().getPlayerOrThrow();
                                        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                                        double amount = DoubleArgumentType.getDouble(ctx, "amount");

                                        if (sender.getUuid().equals(target.getUuid())) {
                                            sender.sendMessage(Text.literal("§cYou cannot pay yourself!"), false);
                                            return 0;
                                        }
                                        if (EconomyManager.removeBalance(sender.getUuid(), amount)) {
                                            EconomyManager.addBalance(target.getUuid(), amount);
                                            String sym = ModConfig.CONFIG.currencySymbol;
                                            sender.sendMessage(Text.literal("§aSent §f" + sym + String.format("%.2f", amount) + " §ato §e" + target.getName().getString()), false);
                                            target.sendMessage(Text.literal("§aReceived §f" + sym + String.format("%.2f", amount) + " §afrom §e" + sender.getName().getString()), false);
                                            return 1;
                                        } else {
                                            sender.sendMessage(Text.literal("§cInsufficient balance!"), false);
                                            return 0;
                                        }
                                    }))));

            // /eco <give|take|set|reload>
            dispatcher.register(CommandManager.literal("eco")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("reload")
                            .executes(ctx -> {
                                ModConfig.load();
                                ctx.getSource().sendFeedback(() -> Text.literal("§aEconomy(SUMMIT) config reloaded!"), true);
                                return 1;
                            }))
                    .then(CommandManager.literal("give")
                            .then(CommandManager.argument("player", EntityArgumentType.player())
                                    .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                            .executes(ctx -> {
                                                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                EconomyManager.addBalance(target.getUuid(), amount);
                                                String sym = ModConfig.CONFIG.currencySymbol;
                                                ctx.getSource().sendFeedback(() -> Text.literal("§aGave " + sym + String.format("%.2f", amount) + " to " + target.getName().getString()), true);
                                                return 1;
                                            }))))
                    .then(CommandManager.literal("take")
                            .then(CommandManager.argument("player", EntityArgumentType.player())
                                    .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                            .executes(ctx -> {
                                                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                EconomyManager.removeBalance(target.getUuid(), amount);
                                                String sym = ModConfig.CONFIG.currencySymbol;
                                                ctx.getSource().sendFeedback(() -> Text.literal("§aTook " + sym + String.format("%.2f", amount) + " from " + target.getName().getString()), true);
                                                return 1;
                                            }))))
                    .then(CommandManager.literal("set")
                            .then(CommandManager.argument("player", EntityArgumentType.player())
                                    .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                            .executes(ctx -> {
                                                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                EconomyManager.setBalance(target.getUuid(), amount);
                                                String sym = ModConfig.CONFIG.currencySymbol;
                                                ctx.getSource().sendFeedback(() -> Text.literal("§aSet " + target.getName().getString() + "'s balance to " + sym + String.format("%.2f", amount)), true);
                                                return 1;
                                            })))));
        });
    }

    private int showSelfBalance(CommandContext<ServerCommandSource> ctx) {
        try {
            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
            double bal = EconomyManager.getBalance(player.getUuid());
            String sym = ModConfig.CONFIG.currencySymbol;
            player.sendMessage(Text.literal("§aBalance: §f" + sym + String.format("%.2f", bal)), false);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

private int showOtherBalance(CommandContext ctx) {
try {
ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
double bal = EconomyManager.getBalance(target.getUuid());
String sym = ModConfig.CONFIG.currencySymbol;
ctx.getSource().sendFeedback(() -> Text.literal("§e" + target.getName().getString() + "'s Balance: §f" + sym + String.format("%.2f", bal)), false);
return 1;
} catch (Exception e) {
return 0;
}
}
private void registerKillSteal() {
ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
if (entity instanceof ServerPlayerEntity victim && damageSource.getAttacker() instanceof ServerPlayerEntity killer) {
if (victim.getUuid().equals(killer.getUuid())) return;
double victimBal = EconomyManager.getBalance(victim.getUuid());
if (victimBal >= ModConfig.CONFIG.minBalanceToSteal && ModConfig.CONFIG.killStealPercentage > 0) {
double stolen = victimBal * (ModConfig.CONFIG.killStealPercentage / 100.0);
EconomyManager.removeBalance(victim.getUuid(), stolen);
EconomyManager.addBalance(killer.getUuid(), stolen);String sym = ModConfig.CONFIG.currencySymbol;
killer.sendMessage(Text.literal("§a§lKILL STEAL! §aYou killed §e" + victim.getName().getString() + " §aand stole §f" + sym + String.format("%.2f", stolen) + "§a!"), false);
victim.sendMessage(Text.literal("§c§lDEATH PENALTY! §cYou were killed by §e" + killer.getName().getString() + " §cand lost §f" + sym + String.format("%.2f", stolen) + "§c!"), false);
}
}
});
}
}
