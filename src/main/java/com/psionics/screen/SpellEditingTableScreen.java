package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.SpellEditingTableMenu;
import com.psionics.network.GoldWorksNetwork;
import com.psionics.spell.SpellGraph;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 术式编辑台界面（PSI programmer 纯图形版，函数求值式）。
 *
 * 无物品槽、无背包栏：12×12 大画布占满面板，右键画布空格弹出片段选择菜单
 * （像 PSI 一样右键选函数），选中即摆放，按住拖动连续铺设；
 * 右键已有片段删除。画布本身就是程序：效果按阅读顺序执行，
 * 参数片段要贴在效果自己的进参面上才被吃掉（画橙线），无需手动连线；
 * 悬停效果按 R 顺时针旋转进参面（每个效果有默认面，可自定义）。
 * 编译直接消耗背包里的空术式弹与灵能粉，产物进背包。
 */
public class SpellEditingTableScreen extends AbstractContainerScreen<SpellEditingTableMenu> {

    // 画布几何：12×12，每格 20px，占满面板
    private static final int CANVAS_X = 8, CANVAS_Y = 8;
    private static final int CELL = 20, GRID_W = 12, GRID_H = 12;

    /** 右键菜单里的片段顺序：效果在前，参数片段居中，修饰符在后 */
    private static final String[] PIECE_ORDER = {
            "bolt", "burn", "heal", "blink", "spirit_ball", "smite", "levitate", "ward", "snare",
            "selector_target", "selector_caster", "vector_hit", "vector_caster",
            "damage_up", "radius", "pierce", "multishot",
            "twin", "extend", "efficiency", "swiftness"
    };
    /** 菜单行数（2 列布局） */
    private static final int PICKER_ROWS = (PIECE_ORDER.length + 1) / 2;

    // 配色（PSI 风：近黑底、暗格线、取景框光标）
    private static final int COL_PANEL = 0xFF0C0C10;
    private static final int COL_BORDER = 0xFF2E2E36;
    private static final int COL_CELL = 0xFF19191E;
    private static final int COL_GRID = 0xFF050507;
    private static final int COL_PARAM = 0xFFFF9A3D;     // 橙线：效果吃掉的参数
    private static final int COL_SEL = 0xFFFFD75E;
    private static final int COL_HOVER = 0xFFFF5555;     // 红取景框：悬停光标
    private static final int COL_TEXT = 0xFFE8E8E8;
    private static final int COL_DIM = 0xFF8A8A94;
    private static final int COL_OK = 0xFF6EE7A0;
    private static final int COL_ERR = 0xFFFF5555;

    /** 片段 id → 物品（画布与菜单上画图标用） */
    private static final Map<String, Item> PIECE_ITEMS = new HashMap<>();

    /** 本地工作副本：每次改动立即整图同步给服务端 */
    private SpellGraph local;
    /** 当前画笔片段（右键菜单选择后保留，左键空格可直接铺） */
    private String selectedPiece;
    /** 界面上的临时提示（如修饰符位置错误） */
    private String status;
    /** 拖动铺设中 */
    private boolean painting = false;
    private int lastPaintX = -1, lastPaintY = -1;
    /** 最近一帧鼠标位置（R 键旋转进参面用） */
    private int lastMouseX = -1, lastMouseY = -1;
    /** 右键片段选择菜单 */
    private boolean pickerOpen = false;
    private int pickerCellX = -1, pickerCellY = -1;
    private int pickerX, pickerY;

    public SpellEditingTableScreen(SpellEditingTableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 256;
        this.imageHeight = 292;
        if (PIECE_ITEMS.isEmpty()) {
            PIECE_ITEMS.put("bolt", GoldWorks.SPELL_PIECE_BOLT.get());
            PIECE_ITEMS.put("burn", GoldWorks.SPELL_PIECE_BURN.get());
            PIECE_ITEMS.put("heal", GoldWorks.SPELL_PIECE_HEAL.get());
            PIECE_ITEMS.put("blink", GoldWorks.SPELL_PIECE_BLINK.get());
            PIECE_ITEMS.put("spirit_ball", GoldWorks.SPELL_PIECE_SPIRIT_BALL.get());
            PIECE_ITEMS.put("damage_up", GoldWorks.SPELL_PIECE_DAMAGE_UP.get());
            PIECE_ITEMS.put("radius", GoldWorks.SPELL_PIECE_RADIUS.get());
            PIECE_ITEMS.put("pierce", GoldWorks.SPELL_PIECE_PIERCE.get());
            PIECE_ITEMS.put("multishot", GoldWorks.SPELL_PIECE_MULTISHOT.get());
            PIECE_ITEMS.put("smite", GoldWorks.SPELL_PIECE_SMITE.get());
            PIECE_ITEMS.put("levitate", GoldWorks.SPELL_PIECE_LEVITATE.get());
            PIECE_ITEMS.put("ward", GoldWorks.SPELL_PIECE_WARD.get());
            PIECE_ITEMS.put("snare", GoldWorks.SPELL_PIECE_SNARE.get());
            PIECE_ITEMS.put("twin", GoldWorks.SPELL_PIECE_TWIN.get());
            PIECE_ITEMS.put("extend", GoldWorks.SPELL_PIECE_EXTEND.get());
            PIECE_ITEMS.put("efficiency", GoldWorks.SPELL_PIECE_EFFICIENCY.get());
            PIECE_ITEMS.put("swiftness", GoldWorks.SPELL_PIECE_SWIFTNESS.get());
            PIECE_ITEMS.put("selector_target", GoldWorks.SPELL_PIECE_SELECTOR_TARGET.get());
            PIECE_ITEMS.put("selector_caster", GoldWorks.SPELL_PIECE_SELECTOR_CASTER.get());
            PIECE_ITEMS.put("vector_hit", GoldWorks.SPELL_PIECE_VECTOR_HIT.get());
            PIECE_ITEMS.put("vector_caster", GoldWorks.SPELL_PIECE_VECTOR_CASTER.get());
        }
    }

    @Override
    protected void init() {
        super.init();
        // 从方块实体读回画布（随存档保留，重开界面不丢）
        this.local = copyOf(menu.getBe().getGrid());
        this.status = null;
        this.pickerOpen = false;
    }

    // ===== 数据操作 =====

    private static SpellGraph copyOf(SpellGraph src) {
        SpellGraph g = new SpellGraph();
        for (SpellGraph.Piece p : src.pieces) {
            SpellGraph.Piece c = new SpellGraph.Piece(p.id, p.x, p.y);
            c.mods.addAll(p.mods);
            c.face = p.face;
            g.pieces.add(c);
        }
        return g;
    }

    private void syncGrid() {
        GoldWorksNetwork.sendGrid(menu.getBe().getBlockPos(), copyOf(local));
    }

    private int pieceIndexAt(int cx, int cy) {
        for (int i = 0; i < local.pieces.size(); i++) {
            SpellGraph.Piece p = local.pieces.get(i);
            if (p.x == cx && p.y == cy) return i;
        }
        return -1;
    }

    private void handleCanvasClick(int cx, int cy, int button) {
        int idx = pieceIndexAt(cx, cy);
        if (button == 1) { // 右键：有片段删除，空白处弹出片段选择菜单
            if (idx >= 0) {
                removePiece(idx);
                return;
            }
            openPicker(cx, cy);
            return;
        }
        if (idx >= 0) return;
        // 空格：左键用当前画笔直接铺一个
        if (paintSelected(cx, cy, true)) {
            painting = true;
            lastPaintX = cx;
            lastPaintY = cy;
            syncGrid();
        }
    }

    /** 在空格铺一个选中的片段；strict=true 时提示失败原因，拖动铺设时静默跳过 */
    private boolean paintSelected(int cx, int cy, boolean strict) {
        if (selectedPiece == null) {
            if (strict) status = "右键画布选择片段";
            return false;
        }
        if (pieceIndexAt(cx, cy) >= 0) return false;
        if (SpellGraph.isModifier(selectedPiece)) {
            if (!local.canPlaceModifierAt(cx, cy)) {
                if (strict) status = "修饰符要紧挨效果，且别占参数输入面";
                return false;
            }
        }
        local.add(new SpellGraph.Piece(selectedPiece, cx, cy));
        status = null;
        return true;
    }

    private void removePiece(int idx) {
        local.pieces.remove(idx);
        syncGrid();
    }

    // ===== 右键片段选择菜单 =====
    private void openPicker(int cx, int cy) {
        pickerOpen = true;
        pickerCellX = cx;
        pickerCellY = cy;
        // 菜单：2 列 × PICKER_ROWS 行，每项 88×18，贴着鼠标弹出并夹在屏幕内
        int w = 2 * 88 + 6, h = PICKER_ROWS * 18 + 6;
        pickerX = Math.max(2, Math.min(this.width - w - 2, (int) (this.width / 2d)));
        pickerY = Math.max(2, Math.min(this.height - h - 2, (int) (this.height / 2d) - h / 2));
    }

    /** 点选菜单项：选中片段并铺到右键的格子上，按住可拖动连画 */
    private boolean pickEntry(double mx, double my) {
        for (int i = 0; i < PIECE_ORDER.length; i++) {
            int col = i % 2, row = i / 2;
            int ex = pickerX + 3 + col * 88, ey = pickerY + 3 + row * 18;
            if (mx >= ex && mx < ex + 88 && my >= ey && my < ey + 18) {
                selectedPiece = PIECE_ORDER[i];
                pickerOpen = false;
                if (pickerCellX >= 0 && paintSelected(pickerCellX, pickerCellY, true)) {
                    painting = true;
                    lastPaintX = pickerCellX;
                    lastPaintY = pickerCellY;
                    syncGrid();
                }
                return true;
            }
        }
        return false;
    }

    // ===== 输入 =====

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // 片段选择菜单优先
        if (pickerOpen) {
            if (!pickEntry(mx, my)) pickerOpen = false;
            return true;
        }

        int gx = (int) mx - leftPos, gy = (int) my - topPos;

        // 画布
        if (gx >= CANVAS_X && gx < CANVAS_X + GRID_W * CELL
                && gy >= CANVAS_Y && gy < CANVAS_Y + GRID_H * CELL) {
            handleCanvasClick((gx - CANVAS_X) / CELL, (gy - CANVAS_Y) / CELL, button);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    /** 按住拖动：沿轨迹连续铺设当前画笔（右键菜单选完直接拖） */
    @Override
    public boolean mouseDragged(double mx, double my, int button, double dragX, double dragY) {
        if (painting) {
            int gx = (int) mx - leftPos, gy = (int) my - topPos;
            if (gx >= CANVAS_X && gx < CANVAS_X + GRID_W * CELL
                    && gy >= CANVAS_Y && gy < CANVAS_Y + GRID_H * CELL) {
                int cx = (gx - CANVAS_X) / CELL, cy = (gy - CANVAS_Y) / CELL;
                if ((cx != lastPaintX || cy != lastPaintY) && paintSelected(cx, cy, false)) {
                    lastPaintX = cx;
                    lastPaintY = cy;
                }
            }
            return true;
        }
        return super.mouseDragged(mx, my, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (painting) {
            painting = false;
            syncGrid();
        }
        return super.mouseReleased(mx, my, button);
    }

    /** 悬停效果片段按 R：顺时针旋转进参面（PSI 式自定义方向） */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_R && !pickerOpen) {
            int[] cell = hoverCell(lastMouseX, lastMouseY);
            if (cell != null) {
                int idx = pieceIndexAt(cell[0], cell[1]);
                if (idx >= 0) {
                    SpellGraph.Piece p = local.pieces.get(idx);
                    if (SpellGraph.isEffect(p.id) && SpellGraph.paramTypeOf(p.id) != null) {
                        p.face = (p.effectiveFace() + 1) % 4;
                        status = "进参面 → " + SpellGraph.faceName(p.face) + "面";
                        syncGrid();
                        return true;
                    }
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ===== 绘制 =====

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        renderCanvasTooltip(g, mouseX, mouseY);
        if (pickerOpen) renderPicker(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        // 近黑面板 + 细边框
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, COL_PANEL);
        g.renderOutline(leftPos, topPos, imageWidth, imageHeight, COL_BORDER);

        // 画布：格子略亮、格线近黑（PSI 质感）
        int cw = GRID_W * CELL, ch = GRID_H * CELL;
        g.fill(leftPos + CANVAS_X, topPos + CANVAS_Y, leftPos + CANVAS_X + cw, topPos + CANVAS_Y + ch, COL_CELL);
        for (int c = 0; c <= GRID_W; c++)
            g.fill(leftPos + CANVAS_X + c * CELL, topPos + CANVAS_Y,
                    leftPos + CANVAS_X + c * CELL + 1, topPos + CANVAS_Y + ch, COL_GRID);
        for (int r = 0; r <= GRID_H; r++)
            g.fill(leftPos + CANVAS_X, topPos + CANVAS_Y + r * CELL,
                    leftPos + CANVAS_X + cw, topPos + CANVAS_Y + r * CELL + 1, COL_GRID);

        // 参数连线（效果吃掉的参数片段，橙线）
        for (SpellGraph.Compiled c : local.compile()) {
            if (c.param == null) continue;
            drawLine(g, cellCenterX(c.param.x), cellCenterY(c.param.y),
                    cellCenterX(c.effect.x), cellCenterY(c.effect.y), COL_PARAM);
        }

        // 画布上的片段
        for (SpellGraph.Piece p : local.pieces) {
            Item item = PIECE_ITEMS.get(p.id);
            if (item == null) continue;
            g.renderItem(new ItemStack(item),
                    leftPos + CANVAS_X + p.x * CELL + 2, topPos + CANVAS_Y + p.y * CELL + 2);
        }

        // 取景框光标：悬停画布格（红）
        int[] hover = hoverCell(mouseX, mouseY);
        if (hover != null) {
            drawCorners(g, leftPos + CANVAS_X + hover[0] * CELL, topPos + CANVAS_Y + hover[1] * CELL, CELL, COL_HOVER);
        }

        // 底部状态：一行术式描述 + 一行耗能与校验
        String desc = local.pieces.isEmpty() ? "空画布：右键选片段，参数贴进参面，R键旋转方向" : local.describe();
        g.drawString(font, "术式：" + fit(desc, 236), leftPos + 8, topPos + 256, COL_DIM, false);

        int cost = local.pieces.isEmpty() ? 0 : local.totalCost();
        String err = local.validate();
        String state = err == null ? "✓ 可编译" : "✗ " + err;
        int stateCol = err == null ? COL_OK : COL_ERR;
        g.drawString(font, "耗能 " + cost, leftPos + 8, topPos + 270, COL_DIM, false);
        g.drawString(font, fit(status != null ? status : state, 190), leftPos + 56, topPos + 270,
                status != null ? COL_SEL : stateCol, false);
    }

    private void renderPicker(GuiGraphics g, int mouseX, int mouseY) {
        int w = 2 * 88 + 6, h = PICKER_ROWS * 18 + 6;
        g.fill(pickerX, pickerY, pickerX + w, pickerY + h, COL_PANEL);
        g.renderOutline(pickerX, pickerY, w, h, COL_BORDER);
        for (int i = 0; i < PIECE_ORDER.length; i++) {
            int col = i % 2, row = i / 2;
            int ex = pickerX + 3 + col * 88, ey = pickerY + 3 + row * 18;
            boolean hovered = mouseX >= ex && mouseX < ex + 88 && mouseY >= ey && mouseY < ey + 18;
            if (hovered) g.fill(ex, ey, ex + 88, ey + 18, 0xFF2A2A32);
            Item item = PIECE_ITEMS.get(PIECE_ORDER[i]);
            if (item != null) g.renderItem(new ItemStack(item), ex + 1, ey + 1);
            g.drawString(font, SpellGraph.pieceName(PIECE_ORDER[i]), ex + 20, ey + 5,
                    hovered ? COL_TEXT : COL_DIM, false);
        }
    }

    /** PSI 风格取景框：四角短括号 */
    private void drawCorners(GuiGraphics g, int x, int y, int size, int color) {
        int t = 1, len = 5;
        // 左上
        g.fill(x, y, x + len, y + t, color);
        g.fill(x, y, x + t, y + len, color);
        // 右上
        g.fill(x + size - len, y, x + size, y + t, color);
        g.fill(x + size - t, y, x + size, y + len, color);
        // 左下
        g.fill(x, y + size - t, x + len, y + size, color);
        g.fill(x, y + size - len, x + t, y + size, color);
        // 右下
        g.fill(x + size - len, y + size - t, x + size, y + size, color);
        g.fill(x + size - t, y + size - len, x + size, y + size, color);
    }

    private int cellCenterX(int cx) { return leftPos + CANVAS_X + cx * CELL + CELL / 2; }

    private int cellCenterY(int cy) { return topPos + CANVAS_Y + cy * CELL + CELL / 2; }

    private void drawLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) steps = 1;
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / steps;
            int y = y1 + (y2 - y1) * i / steps;
            g.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    private int[] hoverCell(double mouseX, double mouseY) {
        int gx = (int) mouseX - leftPos - CANVAS_X, gy = (int) mouseY - topPos - CANVAS_Y;
        if (gx < 0 || gy < 0 || gx >= GRID_W * CELL || gy >= GRID_H * CELL) return null;
        return new int[]{gx / CELL, gy / CELL};
    }

    private void renderCanvasTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (pickerOpen) return;
        int[] cell = hoverCell(mouseX, mouseY);
        if (cell == null) return;
        int idx = pieceIndexAt(cell[0], cell[1]);
        if (idx < 0) return;
        SpellGraph.Piece p = local.pieces.get(idx);
        String hint;
        if (SpellGraph.isEffect(p.id)) {
            String t = SpellGraph.paramTypeOf(p.id);
            hint = t == null ? "无参数 · 右键删除"
                    : "参数从" + SpellGraph.faceName(p.effectiveFace()) + "面输入 · R旋转 · 右键删除";
        } else if (SpellGraph.isParamPiece(p.id)) {
            hint = "贴在效果的进参面上 · 右键删除";
        } else {
            hint = "紧挨效果 · 右键删除";
        }
        g.renderTooltip(font, Component.literal(SpellGraph.pieceName(p.id) + "（" + hint + "）"), mouseX, mouseY);
    }

    /** 截断超长文本以适应宽度 */
    private String fit(String s, int w) {
        if (font.width(s) <= w) return s;
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() > 1 && font.width(sb.toString() + "…") > w) sb.deleteCharAt(sb.length() - 1);
        return sb + "…";
    }
}
