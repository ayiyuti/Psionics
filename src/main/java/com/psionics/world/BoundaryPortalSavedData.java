package com.psionics.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * 交界传送门登记表：每个维度同时只允许一扇交界传送门。
 * 按维度各记一扇当前存活的门（锚点=门旁框架核心或门体位置），
 * 存在主世界维度的存档数据里，跨维度、跨区块加载都有效。
 * 玩家穿过门、自动搭门、核心激活门都会刷新登记——旧版本开的
 * 未登记的门，被穿过一次后也会纳入管理。
 */
public class BoundaryPortalSavedData extends SavedData {

    private static final String DATA_NAME = "goldworks_boundary_portal";

    private final Map<ResourceLocation, BlockPosHolder> portals = new HashMap<>();

    /** 取指定维度当前登记的门，没有返回 null */
    public BlockPosHolder get(ResourceLocation dim) {
        return portals.get(dim);
    }

    /** 登记指定维度的当前门 */
    public void set(ResourceLocation dim, BlockPosHolder pos) {
        portals.put(dim, pos);
        this.setDirty();
    }

    /** 清除指定维度的登记（该门被拆除时） */
    public void clear(ResourceLocation dim) {
        portals.remove(dim);
        this.setDirty();
    }

    /** 登记是否指向指定维度、指定位置附近（±24 格，用于拆门时判断） */
    public boolean matches(ResourceLocation levelDim, int px, int py, int pz) {
        BlockPosHolder h = portals.get(levelDim);
        return h != null && Math.abs(h.x() - px) <= 24
                && Math.abs(h.y() - py) <= 24 && Math.abs(h.z() - pz) <= 24;
    }

    public static BoundaryPortalSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return null;
        }
        return overworld.getDataStorage().computeIfAbsent(
                BoundaryPortalSavedData::load, BoundaryPortalSavedData::new, DATA_NAME);
    }

    public static BoundaryPortalSavedData load(CompoundTag tag) {
        BoundaryPortalSavedData data = new BoundaryPortalSavedData();
        // 新格式：按维度逐条登记
        ListTag list = tag.getList("Portals", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            String dim = e.getString("Dim");
            if (!dim.isEmpty()) {
                data.portals.put(new ResourceLocation(dim), new BlockPosHolder(
                        e.getInt("X"), e.getInt("Y"), e.getInt("Z")));
            }
        }
        // 旧格式迁移：全服单扇 → 登记到对应维度名下
        if (data.portals.isEmpty() && tag.getBoolean("Present")) {
            String dim = tag.getString("Dim");
            if (!dim.isEmpty()) {
                data.portals.put(new ResourceLocation(dim), new BlockPosHolder(
                        tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<ResourceLocation, BlockPosHolder> e : portals.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putString("Dim", e.getKey().toString());
            c.putInt("X", e.getValue().x());
            c.putInt("Y", e.getValue().y());
            c.putInt("Z", e.getValue().z());
            list.add(c);
        }
        tag.put("Portals", list);
        return tag;
    }

    /** 轻量坐标载体，避免直接依赖 BlockPos 的构造语义 */
    public record BlockPosHolder(int x, int y, int z) {
    }
}
