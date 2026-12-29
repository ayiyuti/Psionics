package com.psionics.coin;

import com.psionics.GoldWorks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 钱币登记表：记录每个物品的面值（1 = 标准金币）。
 * 数据保存在 config/goldworks-coins.txt，每行一条：模组id:物品id=面值
 * 两种添加方式：游戏里用 /goldworks addfuel 指令，或手动编辑该文件后重启/重登。
 * 没登记过的物品：只要打上了 goldworks:coins 标签（含 forge:coins、c:coins），
 * 默认面值按 1 算；都没命中就不是钱币。
 */
public class CoinRegistry {
    private static final Map<ResourceLocation, Integer> VALUES = new LinkedHashMap<>();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("goldworks-coins.txt");
    private static boolean loaded = false;

    private static void ensureLoaded() {
        if (!loaded) load();
    }

    public static void load() {
        VALUES.clear();
        if (Files.exists(FILE)) {
            try {
                for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    int eq = line.lastIndexOf('=');
                    if (eq <= 0) continue;
                    try {
                        ResourceLocation id = new ResourceLocation(line.substring(0, eq).trim());
                        int value = Integer.parseInt(line.substring(eq + 1).trim());
                        if (value > 0) VALUES.put(id, value);
                    } catch (Exception ignored) {
                        // 单行格式不对就跳过，不影响其他行
                    }
                }
            } catch (IOException ignored) {
            }
        }
        loaded = true;
    }

    public static void save() {
        StringBuilder sb = new StringBuilder();
        sb.append("# GoldWorks 钱币登记表\n");
        sb.append("# 每行一条：模组id:物品id=面值（面值 1 = 标准金币，2 表示值两枚）\n");
        sb.append("# 也可以在游戏里用 /goldworks addfuel <物品id> [面值] 添加\n");
        for (Map.Entry<ResourceLocation, Integer> e : VALUES.entrySet()) {
            sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        }
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }

    /** 登记或更新一个钱币的面值；value <= 0 表示取消登记 */
    public static void set(ResourceLocation id, int value) {
        ensureLoaded();
        if (value <= 0) VALUES.remove(id);
        else VALUES.put(id, value);
        save();
    }

    /** 面值：0 表示不是钱币 */
    public static int getValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        ensureLoaded();
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) return 0;
        Integer v = VALUES.get(key);
        if (v != null) return v;
        return stack.is(GoldWorks.COINS_TAG) ? 1 : 0;
    }

    public static boolean isCoin(ItemStack stack) {
        return getValue(stack) > 0;
    }

    public static List<Map.Entry<ResourceLocation, Integer>> entries() {
        ensureLoaded();
        return new ArrayList<>(VALUES.entrySet());
    }
}
