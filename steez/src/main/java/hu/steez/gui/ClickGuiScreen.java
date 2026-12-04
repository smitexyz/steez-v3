package hu.steez.gui;

import hu.steez.Config;
import hu.steez.module.Category;
import hu.steez.module.ModuleManager;
import hu.steez.module.Setting;
import hu.steez.module.SteezModule;
import hu.steez.util.R;
import hu.steez.util.Skins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Steez ClickGUI (modern). A bemenetet (kattintás, húzás, görgetés) GLFW-ből pollozzuk a render-ben,
 * így nem függ a Minecraft verziónként változó egér-eseményektől.
 */
public class ClickGuiScreen extends Screen {
    private static final int SIDE = 104, SETP = 136, HEAD = 34, CARD_H = 36, GAP = 6;
    private static final int[] TAB_DOTS = {0xFF8B5CF6, 0xFFF59E0B, 0xFF10B981, 0xFF3B82F6, 0xFFEC4899};

    private final long openAt = System.currentTimeMillis();
    private int tab = 0;
    private SteezModule sel;
    private double scroll = 0;
    private boolean editor = false;
    private boolean first = true, prevDown, prevRs;
    private Setting slider;
    private SteezModule drag;
    private int dox, doy;
    private List<String> customFiles = Skins.customFiles();
    private String status = "";
    private int charContentH = 0;

    public ClickGuiScreen() {
        super(Text.literal("Steez Client"));
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void toggleSwitch(DrawContext c, int x, int y, float anim) {
        int track = R.mix(0xFF2B2B3A, R.accent(), anim);
        R.round(c, x, y, 24, 12, track);
        int kx = x + 2 + (int) (12 * anim);
        R.round(c, kx, y + 2, 8, 8, 0xFFFFFFFF);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        long hnd = mc.getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(hnd, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rs = GLFW.glfwGetKey(hnd, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (first) { prevDown = down; prevRs = rs; first = false; }
        boolean click = down && !prevDown;
        boolean release = !down && prevDown;
        if (rs && !prevRs) { Config.save(); mc.setScreen(null); return; }
        prevDown = down; prevRs = rs;

        if (GLFW.glfwGetKey(hnd, GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS) scroll -= 4;
        if (GLFW.glfwGetKey(hnd, GLFW.GLFW_KEY_DOWN) == GLFW.GLFW_PRESS) scroll += 4;

        if (editor) { renderEditor(c, mx, my, sw, sh, down, click, release); return; }

        float t = Math.min(1f, (System.currentTimeMillis() - openAt) / 260f);
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        int slide = (int) ((1f - ease) * 16);
        c.fill(0, 0, sw, sh, R.alpha(0x000000, (int) (0x99 * ease)));

        int W = Math.min(620, sw - 16), H = Math.min(350, sh - 16);
        int wx = (sw - W) / 2, wy = (sh - H) / 2 + slide;
        int acc = R.accent();

        // ---- ablak
        R.round(c, wx - 2, wy - 2, W + 4, H + 4, R.alpha(acc, 0x55));
        R.round(c, wx, wy, W, H, 0xFF0E0E16);

        // ---- fejléc
        R.round(c, wx, wy, W, HEAD, 0xFF16162A);
        c.fill(wx + 6, wy + HEAD - 1, wx + W - 6, wy + HEAD, R.alpha(acc, 0x77));
        R.logo(c, wx + 12, wy + 12);
        R.text(c, "STEEZ", wx + 12 + R.LOGO_W + 6, wy + 7, acc);
        R.text(c, "CLIENT", wx + 12 + R.LOGO_W + 6 + R.w("STEEZ "), wy + 7, 0xFFFFFFFF);
        int total = ModuleManager.ALL.size(), enabled = 0;
        for (SteezModule m : ModuleManager.ALL) if (m.enabled) enabled++;
        R.text(c, total + " modules  -  " + enabled + " enabled  -  v0.3", wx + 12 + R.LOGO_W + 6, wy + 19, 0xFF7C7C94);
        int sx = wx + W - 12 - R.ACCENTS.length * 14;
        for (int i = 0; i < R.ACCENTS.length; i++) {
            int bx = sx + i * 14, by = wy + 12;
            R.round(c, bx, by, 10, 10, R.ACCENTS[i]);
            if (i == Math.floorMod(Config.accent, R.ACCENTS.length)) R.roundOutline(c, bx - 2, by - 2, 14, 14, 0xFFFFFFFF);
            if (click && in(mx, my, bx, by, 10, 10)) { Config.accent = i; Config.save(); }
        }

        // ---- oldalsáv
        R.round(c, wx + 4, wy + HEAD + 4, SIDE - 4, H - HEAD - 8, 0xFF0B0B12);
        Category[] cats = Category.values();
        int tabCount = cats.length + 1;
        for (int i = 0; i < tabCount; i++) {
            int ty = wy + HEAD + 12 + i * 26;
            boolean hov = in(mx, my, wx + 8, ty, SIDE - 12, 22);
            boolean act = i == tab;
            if (act) {
                R.round(c, wx + 8, ty, SIDE - 12, 22, R.alpha(acc, 0x30));
                R.round(c, wx + 8, ty + 4, 3, 14, acc);
            } else if (hov) {
                R.round(c, wx + 8, ty, SIDE - 12, 22, 0xFF161622);
            }
            R.round(c, wx + 17, ty + 8, 6, 6, TAB_DOTS[i % TAB_DOTS.length]);
            String label = i < cats.length ? cats[i].label : "Characters";
            R.text(c, label, wx + 29, ty + 7, act ? 0xFFFFFFFF : 0xFF9A9AB0);
            if (i < cats.length) {
                String cnt = String.valueOf(ModuleManager.of(cats[i]).size());
                R.text(c, cnt, wx + SIDE - 12 - R.w(cnt), ty + 7, 0xFF5E5E75);
            }
            if (click && hov && i != tab) { tab = i; scroll = 0; sel = null; status = ""; if (i == cats.length) customFiles = Skins.customFiles(); }
        }
        int ey = wy + H - 32;
        boolean eh = in(mx, my, wx + 10, ey, SIDE - 16, 22);
        R.round(c, wx + 10, ey, SIDE - 16, 22, eh ? R.alpha(acc, 0x66) : R.alpha(acc, 0x30));
        R.roundOutline(c, wx + 10, ey, SIDE - 16, 22, R.alpha(acc, 0xCC));
        String eb = "HUD Editor";
        R.text(c, eb, wx + 10 + (SIDE - 16 - R.w(eb)) / 2, ey + 7, 0xFFFFFFFF);
        if (click && eh) { editor = true; return; }

        boolean chars = tab == cats.length;
        if (chars) {
            renderCharacters(c, mc, mx, my, wx + SIDE + 4, wy + HEAD + 10, W - SIDE - 12, H - HEAD - 18, click);
            return;
        }

        // ---- modulkártyák
        List<SteezModule> mods = ModuleManager.of(cats[tab]);
        if (sel == null || sel.cat != cats[tab]) sel = mods.isEmpty() ? null : mods.get(0);

        int gx = wx + SIDE + 6, gy = wy + HEAD + 10;
        int gw = W - SIDE - SETP - 14, gh = H - HEAD - 18;
        int cols = Math.max(1, (gw + GAP) / (150 + GAP));
        int cw = (gw - (cols - 1) * GAP) / cols;
        int rows = (mods.size() + cols - 1) / cols;
        int contentH = rows * (CARD_H + GAP);
        double maxScroll = Math.max(0, contentH - gh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        c.enableScissor(gx - 2, gy, gx + gw + 2, gy + gh);
        for (int i = 0; i < mods.size(); i++) {
            SteezModule m = mods.get(i);
            int col = i % cols, row = i / cols;
            int x = gx + col * (cw + GAP);
            int y = gy + row * (CARD_H + GAP) - (int) scroll;
            m.anim += ((m.enabled ? 1f : 0f) - m.anim) * 0.3f;
            if (y + CARD_H < gy || y > gy + gh) continue;

            boolean visible = my >= gy && my < gy + gh;
            boolean hov = visible && in(mx, my, x, y, cw, CARD_H);
            boolean isSel = m == sel;
            R.round(c, x, y, cw, CARD_H, hov ? 0xFF1F1F2E : 0xFF171722);
            if (m.anim > 0.02f) R.round(c, x, y, cw, CARD_H, R.alpha(acc, (int) (0x1C * m.anim)));
            if (isSel) R.roundOutline(c, x, y, cw, CARD_H, R.alpha(acc, 0xDD));
            if (m.enabled) R.round(c, x + 3, y + 8, 3, CARD_H - 16, acc);
            R.text(c, R.fit(m.name, cw - 56), x + 12, y + 8, m.enabled ? 0xFFFFFFFF : 0xFFB0B0C4);
            R.text(c, R.fit(m.desc, cw - 20), x + 12, y + 22, 0xFF6B6B82);
            int tx = x + cw - 32, ty = y + 6;
            toggleSwitch(c, tx, ty, m.anim);
            if (click && hov) {
                if (in(mx, my, tx - 4, ty - 4, 32, 20)) { m.toggle(); Config.save(); }
                else sel = m;
            }
        }
        c.disableScissor();
        if (maxScroll > 0) {
            int bh = Math.max(16, (int) (gh * (gh / (double) contentH)));
            int by = gy + (int) ((gh - bh) * (scroll / maxScroll));
            R.round(c, gx + gw + 2, by, 3, bh, R.alpha(acc, 0xAA));
        }

        // ---- beállítások
        int px = wx + W - SETP;
        R.round(c, px, wy + HEAD + 4, SETP - 4, H - HEAD - 8, 0xFF0B0B12);
        if (sel != null) renderSettings(c, mx, my, px, wy + HEAD + 4, SETP - 4, H - HEAD - 8, click, down);
        if (release) { if (slider != null) Config.save(); slider = null; }
    }

    private void renderSettings(DrawContext c, int mx, int my, int px, int py, int pw, int ph, boolean click, boolean down) {
        int acc = R.accent();
        int x = px + 10, w = pw - 20;
        int y = py + 10;
        R.text(c, "SETTINGS", x, y, 0xFF5E5E75);
        y += 13;
        R.text(c, R.fit(sel.name, w), x, y, acc);
        y += 15;

        R.text(c, "Enabled", x, y, 0xFFE0E0F0);
        toggleSwitch(c, x + w - 24, y - 2, sel.anim);
        if (click && in(mx, my, x, y - 4, w, 16)) { sel.toggle(); Config.save(); }
        y += 20;

        for (Setting s : sel.settings) {
            if (s.isBool) {
                R.text(c, R.fit(s.name, w - 30), x, y, 0xFFE0E0F0);
                toggleSwitch(c, x + w - 24, y - 2, s.b ? 1f : 0f);
                if (click && in(mx, my, x, y - 4, w, 16)) { s.b = !s.b; Config.save(); }
                y += 20;
            } else {
                R.text(c, R.fit(s.name, w - 32), x, y, 0xFFE0E0F0);
                String val = s.display();
                R.text(c, val, x + w - R.w(val), y, acc);
                y += 13;
                R.round(c, x, y, w, 5, 0xFF2B2B3A);
                int fw = Math.max(4, (int) (w * s.fraction()));
                R.round(c, x, y, fw, 5, acc);
                R.round(c, Math.min(x + w - 6, x + fw - 3), y - 2, 6, 9, 0xFFFFFFFF);
                if (click && in(mx, my, x - 3, y - 6, w + 6, 16)) slider = s;
                if (down && slider == s) s.setFromFraction((mx - x) / (double) w);
                y += 18;
            }
        }
        if (sel.settings.isEmpty()) R.text(c, "No extra settings.", x, y, 0xFF6B6B82);
        if (sel.draggable) {
            R.text(c, "Move it in the", x, py + ph - 28, 0xFF6B6B82);
            R.text(c, "HUD Editor.", x, py + ph - 17, 0xFF6B6B82);
        }
    }

    // ------------------------------------------------------------------ Characters
    private void renderCharacters(DrawContext c, MinecraftClient mc, int mx, int my, int gx, int gy, int gw, int gh, boolean click) {
        int acc = R.accent();

        // 3D előnézet (a saját játékos modellje a kiválasztott skinnel)
        int pw = 122;
        R.round(c, gx, gy, pw, gh, 0xFF12121C);
        R.roundOutline(c, gx, gy, pw, gh, R.alpha(acc, 0x88));
        if (mc.player != null) {
            int size = Math.max(20, (int) ((gh - 52) * 0.40));
            InventoryScreen.drawEntity(c, gx + 6, gy + 8, gx + pw - 6, gy + gh - 36, size, 0.0625F, (float) mx, (float) my, mc.player);
        }
        String cur = Skins.label();
        R.text(c, R.fit(cur, pw - 12), gx + (pw - Math.min(R.w(cur), pw - 12)) / 2, gy + gh - 28, 0xFFFFFFFF);
        String hint = ModuleManager.skinChanger != null && ModuleManager.skinChanger.enabled ? "3D preview" : "Skin Changer OFF";
        R.text(c, hint, gx + (pw - R.w(hint)) / 2, gy + gh - 16, ModuleManager.skinChanger != null && ModuleManager.skinChanger.enabled ? 0xFF6B6B82 : 0xFFEF4444);
        if (click && in(mx, my, gx, gy + gh - 18, pw, 18) && ModuleManager.skinChanger != null) {
            ModuleManager.skinChanger.toggle(); Config.save();
        }

        int rx = gx + pw + 10, rw = gw - pw - 10;
        int viewY = gy, viewH = gh;
        double maxScroll = Math.max(0, charContentH - viewH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        int y = gy - (int) scroll;
        boolean vis = my >= viewY && my < viewY + viewH;

        c.enableScissor(rx - 2, viewY, rx + rw + 2, viewY + viewH);
        R.text(c, "CHARACTERS", rx, y, 0xFF5E5E75);
        y += 14;

        int cardW = 82, cardH = 82;
        int cols = Math.max(1, (rw + GAP) / (cardW + GAP));
        for (int i = 0; i < Skins.NAMES.length; i++) {
            int cx = rx + (i % cols) * (cardW + GAP);
            int cy = y + (i / cols) * (cardH + GAP);
            boolean hov = vis && in(mx, my, cx, cy, cardW, cardH);
            boolean active = Skins.idx() == i;
            int[] pal = Skins.PALETTE[i];
            R.round(c, cx, cy, cardW, cardH, hov ? 0xFF1F1F2E : 0xFF171722);
            R.round(c, cx, cy, cardW, 4, pal[3]);
            // mini karakter
            int fx = cx + cardW / 2;
            R.rect(c, fx - 7, cy + 12, 14, 14, pal[0]);
            R.rect(c, fx - 7, cy + 12, 14, 4, pal[3]);
            R.rect(c, fx - 5, cy + 19, 3, 2, 0xFF111118);
            R.rect(c, fx + 2, cy + 19, 3, 2, 0xFF111118);
            R.rect(c, fx - 9, cy + 27, 18, 18, pal[1]);
            R.rect(c, fx - 13, cy + 27, 4, 16, pal[1]);
            R.rect(c, fx + 9, cy + 27, 4, 16, pal[1]);
            R.rect(c, fx - 13, cy + 41, 4, 3, pal[3]);
            R.rect(c, fx + 9, cy + 41, 4, 3, pal[3]);
            R.rect(c, fx - 9, cy + 45, 8, 14, pal[2]);
            R.rect(c, fx + 1, cy + 45, 8, 14, pal[2]);
            R.text(c, Skins.NAMES[i], cx + (cardW - R.w(Skins.NAMES[i])) / 2, cy + cardH - 17, 0xFFFFFFFF);
            if (active) {
                R.roundOutline(c, cx, cy, cardW, cardH, acc);
                R.text(c, "ACTIVE", cx + cardW - R.w("ACTIVE") - 4, cy + 7, acc);
            }
            if (click && hov) {
                Skins.selectPreset(i);
                if (ModuleManager.skinChanger != null && !ModuleManager.skinChanger.enabled) ModuleManager.skinChanger.setEnabled(true, false);
                Config.save();
            }
        }
        y += ((Skins.NAMES.length + cols - 1) / cols) * (cardH + GAP) + 4;

        boolean none = !Skins.active();
        boolean nh = vis && in(mx, my, rx, y, rw, 20);
        R.round(c, rx, y, rw, 20, none ? R.alpha(acc, 0x40) : (nh ? 0xFF1F1F2E : 0xFF171722));
        if (none) R.roundOutline(c, rx, y, rw, 20, acc);
        R.text(c, "Use my own Minecraft skin" + (none ? "  (active)" : ""), rx + 8, y + 6, 0xFFFFFFFF);
        if (click && nh) { Skins.selectNone(); Config.save(); }
        y += 30;

        R.text(c, "CUSTOM SKINS", rx, y, 0xFF5E5E75);
        boolean rh = vis && in(mx, my, rx + rw - 52, y - 4, 52, 14);
        R.round(c, rx + rw - 52, y - 4, 52, 14, rh ? R.alpha(acc, 0x66) : R.alpha(acc, 0x30));
        R.text(c, "Reload", rx + rw - 52 + (52 - R.w("Reload")) / 2, y - 1, 0xFFFFFFFF);
        if (click && rh) { customFiles = Skins.customFiles(); status = customFiles.size() + " skin(s) found"; }
        y += 16;

        if (customFiles.isEmpty()) {
            R.text(c, "Drop 64x64 PNG skins into:", rx, y, 0xFF9A9AB0); y += 11;
            R.text(c, R.fit(".minecraft/config/steezclient/skins", rw), rx, y, acc); y += 11;
            R.text(c, "then press Reload.", rx, y, 0xFF9A9AB0); y += 14;
        } else {
            for (String f : customFiles) {
                boolean act = Skins.selection.equals("custom:" + f);
                boolean fh = vis && in(mx, my, rx, y, rw, 18);
                R.round(c, rx, y, rw, 18, act ? R.alpha(acc, 0x40) : (fh ? 0xFF1F1F2E : 0xFF171722));
                if (act) R.roundOutline(c, rx, y, rw, 18, acc);
                R.text(c, R.fit(f, rw - 16), rx + 8, y + 5, 0xFFFFFFFF);
                if (click && fh) {
                    if (Skins.selectCustom(f)) {
                        status = "Loaded " + f;
                        if (ModuleManager.skinChanger != null && !ModuleManager.skinChanger.enabled) ModuleManager.skinChanger.setEnabled(true, false);
                        Config.save();
                    } else status = "Could not load: needs a 64x64 PNG";
                }
                y += 21;
            }
        }
        if (!status.isEmpty()) { R.text(c, R.fit(status, rw), rx, y, 0xFFFACC15); y += 12; }
        R.text(c, "Skins are client-side: only you see them.", rx, y + 2, 0xFF5E5E75);
        y += 18;
        c.disableScissor();
        charContentH = (int) (y - (gy - (int) scroll));
    }

    // ------------------------------------------------------------------ HUD Editor
    private void renderEditor(DrawContext c, int mx, int my, int sw, int sh, boolean down, boolean click, boolean release) {
        int acc = R.accent();
        c.fill(0, 0, sw, sh, 0x66000000);
        String title = "HUD EDITOR - drag the elements";
        R.text(c, title, (sw - R.w(title)) / 2, 8, 0xFFFFFFFF);

        int bw = 70, bh = 16, by = 22;
        int dx = sw / 2 - bw - 4, rx = sw / 2 + 4;
        boolean dh = in(mx, my, dx, by, bw, bh), rh = in(mx, my, rx, by, bw, bh);
        R.round(c, dx, by, bw, bh, dh ? R.alpha(acc, 0xAA) : R.alpha(acc, 0x66));
        R.text(c, "Done", dx + (bw - R.w("Done")) / 2, by + 4, 0xFFFFFFFF);
        R.round(c, rx, by, bw, bh, rh ? 0xAA444455 : 0x66444455);
        R.text(c, "Reset", rx + (bw - R.w("Reset")) / 2, by + 4, 0xFFFFFFFF);
        if (click && dh) { editor = false; Config.save(); return; }
        if (click && rh) {
            for (SteezModule m : ModuleManager.ALL) if (m.draggable) { m.x = -1; m.y = -1; }
            R.resetLayout();
        }

        if (click && drag == null && !dh && !rh) {
            for (int i = ModuleManager.ALL.size() - 1; i >= 0; i--) {
                SteezModule m = ModuleManager.ALL.get(i);
                if (m.enabled && m.draggable && m.w > 0 && in(mx, my, m.x, m.y, m.w, m.h)) {
                    drag = m; dox = mx - m.x; doy = my - m.y;
                    break;
                }
            }
        }
        if (drag != null) {
            if (down) {
                drag.x = Math.max(0, Math.min(sw - drag.w, mx - dox));
                drag.y = Math.max(0, Math.min(sh - drag.h, my - doy));
            }
            if (release || !down) { drag = null; Config.save(); }
        }
        for (SteezModule m : ModuleManager.ALL) {
            if (!m.enabled || !m.draggable || m.w <= 0) continue;
            boolean hot = m == drag || in(mx, my, m.x, m.y, m.w, m.h);
            R.roundOutline(c, m.x - 2, m.y - 2, m.w + 4, m.h + 4, hot ? 0xFFFFFFFF : R.alpha(acc, 0xCC));
        }
    }

    /** Görgetés: ha a verzió ezt a szignatúrát hívja, működik; a fel/le nyilak mindig görgetnek. */
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= verticalAmount * 24;
        return true;
    }
}
