package sk.donuthelper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class DonutScreen extends Screen {
    private static final double GOAL = 1_000_000_000d;
    private static final int W = 320, H = 190;
    private int tab = 0; // 0 = donors, 1 = money
    private int left, top;

    public DonutScreen() { super(Text.literal("DonutSMP Helper")); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("Top donors"), b -> tab = 0)
                .dimensions(left + 8, top + 30, 80, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("My money"), b -> tab = 1)
                .dimensions(left + 8, top + 56, 80, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.fill(left, top, left + W, top + H, 0xE0101018);
        ctx.fill(left + 94, top + 24, left + 95, top + H - 8, 0xFF555566);
        ctx.drawText(textRenderer, Text.literal("DonutSMP Helper"), left + 8, top + 8, 0xFFFFC45A, true);
        ctx.drawText(textRenderer, Text.literal("[Right Shift] close"), left + W - 100, top + 8, 0xFF888888, false);
        // buttons are drawn by super.render before the panel; redraw them on top
        for (var child : children()) {
            if (child instanceof ButtonWidget bw) bw.render(ctx, mx, my, delta);
        }
        int cx = left + 104, cy = top + 30;
        if (tab == 0) drawDonors(ctx, cx, cy); else drawMoney(ctx, cx, cy);
    }

    private void drawDonors(DrawContext ctx, int x, int y) {
        ctx.drawText(textRenderer, Text.literal("Biggest donors"), x, y, 0xFFFFFFFF, true);
        List<Config.Donor> list = Config.donors;
        int row = y + 16;
        if (list.isEmpty()) {
            ctx.drawText(textRenderer, Text.literal("No data. Edit config/donuthelper.json"), x, row, 0xFFAAAAAA, false);
        }
        int i = 1;
        for (Config.Donor d : list) {
            if (row > top + H - 16) break;
            ctx.drawText(textRenderer, Text.literal(i + ". " + d.name()), x, row, 0xFFE0E0E0, false);
            ctx.drawText(textRenderer, Text.literal(d.amount()), x + 140, row, 0xFF7CFC7C, false);
            row += 12; i++;
        }
        if (!Config.status.isEmpty())
            ctx.drawText(textRenderer, Text.literal(Config.status), x, top + H - 14, 0xFFFF6666, false);
    }

    private void drawMoney(DrawContext ctx, int x, int y) {
        ctx.drawText(textRenderer, Text.literal("Money progress"), x, y, 0xFFFFFFFF, true);
        double money = MoneyReader.read();
        int bx = x, by = y + 40, bw = 200, bh = 14;
        ctx.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF888888);
        ctx.fill(bx, by, bx + bw, by + bh, 0xFF202020);
        if (money < 0) {
            ctx.drawText(textRenderer, Text.literal("Money not detected on the scoreboard."), x, y + 16, 0xFFFF8888, false);
            ctx.drawText(textRenderer, Text.literal("Join DonutSMP so the sidebar is visible."), x, y + 28, 0xFFAAAAAA, false);
        } else {
            double frac = Math.max(0, Math.min(1, money / GOAL));
            ctx.fill(bx, by, bx + (int) (bw * frac), by + bh, 0xFF3FBF3F);
            ctx.drawText(textRenderer, Text.literal("$" + Money.fmt(money) + " / $1B  (" + String.format("%.3f", frac * 100) + "%)"),
                    x, y + 16, 0xFF7CFC7C, false);
        }
        ctx.drawText(textRenderer, Text.literal("0"), bx, by + bh + 4, 0xFFAAAAAA, false);
        ctx.drawText(textRenderer, Text.literal("1B"), bx + bw - textRenderer.getWidth("1B"), by + bh + 4, 0xFFAAAAAA, false);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
