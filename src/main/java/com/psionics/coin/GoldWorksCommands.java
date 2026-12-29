package com.psionics.coin;

import com.psionics.GoldWorks;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/**
 * /goldworks addfuel <物品id> [面值] —— 把任意物品登记成钱币，面值默认 1
 * /goldworks listfuel —— 查看当前登记了哪些钱币
 */
@Mod.EventBusSubscriber(modid = GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GoldWorksCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("goldworks")
                .then(Commands.literal("addfuel")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .executes(ctx -> add(ctx, 1))
                                .then(Commands.argument("value", IntegerArgumentType.integer(1, 1_000_000))
                                        .executes(ctx -> add(ctx, IntegerArgumentType.getInteger(ctx, "value"))))))
                .then(Commands.literal("listfuel")
                        .executes(ctx -> {
                            var list = CoinRegistry.entries();
                            if (list.isEmpty()) {
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "还没有登记任何钱币。用 /goldworks addfuel <物品id> [面值] 添加，面值 1 = 标准金币。"), false);
                            } else {
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "已登记的钱币（面值 1 = 标准金币）："), false);
                                for (Map.Entry<ResourceLocation, Integer> e : list) {
                                    String line = "  " + e.getKey() + " = " + e.getValue();
                                    ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                                }
                            }
                            return list.size();
                        })));
    }

    private static int add(CommandContext<CommandSourceStack> ctx, int value) {
        try {
            ResourceLocation id = ResourceLocationArgument.getId(ctx, "item");
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item == null) {
                ctx.getSource().sendFailure(Component.literal("找不到这个物品，检查一下物品 id 写对没有。"));
                return 0;
            }
            CoinRegistry.set(id, value);
            String name = new ItemStack(item).getHoverName().getString();
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "已把 " + name + "（" + id + "）登记为面值 " + value + " 的钱币，机器立刻生效。"), false);
            return 1;
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("找不到这个物品，检查一下物品 id 写对没有。"));
            return 0;
        }
    }
}
