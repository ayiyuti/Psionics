package com.psionics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 地城之门：地下城系统的传送踏板。
 * 地表竖井底部的门 → 传送到地下城维度入口大厅（0,0）；
 * 地下城入口大厅的门 → 回到进入前记录的地表位置。
 * 门是 4 像素高的无碰撞踏板，玩家踩上去即触发，4 秒冷却防止反复传送。
 */
public class DungeonGateBlock extends Block {

    private static final String COOLDOWN_KEY = "goldworks_dungeon_cooldown";

    /** 地下城总开关：false 时门不再传送，仅提示未开放。恢复地下城改为 true 即可。 */
    public static boolean DUNGEON_ENABLED = false;
    private static final String RETURN_X_KEY = "goldworks_dungeon_return_x";
    private static final String RETURN_Y_KEY = "goldworks_dungeon_return_y";
    private static final String RETURN_Z_KEY = "goldworks_dungeon_return_z";

    private static final ResourceLocation DUNGEON_DIM =
            new ResourceLocation("goldworks", "dungeon_dim");

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);

    public DungeonGateBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        if (!DUNGEON_ENABLED) {
            player.sendSystemMessage(Component.translatable("message.goldworks.dungeon_disabled"));
            return;
        }

        long now = serverLevel.getGameTime();
        if (now < player.getPersistentData().getLong(COOLDOWN_KEY)) return;
        player.getPersistentData().putLong(COOLDOWN_KEY, now + 80L); // 4 秒冷却

        boolean inDungeon = serverLevel.dimension().location().equals(DUNGEON_DIM);
        ResourceLocation dest = inDungeon
                ? new ResourceLocation("minecraft", "overworld") : DUNGEON_DIM;
        ServerLevel target = serverLevel.getServer().getLevel(
                ResourceKey.create(Registries.DIMENSION, dest));
        if (target == null) return;

        level.playSound(null, pos, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 0.8F);

        BlockPos landing;
        if (inDungeon) {
            // 回地表：回到进入地下城前的位置
            var data = player.getPersistentData();
            if (data.contains(RETURN_X_KEY)) {
                landing = new BlockPos(data.getInt(RETURN_X_KEY),
                        data.getInt(RETURN_Y_KEY), data.getInt(RETURN_Z_KEY));
            } else {
                BlockPos spawn = target.getSharedSpawnPos();
                landing = new BlockPos(spawn.getX(), spawn.getY(), spawn.getZ());
            }
        } else {
            // 进地下城：固定到入口大厅（0,0），门前一点的位置，并记下回程坐标
            landing = new BlockPos(0, com.psionics.world.DungeonChunkGenerator.FLOOR_Y + 1, 3);
            player.getPersistentData().putInt(RETURN_X_KEY, pos.getX());
            player.getPersistentData().putInt(RETURN_Y_KEY, pos.getY());
            player.getPersistentData().putInt(RETURN_Z_KEY, pos.getZ());
        }

        player.teleportTo(target, landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        target.playSound(null, landing, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.sendSystemMessage(Component.translatable(inDungeon
                ? "message.goldworks.dungeon_back" : "message.goldworks.dungeon_enter"));
    }
}
