package com.psionics.network;

import com.psionics.GoldWorks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/**
 * 灵光网络通道：目前只做一件事——把服务端算出的含灵能量同步到客户端，
 * 供右上角药剂式长条 HUD 显示。世界种子只有服务端有，客户端拿不到，
 * 所以走网络包。
 */
public final class GoldWorksNetwork {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GoldWorks.MODID, "main"),
            () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    private static int id = 0;

    public static void register() {
        CHANNEL.registerMessage(id++, SpiritEnergyPacket.class,
                SpiritEnergyPacket::encode, SpiritEnergyPacket::decode, SpiritEnergyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, SelectRoundPacket.class,
                SelectRoundPacket::encode, SelectRoundPacket::decode, SelectRoundPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, UpdateGridPacket.class,
                UpdateGridPacket::encode, UpdateGridPacket::decode, UpdateGridPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, CompileSpellPacket.class,
                CompileSpellPacket::encode, CompileSpellPacket::decode, CompileSpellPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SetWandModePacket.class,
                SetWandModePacket::encode, SetWandModePacket::decode, SetWandModePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SetBookshelfPresetPacket.class,
                SetBookshelfPresetPacket::encode, SetBookshelfPresetPacket::decode, SetBookshelfPresetPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** 客户端把整张画布发给服务端保存。 */
    public static void sendGrid(net.minecraft.core.BlockPos pos, com.psionics.spell.SpellGraph grid) {
        CHANNEL.sendToServer(new UpdateGridPacket(pos, grid));
    }

    /** 客户端请求编译画布上的术式。 */
    public static void sendCompile(net.minecraft.core.BlockPos pos) {
        CHANNEL.sendToServer(new CompileSpellPacket(pos));
    }

    /** C2S：同步编辑台画布（整图覆盖）。 */
    public record UpdateGridPacket(net.minecraft.core.BlockPos pos, com.psionics.spell.SpellGraph grid) {

        public static void encode(UpdateGridPacket pkt, FriendlyByteBuf buf) {
            buf.writeBlockPos(pkt.pos);
            buf.writeNbt(pkt.grid.save());
        }

        public static UpdateGridPacket decode(FriendlyByteBuf buf) {
            var pos = buf.readBlockPos();
            var tag = buf.readNbt();
            return new UpdateGridPacket(pos, tag == null ? new com.psionics.spell.SpellGraph()
                    : com.psionics.spell.SpellGraph.load(tag));
        }

        public static void handle(UpdateGridPacket pkt, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                if (player.level().getBlockEntity(pkt.pos)
                        instanceof com.psionics.blockentity.SpellEditingTableBlockEntity be) {
                    be.setGrid(pkt.grid);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** C2S：请求编译，结果用动作栏提示。 */
    public record CompileSpellPacket(net.minecraft.core.BlockPos pos) {

        public static void encode(CompileSpellPacket pkt, FriendlyByteBuf buf) {
            buf.writeBlockPos(pkt.pos);
        }

        public static CompileSpellPacket decode(FriendlyByteBuf buf) {
            return new CompileSpellPacket(buf.readBlockPos());
        }

        public static void handle(CompileSpellPacket pkt, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                if (player.level().getBlockEntity(pkt.pos)
                        instanceof com.psionics.blockentity.SpellEditingTableBlockEntity be) {
                    String err = be.compile(player);
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            err == null ? "编译成功：术式弹已放入背包" : "编译失败：" + err), true);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** 客户端轮盘选弹：把选中的弹索引发给服务端。 */
    public static void sendSelectRound(int index) {
        CHANNEL.sendToServer(new SelectRoundPacket(index));
    }

    /** C2S：轮盘选中弹匣里的第 index 发弹。 */
    public record SelectRoundPacket(int index) {

        public static void encode(SelectRoundPacket pkt, FriendlyByteBuf buf) {
            buf.writeVarInt(pkt.index);
        }

        public static SelectRoundPacket decode(FriendlyByteBuf buf) {
            return new SelectRoundPacket(buf.readVarInt());
        }

        public static void handle(SelectRoundPacket pkt, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                for (net.minecraft.world.InteractionHand hand : net.minecraft.world.InteractionHand.values()) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (stack.getItem() instanceof com.psionics.item.SpiritGunItem) {
                        if (pkt.index >= 0 && pkt.index < com.psionics.item.SpiritGunItem.magSize(stack)) {
                            com.psionics.item.SpiritGunItem.setSelected(stack, pkt.index);
                            ItemStack round = com.psionics.item.SpiritGunItem.roundAt(stack, pkt.index);
                            String name = round.isEmpty() ? "空"
                                    : "术式弹·" + com.psionics.item.SpellRoundItem.displayName(round);
                            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                                    "已切换：" + name), true);
                        }
                        break;
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** 客户端权杖轮盘选定功能：把模式发给服务端。 */
    public static void sendSetWandMode(int mode) {
        CHANNEL.sendToServer(new SetWandModePacket(mode));
    }

    /** C2S：设置手上权杖的功能模式（0=发射，1=装置状态，2=设备连接）。 */
    public record SetWandModePacket(int mode) {

        public static void encode(SetWandModePacket pkt, FriendlyByteBuf buf) {
            buf.writeVarInt(pkt.mode);
        }

        public static SetWandModePacket decode(FriendlyByteBuf buf) {
            return new SetWandModePacket(buf.readVarInt());
        }

        public static void handle(SetWandModePacket pkt, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                if (pkt.mode < 0 || pkt.mode > 2) return;
                for (net.minecraft.world.InteractionHand hand : net.minecraft.world.InteractionHand.values()) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (stack.getItem() instanceof com.psionics.item.SpiritWandItem) {
                        com.psionics.item.SpiritWandItem.setMode(stack, pkt.mode);
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                                "权杖模式：" + com.psionics.item.SpiritWandItem.modeName(pkt.mode)), true);
                        break;
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** 客户端书架预设轮盘选定：把方块位置和预设下标发给服务端。 */
    public static void sendSetBookshelfPreset(net.minecraft.core.BlockPos pos, int preset) {
        CHANNEL.sendToServer(new SetBookshelfPresetPacket(pos, preset));
    }

    /** C2S：直接选定灵能书架的预设（一步到位，只扣该档切换费）。 */
    public record SetBookshelfPresetPacket(net.minecraft.core.BlockPos pos, int preset) {

        public static void encode(SetBookshelfPresetPacket pkt, FriendlyByteBuf buf) {
            buf.writeBlockPos(pkt.pos);
            buf.writeVarInt(pkt.preset);
        }

        public static SetBookshelfPresetPacket decode(FriendlyByteBuf buf) {
            return new SetBookshelfPresetPacket(buf.readBlockPos(), buf.readVarInt());
        }

        public static void handle(SetBookshelfPresetPacket pkt, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                // 距离校验：8 格内才能操作
                if (player.distanceToSqr(pkt.pos.getX() + 0.5, pkt.pos.getY() + 0.5, pkt.pos.getZ() + 0.5) > 64.0) return;
                if (player.level().getBlockEntity(pkt.pos)
                        instanceof com.psionics.blockentity.SpiritBookshelfBlockEntity shelf) {
                    var presets = com.psionics.blockentity.SpiritBookshelfBlockEntity.PRESETS;
                    int result = shelf.selectPreset(pkt.preset);
                    if (result == 1) {
                        var p = presets[shelf.getPreset()];
                        player.level().playSound(null, pkt.pos,
                                net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                                net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.4F);
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal(String.format(
                                "预设切换：%s（切换消耗 %d，维持每秒 %d）",
                                p.name(), p.switchCost(), p.upkeep())), true);
                    } else if (result == 2) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                                "已是该预设，不扣灵能"), true);
                    } else if (result == 0) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal(String.format(
                                "灵能不足：切换到「%s」需要 %d 点，当前 %d 点（灵能球命中书架可充能）",
                                pkt.preset >= 0 && pkt.preset < presets.length ? presets[pkt.preset].name() : "?",
                                pkt.preset >= 0 && pkt.preset < presets.length ? presets[pkt.preset].switchCost() : 0,
                                shelf.getEnergy())), true);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** 服务端每秒把当前含灵能量推给持透镜的玩家。 */
    public static void sendEnergy(ServerPlayer player, int energy) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SpiritEnergyPacket(energy));
    }

    /** S2C：含灵能量（0-100）。 */
    public record SpiritEnergyPacket(int energy) {

        public static void encode(SpiritEnergyPacket pkt, FriendlyByteBuf buf) {
            buf.writeVarInt(pkt.energy);
        }

        public static SpiritEnergyPacket decode(FriendlyByteBuf buf) {
            return new SpiritEnergyPacket(buf.readVarInt());
        }

        public static void handle(SpiritEnergyPacket pkt, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> com.psionics.client.SpiritHudOverlay.updateEnergy(pkt.energy));
            ctx.get().setPacketHandled(true);
        }
    }
}
