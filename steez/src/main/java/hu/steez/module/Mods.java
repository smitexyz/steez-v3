package hu.steez.module;

import hu.steez.util.Input;
import hu.steez.util.Notifier;
import hu.steez.util.Spotify;
import hu.steez.util.R;
import hu.steez.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Egyedi kinézetű / viselkedésű modulok. */
public final class Mods {
    private Mods() {}

    // ---------------------------------------------------------------- Flag (csak kapcsoló)
    public static final class Flag extends SteezModule {
        public Flag(String name, String desc, Category cat) { super(name, desc, cat); }
    }

    // ---------------------------------------------------------------- Watermark
    public static final class Watermark extends SteezModule {
        public Watermark() {
            super("Watermark", "Steez logo, name and FPS in the corner.", Category.VISUAL);
            draggable = true; x = 4; y = 4;
            bool("Show FPS", true);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            String tail = getBool("Show FPS") ? "  |  " + mc.getCurrentFps() + " FPS" : "";
            String title = "STEEZ";
            String sub = " CLIENT";
            int w = 8 + R.LOGO_W + 4 + R.w(title) + R.w(sub) + R.w(tail) + 8;
            R.box(this, c, w, 16);
            R.logo(c, x + 6, y + 4);
            int tx = x + 6 + R.LOGO_W + 4;
            R.text(c, title, tx, y + 4, R.accent());
            R.text(c, sub, tx + R.w(title), y + 4, 0xFFFFFFFF);
            if (!tail.isEmpty()) R.text(c, tail, tx + R.w(title) + R.w(sub), y + 4, 0xFFB4B4C8);
        }
    }

    // ---------------------------------------------------------------- Module list
    public static final class ModuleList extends SteezModule {
        public ModuleList() {
            super("Module List", "List of enabled modules on the right.", Category.VISUAL);
            bool("Include HUD modules", false);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            List<SteezModule> on = new ArrayList<>();
            boolean hud = getBool("Include HUD modules");
            for (SteezModule m : ModuleManager.ALL) {
                if (!m.enabled || m == this) continue;
                if (!hud && m.draggable) continue;
                on.add(m);
            }
            on.sort((a, b) -> R.w(b.name) - R.w(a.name));
            int sw = c.getScaledWindowWidth();
            int y = 3;
            for (SteezModule m : on) {
                int w = R.w(m.name) + 10;
                c.fill(sw - w - 2, y, sw - 2, y + 11, 0x99101018);
                c.fill(sw - 2, y, sw, y + 11, R.accent());
                R.text(c, m.name, sw - w + 3, y + 2, 0xFFFFFFFF);
                y += 11;
            }
        }
    }

    // ---------------------------------------------------------------- Notifications
    public static final class Notifications extends SteezModule {
        public Notifications() { super("Notifications", "Pop-up when a module is toggled.", Category.VISUAL); }
        @Override public void render(DrawContext c, MinecraftClient mc) { Notifier.render(c, mc); }
    }

    // ---------------------------------------------------------------- Armor status
    public static final class Armor extends SteezModule {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

        public Armor() {
            super("Armor Status", "Armor icons with durability in percent.", Category.HUD);
            draggable = true;
            bool("Show percent", true);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            R.box(this, c, getBool("Show percent") ? 52 : 24, 4 * 18 + 2);
            for (int i = 0; i < 4; i++) {
                ItemStack st = mc.player.getEquippedStack(SLOTS[i]);
                int ry = y + 1 + i * 18;
                if (st.isEmpty()) continue;
                c.drawItem(st, x + 4, ry);
                if (getBool("Show percent") && st.isDamageable()) {
                    int pct = pct(st);
                    int col = pct > 50 ? 0xFF55FF55 : pct > 25 ? 0xFFFFFF55 : 0xFFFF5555;
                    R.text(c, pct + "%", x + 24, ry + 4, col);
                }
            }
        }

        public static int pct(ItemStack st) {
            int max = st.getMaxDamage();
            return max <= 0 ? 100 : Math.max(0, Math.round(100f * (max - st.getDamage()) / max));
        }

        public static int totalPct(MinecraftClient mc) {
            int cur = 0, max = 0;
            for (EquipmentSlot s : SLOTS) {
                ItemStack st = mc.player.getEquippedStack(s);
                if (st.isEmpty() || !st.isDamageable()) continue;
                max += st.getMaxDamage();
                cur += st.getMaxDamage() - st.getDamage();
            }
            return max == 0 ? 100 : Math.round(100f * cur / max);
        }
    }

    // ---------------------------------------------------------------- Keystrokes
    public static final class Keystrokes extends SteezModule {
        public Keystrokes() {
            super("Keystrokes", "WASD, space and mouse buttons with CPS.", Category.HUD);
            draggable = true;
        }

        private void key(DrawContext c, int kx, int ky, int kw, int kh, String label, boolean down) {
            c.fill(kx, ky, kx + kw, ky + kh, down ? R.alpha(R.accent(), 0xDD) : 0x99101018);
            R.outline(c, kx, ky, kw, kh, down ? 0xFFFFFFFF : 0x55FFFFFF);
            R.text(c, label, kx + (kw - R.w(label)) / 2, ky + (kh - 8) / 2, 0xFFFFFFFF);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            R.box(this, c, 62, 72);
            // a háttérdoboz nélkül is szép: a sima doboz csak halvány alap
            var o = mc.options;
            key(c, x + 22, y + 2, 18, 18, "W", o.forwardKey.isPressed());
            key(c, x + 2, y + 22, 18, 18, "A", o.leftKey.isPressed());
            key(c, x + 22, y + 22, 18, 18, "S", o.backKey.isPressed());
            key(c, x + 42, y + 22, 18, 18, "D", o.rightKey.isPressed());
            key(c, x + 2, y + 42, 28, 16, "L " + Stats.cpsL(), Input.mouse(mc, GLFW.GLFW_MOUSE_BUTTON_LEFT));
            key(c, x + 32, y + 42, 28, 16, "R " + Stats.cpsR(), Input.mouse(mc, GLFW.GLFW_MOUSE_BUTTON_RIGHT));
            key(c, x + 2, y + 60, 58, 10, "---", o.jumpKey.isPressed());
        }
    }

    // ---------------------------------------------------------------- Graph
    public static final class Graph extends SteezModule {
        private final Supplier<int[]> data;
        private final String unit;

        public Graph(String name, String desc, String unit, Supplier<int[]> data) {
            super(name, desc, Category.HUD);
            this.data = data; this.unit = unit;
            draggable = true;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            int[] d = data.get();
            R.box(this, c, 128, 42);
            int max = 1;
            for (int v : d) max = Math.max(max, v);
            int last = d[d.length - 1];
            R.text(c, unit + ": " + last, x + 5, y + 3, 0xFFFFFFFF);
            R.text(c, "max " + max, x + 128 - 6 - R.w("max " + max), y + 3, 0xFFB4B4C8);
            int baseY = y + 40, maxH = 24;
            for (int i = 0; i < d.length; i++) {
                int bh = Math.max(1, d[i] * maxH / max);
                c.fill(x + 4 + i * 2, baseY - bh, x + 6 + i * 2, baseY, R.alpha(R.accent(), 0xCC));
            }
        }
    }

    // ---------------------------------------------------------------- Compass
    public static final class Compass extends SteezModule {
        private static final String[] DIRS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

        public Compass() {
            super("Compass", "Compass bar based on your view direction.", Category.HUD);
            draggable = true; x = -1;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            int w = 180;
            if (x < 0) { x = Math.max(0, c.getScaledWindowWidth() / 2 - w / 2); y = 4; }
            R.box(this, c, w, 16);
            float yaw = mc.player.getYaw();
            int cxm = x + w / 2;
            for (int i = 0; i < 8; i++) {
                double diff = ((i * 45.0 - yaw) % 360 + 540) % 360 - 180;
                if (Math.abs(diff) > 85) continue;
                int px = cxm + (int) (diff * (w / 2.0) / 90.0);
                String d = DIRS[i];
                boolean cardinal = d.length() == 1;
                R.text(c, d, px - R.w(d) / 2, y + 4, cardinal ? 0xFFFFFFFF : 0xFFB4B4C8);
            }
            c.fill(cxm, y, cxm + 1, y + 3, R.accent());
            c.fill(cxm, y + 13, cxm + 1, y + 16, R.accent());
        }
    }

    // ---------------------------------------------------------------- Figyelmeztetések
    public static final class Warn extends SteezModule {
        public interface Pred { boolean test(MinecraftClient mc, SteezModule self); }
        private final Pred pred;
        private final String msg;
        private final int row;

        public Warn(String name, String desc, String msg, int row, Pred pred) {
            super(name, desc, Category.UTILITY);
            this.pred = pred; this.msg = msg; this.row = row;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            if (!pred.test(mc, this)) return;
            int a = 130 + (int) (125 * Math.abs(Math.sin(System.currentTimeMillis() / 260.0)));
            int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            String t = "! " + msg + " !";
            R.text(c, t, (sw - R.w(t)) / 2, sh / 2 + 26 + row * 12, R.alpha(0xFF5555, a));
        }
    }

    // ---------------------------------------------------------------- Toggle sprint
    public static final class AutoSprint extends SteezModule {
        public AutoSprint() { super("Toggle Sprint", "Sprints automatically while moving forward.", Category.UTILITY); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || mc.currentScreen != null) return;
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && mc.player.getHungerManager().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
        }
    }

    // ---------------------------------------------------------------- Zoom
    public static final class Zoom extends SteezModule {
        private boolean zooming;
        private int orig = 70;

        public Zoom() {
            super("Zoom", "Hold C to zoom in.", Category.UTILITY);
            num("Zoom FOV", 30, 30, 60, 5);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null) return;
            boolean want = mc.currentScreen == null && Input.key(mc, GLFW.GLFW_KEY_C);
            if (want) {
                if (!zooming) { orig = mc.options.getFov().getValue(); zooming = true; }
                mc.options.getFov().setValue((int) getNum("Zoom FOV"));
            } else if (zooming) {
                restore();
            }
        }

        @Override public void onDisable() { restore(); }

        public void restore() {
            if (!zooming) return;
            zooming = false;
            try { R.mc().options.getFov().setValue(orig); } catch (Exception ignored) {}
        }
    }

    // ---------------------------------------------------------------- Spotify HUD
    public static final class SpotifyHud extends SteezModule {
        public SpotifyHud() {
            super("Spotify", "Shows the song playing in the Spotify desktop app.", Category.HUD);
            draggable = true;
            num("Width", 170, 120, 260, 10);
            bool("Equalizer", true);
            bool("Hide when closed", false);
        }

        @Override public void onEnable() { Spotify.start(); }
        @Override public void onDisable() { Spotify.stop(); }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            Spotify.start();
            if (!Spotify.available && getBool("Hide when closed")) return;
            int w = (int) getNum("Width"), h = 36;
            R.box(this, c, w, h);
            int green = 0xFF1DB954;
            R.text(c, "SPOTIFY", x + 8, y + 4, green);
            if (getBool("Equalizer") && Spotify.playing) {
                long t = System.currentTimeMillis();
                for (int i = 0; i < 4; i++) {
                    int bh = 3 + (int) (7 * Math.abs(Math.sin(t / 180.0 + i * 1.3)));
                    c.fill(x + w - 8 - (4 - i) * 4, y + 13 - bh, x + w - 6 - (4 - i) * 4, y + 13, green);
                }
            }
            if (!Spotify.available) {
                R.text(c, "Spotify is not running", x + 8, y + 18, 0xFF8A8AA0);
                return;
            }
            String t1 = Spotify.title.isEmpty() ? "Nothing playing" : Spotify.title;
            String t2 = Spotify.playing ? Spotify.artist : "Paused";
            int inner = w - 16;
            marquee(c, t1, x + 8, y + 15, inner, 0xFFFFFFFF);
            R.text(c, R.fit(t2, inner), x + 8, y + 25, 0xFF9A9AB0);
        }

        private void marquee(DrawContext c, String s, int tx, int ty, int maxW, int col) {
            int tw = R.w(s);
            if (tw <= maxW) { R.text(c, s, tx, ty, col); return; }
            int span = tw + 24;
            int off = (int) ((System.currentTimeMillis() / 35) % span);
            c.enableScissor(tx, ty - 1, tx + maxW, ty + 10);
            R.text(c, s, tx - off, ty, col);
            R.text(c, s, tx - off + span, ty, col);
            c.disableScissor();
        }
    }

    // ---------------------------------------------------------------- Saját nametag
    public static final class MyNametag extends SteezModule {
        public MyNametag() {
            super("My Nametag", "Shows your own nametag with the Steez logo (HUD card + in-world in 3rd person).", Category.VISUAL);
            draggable = true;
            bool("HUD card", true);
            bool("In-world (3rd person)", true);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            if (!getBool("HUD card")) return;
            String name = mc.player.getName().getString();
            int w = 14 + R.LOGO_W + 5 + Math.max(R.w(name), R.w("STEEZ CLIENT")) + 10;
            if (x < 0) { x = Math.max(0, c.getScaledWindowWidth() / 2 - w / 2); y = 24; }
            R.box(this, c, w, 24);
            R.logo(c, x + 8, y + 8);
            R.text(c, name, x + 8 + R.LOGO_W + 5, y + 3, 0xFFFFFFFF);
            R.text(c, "STEEZ CLIENT", x + 8 + R.LOGO_W + 5, y + 13, R.accent());
        }
    }

    // ---------------------------------------------------------------- Auto respawn
    public static final class AutoRespawn extends SteezModule {
        public AutoRespawn() { super("Auto Respawn", "Respawns you automatically after you die.", Category.UTILITY); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player != null && mc.player.isDead()) mc.player.requestRespawn();
        }
    }
}
