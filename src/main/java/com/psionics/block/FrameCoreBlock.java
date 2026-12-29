package com.psionics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 框架核心：摆到框架门框的空缺位置，用对应的灵之心右键激活。
 * 识别逻辑参照原版地狱门 PortalShape：在门框平面内量出门洞的宽和高，
 * 逐块验证边框（核心方块本身也算门框），验证通过后整个门洞灌满传送门。
 */
public class FrameCoreBlock extends Block {

    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    private static final net.minecraft.resources.ResourceLocation BOUNDARY_DIM =
            new net.minecraft.resources.ResourceLocation("goldworks", "boundary_dim");

    private final java.util.function.Supplier<Block> frameBlock;
    private final java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike> heartItem;
    private final java.util.function.Supplier<Block> portalBlock;
    private final String frameKey;

    public FrameCoreBlock(Properties props, java.util.function.Supplier<Block> frameBlock,
                          java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike> heartItem,
                          java.util.function.Supplier<Block> portalBlock, String frameKey) {
        super(props);
        this.frameBlock = frameBlock;
        this.heartItem = heartItem;
        this.portalBlock = portalBlock;
        this.frameKey = frameKey;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (!held.is(heartItem.get().asItem())) {
                player.displayClientMessage(Component.translatable("message.goldworks.frame_core_hint"), true);
                return InteractionResult.CONSUME;
            }
            // 原版地狱门式识别：从核心六向邻居的空位出发找门洞
            Block portal = portalBlock.get();
            SpiritPortalBlock.MeasuredPortal measured = null;
            for (Direction d : Direction.values()) {
                BlockPos start = pos.relative(d);
                BlockState s = level.getBlockState(start);
                if (s.isAir() || s.getBlock() == portal) {
                    measured = SpiritPortalBlock.measureInterior(level, start, frameBlock.get(), portal);
                    if (measured != null) break;
                }
            }
            if (measured == null) {
                int frames = countNearbyFrames(level, pos);
                player.displayClientMessage(Component.translatable(
                        "message.goldworks.frame_incomplete", frames), true);
                return InteractionResult.CONSUME;
            }
            // 交界传送门特殊规则
            net.minecraft.server.level.ServerLevel serverLevel = (net.minecraft.server.level.ServerLevel) level;
            boolean isBoundary = "boundary".equals(frameKey);
            if (isBoundary && serverLevel.dimension().location().equals(BOUNDARY_DIM)) {
                // 交界维度内不允许再开交界传送门
                player.displayClientMessage(Component.translatable(
                        "message.goldworks.boundary_denied"), true);
                return InteractionResult.CONSUME;
            }
            if (isBoundary) {
                // 其他维度同时只允许一扇交界传送门：新门开启时强制关闭旧门（跨维度、跨区块加载）
                closeOldBoundaryPortal(serverLevel, pos);
            }
            // 消耗之心（创造模式不消耗），整个门洞灌满传送门（薄片按门洞平面朝向摆放）
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            BlockState portalState = portal.defaultBlockState()
                    .setValue(SpiritPortalBlock.AXIS, measured.axis());
            for (BlockPos p : measured.interior()) {
                level.setBlock(p, portalState, 3);
            }
            // 激活音效：与原版地狱门开启一致
            level.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.displayClientMessage(Component.translatable("message.goldworks.portal_activated"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * 关闭同维度内旧登记的交界传送门：跨区块加载都生效。
     * 只需清掉锚点附近任意一格传送门方块，整扇连体的门会级联塌掉。
     */
    private void closeOldBoundaryPortal(net.minecraft.server.level.ServerLevel level, BlockPos newAnchor) {
        var data = com.psionics.world.BoundaryPortalSavedData.get(level.getServer());
        if (data == null) {
            return;
        }
        // 同维度规则：只关当前维度里登记的旧门，其他维度的门不受影响
        var old = data.get(level.dimension().location());
        if (old != null) {
            Block portalBlock = com.psionics.GoldWorks.BOUNDARY_PORTAL.get();
            // 门洞紧邻核心方块，扫描锚点周围 3 格足够命中；命中一格即整门级联消失
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        BlockPos p = new BlockPos(old.x() + dx, old.y() + dy, old.z() + dz);
                        // setBlock 会按需加载未加载的区块，保证跨区块强制关闭
                        if (level.getBlockState(p).getBlock() == portalBlock) {
                            level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
        data.set(level.dimension().location(),
                new com.psionics.world.BoundaryPortalSavedData.BlockPosHolder(
                        newAnchor.getX(), newAnchor.getY(), newAnchor.getZ()));
    }

    /** 统计核心六面相邻的框架/核心方块数，用于失败提示排查 */
    private int countNearbyFrames(Level level, BlockPos pos) {
        Block frame = frameBlock.get();
        int count = 0;
        for (Direction d : Direction.values()) {
            Block b = level.getBlockState(pos.relative(d)).getBlock();
            if (b == frame || b == this) count++;
        }
        return count;
    }
}
