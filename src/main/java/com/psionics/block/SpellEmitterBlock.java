package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpellEmitterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 术式发射器：方块形态的术式炮台，机制类似原版发射器。
 * 六个朝向（放置时炮口水平指向玩家所视方向），单弹槽；红石信号上升沿发射一次。
 * 权杖「设备连接」模式右键：指哪瞄哪（仿植物魔法魔力发射器），开火优先朝瞄准点；潜行右键清除。
 * 右键用术式弹装填（新的替换旧的，旧弹掉出）；用灵能枪右键复制当前选中弹；
 * 手持充能灵能石板右键充能；潜行空手右键取出；空手右键看状态。
 */
public class SpellEmitterBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty TRIGGERED = BlockStateProperties.TRIGGERED;

    /** 北向基准模型的碰撞箱（模型朝北），按朝向旋转——木质机身外壳（仿植物魔法魔力发射器，按模型实际大小） */
    private static final double[][] BASE_BOXES = {
            {2.0, 2.0, 2.0, 14.0, 14.0, 14.0},   // 机身外壳 12×12×12
    };
    private static final VoxelShape[] SHAPES = buildShapes();

    public SpellEmitterBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(TRIGGERED, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TRIGGERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // 炮口指向玩家所视的水平方向（背向玩家），不再随俯仰变成朝上/朝下或指向玩家
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    /** 模型由方块实体渲染器整体旋转绘制，静态渲染交给渲染器（仿植物魔法魔力发射器） */
    @Override
    public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return net.minecraft.world.level.block.RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                        BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    /** 北向基准箱体按六个朝向旋转（与模型 blockstate 的 x/y 旋转一致） */
    private static VoxelShape[] buildShapes() {
        VoxelShape[] shapes = new VoxelShape[6];
        for (Direction dir : Direction.values()) {
            VoxelShape s = Shapes.empty();
            for (double[] b : BASE_BOXES) {
                int[] r = rotateBox(b, dir);
                s = Shapes.or(s, Block.box(r[0], r[1], r[2], r[3], r[4], r[5]));
            }
            shapes[dir.get3DDataValue()] = s;
        }
        return shapes;
    }

    private static int[] rotateBox(double[] b, Direction dir) {
        return switch (dir) {
            case NORTH -> new int[]{(int) Math.round(b[0]), (int) Math.round(b[1]), (int) Math.round(b[2]),
                    (int) Math.round(b[3]), (int) Math.round(b[4]), (int) Math.round(b[5])};
            case SOUTH -> new int[]{(int) Math.round(16 - b[3]), (int) Math.round(b[1]), (int) Math.round(16 - b[5]),
                    (int) Math.round(16 - b[0]), (int) Math.round(b[4]), (int) Math.round(16 - b[2])};
            case EAST -> new int[]{(int) Math.round(b[2]), (int) Math.round(b[1]), (int) Math.round(16 - b[3]),
                    (int) Math.round(b[5]), (int) Math.round(b[4]), (int) Math.round(16 - b[0])};
            case WEST -> new int[]{(int) Math.round(16 - b[5]), (int) Math.round(b[1]), (int) Math.round(b[0]),
                    (int) Math.round(16 - b[2]), (int) Math.round(b[4]), (int) Math.round(b[3])};
            case DOWN -> new int[]{(int) Math.round(b[0]), (int) Math.round(b[2]), (int) Math.round(b[1]),
                    (int) Math.round(b[3]), (int) Math.round(b[5]), (int) Math.round(b[4])};
            case UP -> new int[]{(int) Math.round(b[0]), (int) Math.round(16 - b[5]), (int) Math.round(16 - b[4]),
                    (int) Math.round(b[3]), (int) Math.round(16 - b[2]), (int) Math.round(16 - b[1])};
        };
    }

    /** 红石上升沿发射一次（与原版发射器同款触发） */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos,
                                Block block, BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
        boolean triggered = state.getValue(TRIGGERED);
        if (powered && !triggered) {
            level.setBlock(pos, state.setValue(TRIGGERED, Boolean.TRUE), 2);
            if (level.getBlockEntity(pos) instanceof SpellEmitterBlockEntity emitter) {
                emitter.fire(level, pos, state.getValue(FACING));
            }
        } else if (!powered && triggered) {
            level.setBlock(pos, state.setValue(TRIGGERED, Boolean.FALSE), 2);
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (level.getBlockEntity(pos) instanceof SpellEmitterBlockEntity emitter) {
            // 权杖：设备连接模式下两步绑定（仿植物魔法魔力发射器）
            if (held.getItem() == GoldWorks.SPIRIT_WAND.get()) {
                if (com.psionics.item.SpiritWandItem.getMode(held)
                        == com.psionics.item.SpiritWandItem.MODE_LINK) {
                    if (player.isShiftKeyDown()) {
                        if (!level.isClientSide) {
                            emitter.clearBinding();
                            player.displayClientMessage(Component.literal(
                                    "已清除绑定，恢复沿朝向发射"), true);
                        }
                        return InteractionResult.CONSUME;
                    }
                    // 权杖已有待绑定设备且不是本方块：让位给权杖 useOn 完成绑定，不覆盖待绑定状态
                    BlockPos pending = com.psionics.item.SpiritWandItem.getPendingEmitter(held);
                    if (pending != null && !pending.equals(pos)) {
                        return InteractionResult.PASS;
                    }
                    if (!level.isClientSide) {
                        com.psionics.item.SpiritWandItem.setPendingEmitter(held, pos);
                        player.displayClientMessage(Component.literal(
                                "开始绑定：再右键目标方块完成连接（潜行右键取消）"), true);
                        level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.2F);
                    }
                    return InteractionResult.CONSUME;
                } else {
                    if (!level.isClientSide) {
                        player.displayClientMessage(Component.literal(
                                "长按 R 切到「设备连接」后，右键发射器开始绑定（潜行右键清除绑定）"), true);
                    }
                    return InteractionResult.CONSUME;
                }
            }
            // 手持术式弹：装填（消耗手中弹，旧的掉出来）
            if (held.getItem() instanceof com.psionics.item.SpellRoundItem) {
                if (!level.isClientSide) {
                    ItemStack old = emitter.getRound();
                    emitter.setRound(held.copy());
                    held.shrink(1);
                    dropOld(level, pos, old);
                    level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
                    player.displayClientMessage(Component.literal(
                            "已装填术式：" + SpellEmitterBlockEntity.roundDisplayName(emitter.getRound())), true);
                }
                return InteractionResult.CONSUME;
            }
            // 手持灵能枪：复制当前选中的术式弹（颜色跟枪走）
            if (held.getItem() instanceof com.psionics.item.SpiritGunItem) {
                if (!level.isClientSide) {
                    ItemStack round = com.psionics.item.SpiritGunItem
                            .roundAt(held, com.psionics.item.SpiritGunItem.getSelected(held));
                    if (round.isEmpty()) round = com.psionics.item.SpiritGunItem.peekRound(held);
                    if (round.isEmpty()) {
                        player.displayClientMessage(Component.literal("枪的弹匣是空的，先去武器配置台装弹"), true);
                    } else {
                        ItemStack old = emitter.getRound();
                        emitter.setRound(round.copy());
                        emitter.setColorRgb(com.psionics.item.SpiritGunItem.getColorRgb(held));
                        dropOld(level, pos, old);
                        level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
                        player.displayClientMessage(Component.literal(
                                "已装填术式：" + SpellEmitterBlockEntity.roundDisplayName(emitter.getRound())
                                        + "（复制自灵能枪，弹匣不变）"), true);
                    }
                }
                return InteractionResult.CONSUME;
            }
            // 手持充能灵能石板：充能
            if (held.getItem() instanceof com.psionics.item.SpiritSlateItem) {
                if (!level.isClientSide) {
                    // 血灵浸染过的发射器不再吃普通灵能（含创造石板）
                    if (emitter.isBloodTint()
                            && !com.psionics.item.SpiritSlateItem.isBlood(held)) {
                        player.displayClientMessage(Component.literal(
                                "普通灵能无法输入：发射器已被血灵能浸染"), true);
                        return InteractionResult.CONSUME;
                    }
                    boolean bloodSlate = com.psionics.item.SpiritSlateItem.isBlood(held);
                    int before = emitter.getEnergy();
                    int drawn;
                    if (held.getItem() instanceof com.psionics.item.CreativeSpiritSlateItem) {
                        drawn = emitter.getCapacity() - before;
                    } else {
                        int charge = com.psionics.item.SpiritSlateItem.getCharge(held);
                        drawn = Math.min(charge, emitter.getCapacity() - before);
                        if (drawn > 0) com.psionics.item.SpiritSlateItem.setCharge(held, charge - drawn);
                    }
                    if (drawn > 0) {
                        emitter.setEnergy(before + drawn);
                        if (bloodSlate) {
                            // 血灵石板充能：发射器被浸染，玩家沾染血的诅咒
                            emitter.setBloodTint(true);
                            com.psionics.spirit.BloodCurseHandler.applyTo(player);
                        }
                        level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.9F);
                        player.displayClientMessage(Component.literal(
                                (bloodSlate ? "充入血灵能 +" : "充入灵能 +") + drawn
                                        + "（" + emitter.getEnergy() + "/" + emitter.getCapacity() + "）"), true);
                    } else if (bloodSlate) {
                        // 能量已满也能浸染：血灵能进入即生效
                        emitter.setBloodTint(true);
                        com.psionics.spirit.BloodCurseHandler.applyTo(player);
                        player.displayClientMessage(Component.literal(
                                "发射器灵能已满，血灵能已浸染"), true);
                    } else {
                        player.displayClientMessage(Component.literal("发射器灵能已满，或石板没有灵能"), true);
                    }
                }
                return InteractionResult.CONSUME;
            }
            // 手持术式增幅水晶：嵌入/取出
            if (held.getItem() instanceof com.psionics.item.SpellAmplifierItem) {
                com.psionics.item.SpellAmplifierItem.install(level, pos, player, emitter, held);
                return InteractionResult.CONSUME;
            }
            // 潜行空手：取出术式弹
            if (held.isEmpty() && player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    ItemStack round = emitter.getRound();
                    if (!round.isEmpty()) {
                        emitter.setRound(ItemStack.EMPTY);
                        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5,
                                pos.getZ() + 0.5, round));
                        player.displayClientMessage(Component.literal("已取出术式弹"), true);
                    } else {
                        player.displayClientMessage(Component.literal("发射器里没有术式弹"), true);
                    }
                }
                return InteractionResult.CONSUME;
            }
            // 空手右键：看状态
            if (held.isEmpty()) {
                if (!level.isClientSide) {
                    if (emitter.getRound().isEmpty()) {
                        player.displayClientMessage(Component.literal(
                                "发射器：空弹槽，手持术式弹或灵能枪右键装填"), true);
                    } else {
                        player.displayClientMessage(Component.literal(
                                "发射器：当前术式 " + SpellEmitterBlockEntity.roundDisplayName(emitter.getRound())
                                        + "，" + (emitter.isBloodTint() ? "血灵能 " : "灵能 ")
                                        + emitter.getEnergy() + "/" + emitter.getCapacity()
                                        + "，增幅水晶 " + emitter.getAmplifiers() + "/" + emitter.MAX_AMPLIFIERS
                                        + "（潜行空手取出）"), true);
                    }
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.END_ROD,
                                pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0.0);
                    }
                }
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    private static void dropOld(Level level, BlockPos pos, ItemStack old) {
        if (!old.isEmpty()) {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5,
                    pos.getZ() + 0.5, old));
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        // 高级版必须返回对应的高级方块实体：类型与注册的 BlockEntityType 不符时
        // 区块加载会判定实体无效并丢弃，方块本体由渲染器绘制，没实体就整块透明
        if (state.is(GoldWorks.SPELL_EMITTER_ADVANCED.get())) {
            return new com.psionics.blockentity.AdvancedSpellEmitterBlockEntity(pos, state);
        }
        return new SpellEmitterBlockEntity(pos, state);
    }
}
