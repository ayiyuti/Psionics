package com.psionics.spell;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 术式图：PSI 式函数求值的自定义术式数据。
 *
 * 结构：一组放在网格上的片段，画布本身就是程序，无需手动连线。
 * - 效果片段（trick）：真正生效的节点，按阅读顺序（从上到下、从左到右）依次执行；
 * - 参数片段：选择符（实体）与向量（位置），必须放在效果自己的参数输入面上
 *   （每个效果定义从上下左右哪个面进参，见 paramFaceOf），即被该效果「吃掉」作为参数，
 *   每个参数片段只能被一个效果使用；没有参数时效果走默认行为；
 * - 修饰符片段：挂在相邻的效果片段上（不得占用该效果的参数输入面），强化那一个效果。
 *
 * 存进术式弹 NBT（"SpellGraph"）：ListTag，每项 {id, x, y, mods:[...]}。
 * 老格式的 link 字段读取时忽略；老的 "Spell" 字符串格式仍兼容（视为单效果）。
 */
public class SpellGraph {

    public static class Piece {
        public String id;
        public int x, y;
        /** 旧版执行链字段，仅保留兼容读取，不再参与求值。 */
        public int link = -1;
        /** 参数输入面（0上 1下 2左 3右）；-1 = 用该效果的默认面。编辑台内可旋转。 */
        public int face = -1;
        /** 修饰符片段：挂在宿主上的修饰符 id 列表（存在效果片段上）。 */
        public final List<String> mods = new ArrayList<>();

        public Piece(String id, int x, int y) { this.id = id; this.x = x; this.y = y; }

        /** 实际生效的参数输入面（未自定义时用默认面） */
        public int effectiveFace() {
            return face >= 0 ? face : paramFaceOf(id);
        }
    }

    /** 编译产物：一个待执行的效果 + 它吃到的参数片段（可为 null = 用默认行为） */
    public static class Compiled {
        public final Piece effect;
        public final Piece param;

        public Compiled(Piece effect, Piece param) {
            this.effect = effect;
            this.param = param;
        }
    }

    public final List<Piece> pieces = new ArrayList<>();

    // ===== 片段属性表 =====

    public static boolean isEffect(String id) {
        return switch (id) {
            case "bolt", "burn", "heal", "blink",
                 "smite", "levitate", "ward", "snare", "spirit_ball" -> true;
            default -> false;
        };
    }

    public static boolean isModifier(String id) {
        return switch (id) {
            case "damage_up", "radius", "pierce", "multishot",
                 "twin", "extend", "efficiency", "swiftness" -> true;
            default -> false;
        };
    }

    /** 选择符：实体参数片段 */
    public static boolean isSelector(String id) {
        return switch (id) {
            case "selector_target", "selector_caster" -> true;
            default -> false;
        };
    }

    /** 向量：位置参数片段 */
    public static boolean isVector(String id) {
        return switch (id) {
            case "vector_hit", "vector_caster" -> true;
            default -> false;
        };
    }

    public static boolean isParamPiece(String id) {
        return isSelector(id) || isVector(id);
    }

    /**
     * 效果片段的参数类型："entity" 需要选择符，"vector" 需要向量，null 无参数。
     * bolt/burn/heal/levitate/snare 作用于实体；blink/smite 作用于位置；ward 无参。
     */
    public static String paramTypeOf(String effectId) {
        return switch (effectId) {
            case "bolt", "burn", "heal", "levitate", "snare", "spirit_ball" -> "entity";
            case "blink", "smite" -> "vector";
            default -> null;
        };
    }

    // 参数输入面：PSI 式，每个效果定义自己从哪个面进参
    public static final int FACE_UP = 0, FACE_DOWN = 1, FACE_LEFT = 2, FACE_RIGHT = 3;
    private static final int[] FACE_DX = {0, 0, -1, 1};
    private static final int[] FACE_DY = {-1, 1, 0, 0};

    /**
     * 效果片段的参数输入面（PSI 式插座）：参数片段必须放在该面才被吃掉。
     * 灵能弹/灼烧/跃迁从左面进参，治愈/落雷从上面，浮空从下面，缠绕从右面。
     */
    public static int paramFaceOf(String effectId) {
        return switch (effectId) {
            case "bolt", "burn", "blink", "spirit_ball" -> FACE_LEFT;
            case "heal", "smite" -> FACE_UP;
            case "levitate" -> FACE_DOWN;
            case "snare" -> FACE_RIGHT;
            default -> -1; // ward 无参
        };
    }

    /** 面的中文名（提示用） */
    public static String faceName(int face) {
        return switch (face) {
            case FACE_UP -> "上";
            case FACE_DOWN -> "下";
            case FACE_LEFT -> "左";
            case FACE_RIGHT -> "右";
            default -> "?";
        };
    }

    /** 片段基础耗能（修饰符加到宿主效果上，参数片段单独计） */
    public static int baseCost(String id) {
        return switch (id) {
            case "bolt" -> 60;
            case "spirit_ball" -> 100;
            case "burn" -> 80;
            case "heal" -> 70;
            case "blink" -> 120;
            case "damage_up" -> 40;
            case "radius" -> 50;
            case "pierce" -> 60;
            case "multishot" -> 80;
            case "smite" -> 100;
            case "levitate" -> 70;
            case "ward" -> 90;
            case "snare" -> 60;
            case "twin" -> 90;
            case "extend" -> 50;
            case "efficiency" -> 60;
            case "swiftness" -> 40;
            case "selector_target", "selector_caster", "vector_hit", "vector_caster" -> 10;
            default -> 0;
        };
    }

    public static String pieceName(String id) {
        return switch (id) {
            case "bolt" -> "灵能弹";
            case "spirit_ball" -> "灵能球";
            case "burn" -> "灼烧";
            case "heal" -> "治愈";
            case "blink" -> "跃迁";
            case "damage_up" -> "增幅";
            case "radius" -> "范围";
            case "pierce" -> "穿透";
            case "multishot" -> "分裂";
            case "smite" -> "落雷";
            case "levitate" -> "浮空";
            case "ward" -> "灵盾";
            case "snare" -> "缠绕";
            case "twin" -> "双唱";
            case "extend" -> "延续";
            case "efficiency" -> "节流";
            case "swiftness" -> "迅捷";
            case "selector_target" -> "选择符·目标";
            case "selector_caster" -> "选择符·射手";
            case "vector_hit" -> "向量·命中点";
            case "vector_caster" -> "向量·射手位置";
            default -> id;
        };
    }

    // ===== 构建与校验 =====

    public void add(Piece p) { pieces.add(p); }

    /** 修饰符数量上限（单个效果最多挂 3 个） */
    public static final int MAX_MODS_PER_EFFECT = 3;

    /**
     * 校验术式图是否可编译。返回错误提示，null = 通过。
     * 规则：至少一个效果；片段 id 合法；修饰符必须与某个效果相邻。
     * 参数片段没被任何效果吃掉不算错误（PSI 式：闲置片段只是不参与）。
     */
    public String validate() {
        boolean hasEffect = false;
        for (Piece p : pieces) {
            if (isEffect(p.id)) {
                hasEffect = true;
            } else if (!isModifier(p.id) && !isParamPiece(p.id)) {
                return "未知片段: " + p.id;
            }
        }
        if (!hasEffect) return "至少要有一个效果片段";

        // 修饰符：与任意效果相邻（上下左右一格），且不占用该效果的参数输入面
        for (Piece p : pieces) {
            if (isModifier(p.id)) {
                Piece host = findModifierHost(p.x, p.y);
                if (host == null) return pieceName(p.id) + " 修饰符必须紧挨效果片段，且不占参数输入面";
                if (host.mods.size() >= MAX_MODS_PER_EFFECT
                        && !host.mods.contains(p.id)) {
                    return "每个效果最多挂 " + MAX_MODS_PER_EFFECT + " 个修饰符";
                }
            }
        }
        return null;
    }

    /** 找到修饰符可挂载的宿主效果：相邻效果中第一个「该格不是其参数输入面」的 */
    private Piece findModifierHost(int x, int y) {
        int[][] sides = {{x + 1, y}, {x - 1, y}, {x, y + 1}, {x, y - 1}};
        for (int[] s : sides) {
            Piece e = findEffectAt(s[0], s[1]);
            if (e == null) continue;
            int face = e.effectiveFace();
            if (face >= 0 && e.x + FACE_DX[face] == x && e.y + FACE_DY[face] == y) continue;
            return e;
        }
        return null;
    }

    /** 修饰符能否放在该格：必须紧挨效果，且不能占用效果的参数输入面 */
    public boolean canPlaceModifierAt(int x, int y) {
        return findModifierHost(x, y) != null;
    }

    /** 把修饰符吸附到相邻的宿主效果上（编译前调用） */
    public void attachModifiers() {
        for (Piece p : pieces) {
            if (!isModifier(p.id)) continue;
            Piece host = findModifierHost(p.x, p.y);
            if (host != null && !host.mods.contains(p.id) && host.mods.size() < MAX_MODS_PER_EFFECT) {
                host.mods.add(p.id);
            }
        }
    }

    private boolean isEffectAt(int x, int y) {
        return findEffectAt(x, y) != null;
    }

    private Piece findEffectAt(int x, int y) {
        for (Piece p : pieces) {
            if (isEffect(p.id) && p.x == x && p.y == y) return p;
        }
        return null;
    }

    /**
     * PSI 式函数求值编译：效果按阅读顺序（从上到下、从左到右）排列；
     * 每个效果只从自己的参数输入面（paramFaceOf）吃掉一个未占用的、类型匹配的参数片段。
     */
    public List<Compiled> compile() {
        List<Piece> effects = new ArrayList<>();
        for (Piece p : pieces) if (isEffect(p.id)) effects.add(p);
        effects.sort(Comparator.comparingInt((Piece p) -> p.y).thenComparingInt(p -> p.x));

        Set<Piece> used = new HashSet<>();
        List<Compiled> out = new ArrayList<>();
        for (Piece e : effects) {
            String type = paramTypeOf(e.id);
            Piece param = null;
            if (type != null) {
                // 只认参数输入面上的那一格（面可被玩家旋转自定义）
                int face = e.effectiveFace();
                Piece q = pieceAt(e.x + FACE_DX[face], e.y + FACE_DY[face]);
                if (q != null && !used.contains(q)) {
                    boolean match = "entity".equals(type) ? isSelector(q.id) : isVector(q.id);
                    if (match) {
                        param = q;
                        used.add(q);
                    }
                }
            }
            out.add(new Compiled(e, param));
        }
        return out;
    }

    private Piece pieceAt(int x, int y) {
        for (Piece p : pieces) {
            if (p.x == x && p.y == y) return p;
        }
        return null;
    }

    /** 总耗能：效果基础 + 各自修饰符 + 被用到的参数片段；每个「节流」让总耗能打 85 折 */
    public int totalCost() {
        attachModifiers();
        int cost = 0;
        int eff = 0;
        for (Piece p : pieces) {
            if (isEffect(p.id)) {
                cost += baseCost(p.id);
                for (String m : p.mods) {
                    cost += baseCost(m);
                    if (m.equals("efficiency")) eff++;
                }
            }
        }
        for (Compiled c : compile()) {
            if (c.param != null) cost += baseCost(c.param.id);
        }
        for (int i = 0; i < eff; i++) cost = (int) (cost * 0.85);
        return cost;
    }

    /** 阅读顺序（从上到下、从左到右）的效果列表 */
    public List<Piece> executionOrder() {
        List<Piece> effects = new ArrayList<>();
        for (Piece p : pieces) if (isEffect(p.id)) effects.add(p);
        effects.sort(Comparator.comparingInt((Piece p) -> p.y).thenComparingInt(p -> p.x));
        return effects;
    }

    /** 一行可读的术式描述，如「灵能弹·增幅 → 灼烧(选择符·射手)」 */
    public String describe() {
        List<Compiled> compiled = compile();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < compiled.size(); i++) {
            Compiled c = compiled.get(i);
            sb.append(pieceName(c.effect.id));
            for (String m : c.effect.mods) sb.append('·').append(pieceName(m));
            if (c.param != null) sb.append('(').append(pieceName(c.param.id)).append(')');
            if (i < compiled.size() - 1) sb.append(" → ");
        }
        return sb.toString();
    }

    // ===== NBT 序列化 =====

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Piece p : pieces) {
            CompoundTag t = new CompoundTag();
            t.putString("id", p.id);
            t.putInt("x", p.x);
            t.putInt("y", p.y);
            if (p.face >= 0) t.putInt("face", p.face);
            if (!p.mods.isEmpty()) {
                ListTag mods = new ListTag();
                for (String m : p.mods) mods.add(net.minecraft.nbt.StringTag.valueOf(m));
                t.put("mods", mods);
            }
            list.add(t);
        }
        tag.put("Pieces", list);
        return tag;
    }

    public static SpellGraph load(CompoundTag tag) {
        SpellGraph g = new SpellGraph();
        ListTag list = tag.getList("Pieces", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            Piece p = new Piece(t.getString("id"), t.getInt("x"), t.getInt("y"));
            // 旧存档的 link 字段忽略；face 缺省用默认面；mods 照读
            if (t.contains("face")) p.face = t.getInt("face");
            ListTag mods = t.getList("mods", Tag.TAG_STRING);
            for (int j = 0; j < mods.size(); j++) p.mods.add(mods.getString(j));
            g.pieces.add(p);
        }
        return g;
    }

    /** 从术式弹读取术式图；老格式（"Spell" 字符串）转成单效果。没有则返回 null。 */
    public static SpellGraph fromRound(ItemStack round) {
        var tag = round.getTag();
        if (tag == null) return null;
        if (tag.contains("SpellGraph")) return load(tag.getCompound("SpellGraph"));
        if (tag.contains("Spell")) {
            String s = tag.getString("Spell");
            if (!s.isEmpty() && isEffect(s)) {
                SpellGraph g = new SpellGraph();
                g.add(new Piece(s, 0, 0));
                return g;
            }
        }
        return null;
    }
}
