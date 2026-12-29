package com.psionics.compat;

import com.ferreusveritas.dynamictrees.api.TreeRegistry;
import com.ferreusveritas.dynamictrees.block.DynamicSaplingBlock;
import com.ferreusveritas.dynamictrees.tree.species.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * 动态树（Dynamic Trees）兼容桥接。
 * 仅在 dynamictrees 模组已加载时才会被类加载（调用方先检查 ModList），
 * 未安装动态树时不会触碰本类，避免 NoClassDefFoundError。
 */
public final class DynamicTreesCompat {

    private DynamicTreesCompat() {}

    /**
     * 把指定位置的树苗直接转成动态树（带树枝分叉的树）。
     *
     * @param level       服务端世界
     * @param pos         树苗位置
     * @param speciesName 动态树树种全名，如 "goldworks:spirit"
     * @return 是否成功转成动态树
     */
    public static boolean growTree(ServerLevel level, BlockPos pos, String speciesName) {
        Species species = TreeRegistry.findSpecies(speciesName);
        if (species == null || !species.isValid()) {
            return false;
        }
        // 移除原树苗（false = 不产生掉落物），再由动态树接管
        level.removeBlock(pos, false);
        if (!DynamicSaplingBlock.canSaplingStay(level, species, pos)) {
            return false;
        }
        species.transitionToTree(level, pos);
        return true;
    }
}
