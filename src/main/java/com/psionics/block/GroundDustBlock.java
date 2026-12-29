package com.psionics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * 地面粉末层：灵能粉 / 灰烬的放置形态，红石粉样式——
 * 一层薄薄的粉末铺在方块顶面，相邻的同种粉末会自动连成
 * 直线、拐角或十字（NORTH/SOUTH/EAST/WEST 四向连接状态）。
 * 没有碰撞，下方方块被挖掉就碎掉，掉回对应的粉末物品。
 *
 * 灰烬版是引信：用打火石等火源点燃后，火头沿连接的灰烬线
 * 一路烧过去（每格几 tick），烧到的生物着火，烧到相邻的
 * TNT 就把它点燃。烧过的灰烬化为灰烬消失，不掉落。
 */
public class GroundDustBlock extends Block {

    /** 1 像素高的薄层，和红石粉一样贴地 */
    public static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    /** 引信点燃状态 */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** 火头在每格灰烬上停留的时长（tick），不同引信燃速不同 */
    private final int burnTicks;

    /** 是否是引信（灰烬为 true，灵能粉为 false） */
    private final boolean fuse;

    public GroundDustBlock(Properties props, boolean fuse, int burnTicks) {
        super(props);
        this.fuse = fuse;
        this.burnTicks = burnTicks;
        registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false).setValue(SOUTH, false)
                .setValue(EAST, false).setValue(WEST, false)
                .setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, LIT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** 只能放在顶面结实的方块上 */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** 相邻是同种粉末就连起来 */
    private boolean connects(LevelAccessor level, BlockPos pos, Direction dir) {
        return level.getBlockState(pos.relative(dir)).getBlock() == this;
    }

    private BlockState withConnections(BlockState state, LevelAccessor level, BlockPos pos) {
        return state.setValue(NORTH, connects(level, pos, Direction.NORTH))
                .setValue(SOUTH, connects(level, pos, Direction.SOUTH))
                .setValue(EAST, connects(level, pos, Direction.EAST))
                .setValue(WEST, connects(level, pos, Direction.WEST));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (!canSurvive(this.defaultBlockState(), ctx.getLevel(), ctx.getClickedPos())) return null;
        return withConnections(this.defaultBlockState(), ctx.getLevel(), ctx.getClickedPos());
    }

    /** 邻居变化时重算连接；支撑没了就碎掉（掉落走战利品表） */
    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
        return withConnections(state, level, pos);
    }

    // ---------- 引信逻辑（仅灰烬） ----------

    /**
     * 自实现点燃：不依赖原版易燃注册表，只要相邻（含上方）
     * 出现火（打火石、岩浆引燃等），灰烬线就地转为点燃状态。
     */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos,
                                Block neighborBlock, BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, neighborBlock, fromPos, isMoving);
        if (level.isClientSide || !fuse || state.getValue(LIT)) return;
        for (Direction dir : Direction.values()) {
            if (level.getBlockState(pos.relative(dir)).is(Blocks.FIRE)) {
                igniteFuse(level, pos, state);
                return;
            }
        }
    }

    /** 灰烬被点着：原地转为点燃状态，开始引信倒计时 */
    private void igniteFuse(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(LIT, true), 3);
        level.scheduleTick(pos, this, burnTicks);
        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** 火头烧到这一格：冒火冒烟、点燃相邻引信和 TNT、烧到生物，然后烧尽消失 */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (!state.getValue(LIT)) return;

        double x = pos.getX() + 0.5, y = pos.getY() + 0.1, z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.FLAME, x, y, z, 4, 0.2, 0.05, 0.2, 0.01);
        level.sendParticles(ParticleTypes.SMOKE, x, y + 0.1, z, 3, 0.2, 0.05, 0.2, 0.01);

        // 点燃相邻的灰烬引信
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos np = pos.relative(dir);
            BlockState ns = level.getBlockState(np);
            if (ns.getBlock() == this && !ns.getValue(LIT)) {
                level.setBlock(np, ns.setValue(LIT, true), 3);
                level.scheduleTick(np, this, burnTicks);
            }
        }
        // 烧到相邻的 TNT：把它点燃
        for (Direction dir : Direction.values()) {
            BlockPos np = pos.relative(dir);
            if (level.getBlockState(np).getBlock() == Blocks.TNT) {
                level.removeBlock(np, false);
                PrimedTnt tnt = new PrimedTnt(level, np.getX() + 0.5, np.getY(), np.getZ() + 0.5, null);
                level.addFreshEntity(tnt);
                level.playSound(null, np, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
        // 站在火头上的生物着火
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos));
        for (LivingEntity victim : victims) {
            victim.setSecondsOnFire(2);
        }

        // 烧尽消失（不掉落）
        level.removeBlock(pos, false);
    }
}
