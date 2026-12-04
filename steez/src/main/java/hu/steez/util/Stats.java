package hu.steez.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

/** Tick- és frame-alapú statisztikák a HUD modulokhoz. */
public final class Stats {
    public static long sessionStart = 0;
    public static double speed, vspeed, distance;
    public static int combo;
    public static long lastHit;
    public static final int[] fpsHist = new int[60];
    public static final int[] pingHist = new int[60];
    private static final int[] fpsSec = new int[10];
    private static int tickN;
    private static double px, py, pz;
    private static boolean hasPrev;

    private static final ArrayDeque<Long> LMB = new ArrayDeque<>();
    private static final ArrayDeque<Long> RMB = new ArrayDeque<>();
    private static boolean prevL, prevR;

    private Stats() {}

    public static void tick(MinecraftClient mc) {
        if (sessionStart == 0) sessionStart = System.currentTimeMillis();
        ClientPlayerEntity p = mc.player;
        if (p == null) { hasPrev = false; return; }
        double x = p.getX(), y = p.getY(), z = p.getZ();
        if (hasPrev) {
            double dx = x - px, dz = z - pz, dy = y - py;
            double hs = Math.sqrt(dx * dx + dz * dz);
            if (hs < 8) distance += hs;
            speed = speed * 0.6 + hs * 20 * 0.4;
            vspeed = vspeed * 0.6 + dy * 20 * 0.4;
        }
        px = x; py = y; pz = z; hasPrev = true;

        long now = System.currentTimeMillis();
        if (p.hurtTime > 0) combo = 0;
        if (combo > 0 && now - lastHit > 3000) combo = 0;

        tickN++;
        if (tickN % 10 == 0) push(fpsHist, mc.getCurrentFps());
        if (tickN % 20 == 0) {
            push(pingHist, Math.max(0, ping(mc)));
            push(fpsSec, mc.getCurrentFps());
        }
    }

    public static void hit() { combo++; lastHit = System.currentTimeMillis(); }

    private static void push(int[] a, int v) {
        System.arraycopy(a, 1, a, 0, a.length - 1);
        a[a.length - 1] = v;
    }

    public static int ping(MinecraftClient mc) {
        ClientPlayNetworkHandler h = mc.getNetworkHandler();
        if (h == null || mc.player == null) return -1;
        PlayerListEntry e = h.getPlayerListEntry(mc.player.getUuid());
        return e == null ? -1 : e.getLatency();
    }

    public static int fpsMin() { int m = Integer.MAX_VALUE; for (int v : fpsSec) if (v > 0) m = Math.min(m, v); return m == Integer.MAX_VALUE ? 0 : m; }
    public static int fpsMax() { int m = 0; for (int v : fpsSec) m = Math.max(m, v); return m; }
    public static int fpsAvg() { int s = 0, n = 0; for (int v : fpsSec) if (v > 0) { s += v; n++; } return n == 0 ? 0 : s / n; }

    /** Frame-enként hívva: kattintás-élek számolása a CPS-hez. */
    public static void pollMouse(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (mc.currentScreen != null) { prevL = false; prevR = false; }
        else {
            boolean l = Input.mouse(mc, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            boolean r = Input.mouse(mc, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            if (l && !prevL) LMB.addLast(now);
            if (r && !prevR) RMB.addLast(now);
            prevL = l; prevR = r;
        }
        while (!LMB.isEmpty() && now - LMB.peekFirst() > 1000) LMB.pollFirst();
        while (!RMB.isEmpty() && now - RMB.peekFirst() > 1000) RMB.pollFirst();
    }

    public static int cpsL() { return LMB.size(); }
    public static int cpsR() { return RMB.size(); }
}
