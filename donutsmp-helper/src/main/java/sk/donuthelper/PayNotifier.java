package sk.donuthelper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

import java.util.*;
import java.util.regex.*;

/** Top-right payment notifications. <1M: simple card, >=1M: dense particle show, >=1B: full-screen extravaganza. */
public class PayNotifier {
    private static final double MILLION = 1e6, BILLION = 1e9;
    private static final int STRIDE = 6; // angle, speed, size, hue, delay, originX
    private static final List<Toast> TOASTS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static Pattern pattern;

    private static class Toast {
        String name; double amount; long start; int tier; long life; float[] p;
    }

    public static void compile() {
        try { pattern = Pattern.compile(Config.payRegex); }
        catch (PatternSyntaxException e) { pattern = null; Config.status = "Bad payRegex in config"; }
    }

    public static void handle(String raw) {
        if (pattern == null) return;
        String s = raw.replaceAll("§.", "");
        Matcher m = pattern.matcher(s);
        if (m.find()) {
            try { push(m.group(1), Money.parse(m.group(2), m.group(3))); }
            catch (Exception ignored) {}
        }
    }

    public static void push(String name, double amount) {
        Toast t = new Toast();
        t.name = name; t.amount = amount; t.start = System.currentTimeMillis();
        t.tier = amount >= BILLION ? 2 : amount >= MILLION ? 1 : 0;
        t.life = t.tier == 2 ? 10000 : t.tier == 1 ? 6500 : 4500;
        int n = t.tier == 2 ? 260 : t.tier == 1 ? 70 : 0;
        t.p = new float[n * STRIDE];
        for (int i = 0; i < n; i++) {
            int o = i * STRIDE;
            t.p[o] = RNG.nextFloat() * MathHelper.TAU;
            t.p[o + 1] = 50 + RNG.nextFloat() * (t.tier == 2 ? 230 : 160);
            t.p[o + 2] = 1 + RNG.nextInt(t.tier == 2 ? 4 : 3);
            t.p[o + 3] = RNG.nextFloat();
            t.p[o + 4] = t.tier == 2 ? RNG.nextFloat() * 5f : RNG.nextFloat() * 0.3f;
            t.p[o + 5] = t.tier == 2 ? 0.1f + RNG.nextFloat() * 0.8f : -1f;
        }
        TOASTS.add(t);
        MinecraftClient mc = MinecraftClient.getInstance();
        var sm = mc.getSoundManager();
        if (t.tier == 0) sm.play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f));
        else {
            sm.play(PositionedSoundInstance.master(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f));
            sm.play(PositionedSoundInstance.master(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, t.tier == 2 ? 0.8f : 1.2f));
            if (t.tier == 2) sm.play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.6f));
        }
    }

    private static int rainbow(float h, float v) {
        return 0xFF000000 | MathHelper.hsvToRgb(h - (float) Math.floor(h), 0.75f, v);
    }

    private static void scaledText(DrawContext ctx, TextRenderer tr, String s, float x, float y, float sc, int color) {
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(sc, sc);
        ctx.drawText(tr, s, 0, 0, color, true);
        m.popMatrix();
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        if (TOASTS.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        TOASTS.removeIf(t -> now - t.start > t.life);

        float y = 6;
        for (Toast t : TOASTS) {
            long age = now - t.start;
            float sec = age / 1000f;
            int w = t.tier == 2 ? 210 : t.tier == 1 ? 180 : 150;
            int h = t.tier == 2 ? 50 : t.tier == 1 ? 40 : 30;

            // slide in / out
            float in = Math.min(1f, age / 350f);
            float out = Math.min(1f, (t.life - age) / 450f);
            float ease = 1f - (float) Math.pow(1f - Math.min(in, out), 3);
            float x = sw - (w + 6) * ease + (1f - ease) * 0;
            if (t.tier == 2 && sec < 2f) x += (float) Math.sin(now * 0.06) * 2f;
            if (t.tier == 1 && sec < 1f) x += (float) Math.sin(now * 0.05) * 1f;

            // fullscreen flash + big title for billions
            if (t.tier == 2) {
                if (sec < 0.8f) {
                    int a = (int) ((1f - sec / 0.8f) * 150);
                    ctx.fill(0, 0, sw, sh, (a << 24) | 0xFFE9A0);
                }
                if (sec < 4f) {
                    float fade = sec > 3.2f ? (4f - sec) / 0.8f : 1f;
                    float sc = 3f + (float) Math.sin(sec * 8) * 0.25f;
                    String title = "BILLION!!!";
                    int tw = (int) (tr.getWidth(title) * sc);
                    int col = ((int) (255 * fade) << 24) | (rainbow(sec * 1.5f, 1f) & 0xFFFFFF);
                    scaledText(ctx, tr, title, (sw - tw) / 2f, sh * 0.16f, sc, col);
                }
            }

            // glow + border + body
            int border = t.tier == 0 ? 0xFF55FF55
                    : t.tier == 1 ? rainbowGold(sec) : rainbow(sec * 1.2f, 1f);
            if (t.tier >= 1) {
                int pad = t.tier == 2 ? 5 : 3;
                int ga = (int) (60 + 40 * Math.sin(sec * 7));
                ctx.fill((int) x - pad, (int) y - pad, (int) x + w + pad, (int) y + h + pad,
                        (ga << 24) | (border & 0xFFFFFF));
            }
            ctx.fill((int) x - 2, (int) y - 2, (int) x + w + 2, (int) y + h + 2, border);
            ctx.fill((int) x, (int) y, (int) x + w, (int) y + h, 0xF0101018);

            String amt = "+$" + Money.fmt(t.amount);
            float sc = t.tier == 2 ? 2.0f : t.tier == 1 ? 1.5f : 1.0f;
            int amtColor = t.tier == 2 ? rainbow(sec * 2f, 1f) : t.tier == 1 ? 0xFFFFD34D : 0xFF7CFC7C;
            scaledText(ctx, tr, amt, x + 8, y + 6, sc, amtColor);
            ctx.drawText(tr, "from " + t.name, (int) x + 8, (int) (y + h - 12), 0xFFCCCCCC, false);
            if (t.tier >= 1) {
                String tag = t.tier == 2 ? "* BILLION *" : "* MILLION *";
                ctx.drawText(tr, tag, (int) x + w - tr.getWidth(tag) - 6, (int) y + h - 12,
                        t.tier == 2 ? rainbow(sec * 3f, 1f) : 0xFFFFD34D, true);
            }

            // particles
            if (t.tier >= 1) {
                float cx = x + w / 2f, cy = y + h / 2f;
                for (int i = 0; i < t.p.length; i += STRIDE) {
                    float pt = sec - t.p[i + 4];
                    float plife = t.tier == 2 ? 1.8f : 1.4f;
                    if (pt < 0 || pt > plife) continue;
                    float ox = t.p[i + 5] < 0 ? cx : t.p[i + 5] * sw;
                    float oy = t.p[i + 5] < 0 ? cy : sh * 0.35f;
                    float px = ox + (float) Math.cos(t.p[i]) * t.p[i + 1] * pt;
                    float py = oy + (float) Math.sin(t.p[i]) * t.p[i + 1] * pt + 90f * pt * pt;
                    int a = (int) (255 * (1f - pt / plife));
                    int sz = (int) t.p[i + 2];
                    int col = (a << 24) | (rainbow(t.p[i + 3], 1f) & 0xFFFFFF);
                    ctx.fill((int) px, (int) py, (int) px + sz, (int) py + sz, col);
                }
            }
            y += h + 8;
        }
    }

    private static int rainbowGold(float sec) {
        float k = 0.5f + 0.5f * (float) Math.sin(sec * 8);
        int g = 170 + (int) (85 * k);
        return 0xFF000000 | (255 << 16) | (g << 8) | 40;
    }
}
