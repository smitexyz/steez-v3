package hu.steez.module;

import hu.steez.module.Mods.*;
import hu.steez.util.Stats;
import hu.steez.util.Skins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ModuleManager {
    public static final List<SteezModule> ALL = new ArrayList<>();
    public static SteezModule hudStyle, tabLogo, nametagLogo, zoom, rainbow, myTag, skinChanger;

    private static final String[] FACE = {"South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"};
    private static final String[] AXIS = {"+Z", "-X +Z", "-X", "-X -Z", "-Z", "+X -Z", "+X", "+X +Z"};

    private ModuleManager() {}

    private static <T extends SteezModule> T add(T m) { ALL.add(m); return m; }

    private static TextModule txt(String name, String desc, TextModule.Fn fn) { return add(new TextModule(name, desc, Category.HUD, fn)); }

    private static void counter(String name, String label, Item item) {
        TextModule m = add(new TextModule(name, "Counts " + label.toLowerCase(Locale.ROOT) + " in your inventory.", Category.ITEMS, (mc, self) -> {
            int n = count(mc, item);
            if (n == 0 && self.getBool("Hide at zero")) return null;
            return label + ": " + n;
        }));
        m.bool("Hide at zero", false);
    }

    private static int count(MinecraftClient mc, Item item) {
        int n = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) n += s.getCount();
        }
        return n;
    }

    private static int dirIndex(float yaw) {
        double y = ((yaw % 360) + 360) % 360;
        return (int) Math.floor((y + 22.5) / 45.0) % 8;
    }

    private static String two(long v) { return v < 10 ? "0" + v : String.valueOf(v); }

    public static void init() {
        // ======================= VISUAL
        add(new Watermark()).on();
        add(new ModuleList());
        add(new Notifications()).on();
        myTag = add(new MyNametag()).on();
        skinChanger = add(new Flag("Skin Changer", "Use one of the Steez characters or your own PNG skin (only you see it). Pick it in the Characters tab.", Category.VISUAL)).on();
        rainbow = add(new Flag("Rainbow Accent", "Animated rainbow accent color everywhere.", Category.VISUAL));
        hudStyle = add(new Flag("HUD Style", "Dark panel background behind HUD elements.", Category.VISUAL));
        hudStyle.num("Opacity", 60, 10, 100, 5);
        hudStyle.bool("Accent Bar", true);
        hudStyle.on();
        tabLogo = add(new Flag("Tab Logo", "Shows the Steez logo next to Steez users in the tab list.", Category.VISUAL)).on();
        nametagLogo = add(new Flag("Nametag Logo", "Shows the Steez logo next to Steez users' nametags.", Category.VISUAL)).on();

        // ======================= HUD
        txt("FPS", "Current frames per second.", (mc, s) -> "FPS: " + mc.getCurrentFps()).on();
        txt("FPS Stats", "Min / avg / max FPS of the last 10 seconds.", (mc, s) -> "FPS: " + Stats.fpsMin() + " / " + Stats.fpsAvg() + " / " + Stats.fpsMax());
        txt("Ping", "Your latency to the server.", (mc, s) -> {
            int p = Stats.ping(mc);
            return "Ping: " + (p < 0 ? "-" : p + " ms");
        }).on();
        TextModule coords = txt("Coordinates", "Your XYZ position.", (mc, s) -> {
            int d = (int) s.getNum("Decimals");
            String f = "%." + d + "f";
            return "XYZ: " + String.format(Locale.ROOT, f + " / " + f + " / " + f, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        });
        coords.num("Decimals", 1, 0, 3, 1);
        coords.on();
        txt("Nether Coords", "XZ converted to the Nether (x / 8).", (mc, s) ->
                "Nether: " + (int) Math.floor(mc.player.getX() / 8) + " / " + (int) Math.floor(mc.player.getZ() / 8));
        txt("Chunk Position", "Chunk coordinates and position inside the chunk.", (mc, s) -> {
            int bx = (int) Math.floor(mc.player.getX()), bz = (int) Math.floor(mc.player.getZ());
            return "Chunk: " + (bx >> 4) + ", " + (bz >> 4) + " (" + (bx & 15) + ", " + (bz & 15) + ")";
        });
        txt("Direction", "Facing direction and axis.", (mc, s) -> {
            int i = dirIndex(mc.player.getYaw());
            return "Facing: " + FACE[i] + " (" + AXIS[i] + ")";
        });
        txt("Rotation", "Yaw and pitch.", (mc, s) -> {
            float yaw = ((mc.player.getYaw() % 360) + 540) % 360 - 180;
            return "Yaw/Pitch: " + String.format(Locale.ROOT, "%.1f / %.1f", yaw, mc.player.getPitch());
        });
        txt("Speed", "Horizontal speed in blocks per second.", (mc, s) -> "Speed: " + String.format(Locale.ROOT, "%.2f b/s", Stats.speed));
        txt("Vertical Speed", "Vertical speed in blocks per second.", (mc, s) -> "V-Speed: " + String.format(Locale.ROOT, "%.2f b/s", Stats.vspeed));
        txt("Distance", "Distance travelled this session.", (mc, s) -> "Distance: " + String.format(Locale.ROOT, "%.0f blocks", Stats.distance));
        TextModule clock = txt("Clock", "Real-world time.", (mc, s) -> {
            String p = (s.getBool("24 Hour") ? "HH:mm" : "hh:mm") + (s.getBool("Seconds") ? ":ss" : "") + (s.getBool("24 Hour") ? "" : " a");
            return "Time: " + LocalTime.now().format(DateTimeFormatter.ofPattern(p, Locale.ENGLISH));
        });
        clock.bool("24 Hour", true);
        clock.bool("Seconds", false);
        txt("Date", "Today's date.", (mc, s) -> "Date: " + LocalDate.now());
        txt("Session Timer", "How long you have been playing.", (mc, s) -> {
            long sec = (System.currentTimeMillis() - Stats.sessionStart) / 1000;
            return "Session: " + two(sec / 3600) + ":" + two(sec / 60 % 60) + ":" + two(sec % 60);
        });
        txt("CPS", "Clicks per second (left | right).", (mc, s) -> "CPS: " + Stats.cpsL() + " | " + Stats.cpsR()).on();
        txt("Combo Counter", "Consecutive hits without being hit.", (mc, s) -> "Combo: " + Stats.combo);
        txt("Memory", "Java memory usage.", (mc, s) -> {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
            return "Memory: " + used + " / " + max + " MB";
        });
        txt("Server IP", "Address of the server you are on.", (mc, s) -> {
            ServerInfo i = mc.getCurrentServerEntry();
            return "Server: " + (i == null ? "Singleplayer" : i.address);
        });
        txt("Player Count", "Players currently in the tab list.", (mc, s) -> {
            ClientPlayNetworkHandler h = mc.getNetworkHandler();
            return "Players: " + (h == null ? 0 : h.getPlayerList().size());
        });
        txt("Move State", "Walking / sprinting / sneaking.", (mc, s) -> {
            String st = mc.player.isSneaking() ? "Sneaking" : mc.player.isSprinting() ? "Sprinting" : Stats.speed > 0.5 ? "Walking" : "Standing";
            return "State: " + st;
        });
        txt("Free Slots", "Empty inventory slots.", (mc, s) -> {
            int free = 0;
            for (int i = 0; i < 36; i++) if (mc.player.getInventory().getStack(i).isEmpty()) free++;
            return "Free slots: " + free;
        });
        txt("Held Item", "Name and durability of the item in your hand.", (mc, s) -> {
            ItemStack st = mc.player.getMainHandStack();
            if (st.isEmpty()) return null;
            String d = st.isDamageable() ? " (" + (st.getMaxDamage() - st.getDamage()) + "/" + st.getMaxDamage() + ")" : "";
            return "Held: " + st.getName().getString() + d;
        });
        txt("Health", "Your health.", (mc, s) -> "Health: " + String.format(Locale.ROOT, "%.1f / %.0f", mc.player.getHealth(), mc.player.getMaxHealth()));
        txt("Hunger", "Your food level.", (mc, s) -> "Hunger: " + mc.player.getHungerManager().getFoodLevel() + " / 20");
        txt("Total Armor", "Combined armor durability in percent.", (mc, s) -> "Armor: " + Armor.totalPct(mc) + "%");
        add(new ListModule("Potion Effects", "Active status effects with remaining time.", Category.HUD, (mc, s) -> {
            List<String> out = new ArrayList<>();
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String n = e.getEffectType().value().getName().getString();
                int sec = e.getDuration() / 20;
                String t = e.getDuration() < 0 || e.getDuration() > 99999 ? "inf" : (sec / 60) + ":" + two(sec % 60);
                out.add(n + " " + (e.getAmplifier() + 1) + ": " + t);
            }
            return out;
        }));
        add(new Armor()).on();
        add(new Keystrokes());
        add(new Graph("FPS Graph", "Live FPS history graph.", "FPS", () -> Stats.fpsHist));
        add(new Graph("Ping Graph", "Live ping history graph.", "Ping", () -> Stats.pingHist));
        add(new Compass());

        txt("Frame Time", "Milliseconds per frame.", (mc, s) -> "Frame: " + String.format(Locale.ROOT, "%.1f ms", 1000.0 / Math.max(1, mc.getCurrentFps())));
        txt("XP Level", "Your experience level.", (mc, s) -> "XP Level: " + mc.player.experienceLevel);
        txt("Offhand Item", "Item in your offhand.", (mc, s) -> {
            ItemStack st = mc.player.getOffHandStack();
            return st.isEmpty() ? null : "Offhand: " + st.getCount() + "x " + st.getName().getString();
        });
        txt("Air", "Remaining air while underwater.", (mc, s) -> "Air: " + (mc.player.getAir() * 100 / Math.max(1, mc.player.getMaxAir())) + "%");
        txt("Saturation", "Hunger saturation.", (mc, s) -> "Saturation: " + String.format(Locale.ROOT, "%.1f", mc.player.getHungerManager().getSaturationLevel()));
        txt("Absorption", "Absorption (golden) hearts.", (mc, s) -> {
            float a = mc.player.getAbsorptionAmount();
            return a <= 0 ? null : "Absorption: " + String.format(Locale.ROOT, "%.1f", a);
        });
        txt("Ground State", "Whether you are on the ground.", (mc, s) -> "Ground: " + (mc.player.isOnGround() ? "yes" : "no"));
        txt("Dimension", "The dimension you are in.", (mc, s) -> "Dimension: " + mc.world.getRegistryKey().getValue().getPath());
        txt("FOV", "Your field of view.", (mc, s) -> "FOV: " + mc.options.getFov().getValue());
        txt("Sensitivity", "Mouse sensitivity in percent.", (mc, s) -> "Sensitivity: " + (int) Math.round(mc.options.getMouseSensitivity().getValue() * 200) + "%");
        txt("Brightness", "Brightness (gamma) in percent.", (mc, s) -> "Brightness: " + (int) Math.round(mc.options.getGamma().getValue() * 100) + "%");
        txt("Render Distance", "Render distance in chunks.", (mc, s) -> "Render dist: " + mc.options.getViewDistance().getValue());
        txt("Weekday", "Day of the week.", (mc, s) -> "Day: " + java.time.LocalDate.now().getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH));
        txt("Java Version", "The Java version running Minecraft.", (mc, s) -> "Java: " + System.getProperty("java.version"));
        txt("CPU Cores", "Number of CPU threads available.", (mc, s) -> "CPU threads: " + Runtime.getRuntime().availableProcessors());
        txt("OS", "Your operating system.", (mc, s) -> "OS: " + System.getProperty("os.name"));
        add(new SpotifyHud());

        // ======================= ITEMS
        counter("Totem Counter", "Totems", Items.TOTEM_OF_UNDYING);
        counter("Pearl Counter", "Pearls", Items.ENDER_PEARL);
        counter("Gapple Counter", "Gapples", Items.GOLDEN_APPLE);
        counter("Crystal Counter", "Crystals", Items.END_CRYSTAL);
        counter("Arrow Counter", "Arrows", Items.ARROW);
        counter("Obsidian Counter", "Obsidian", Items.OBSIDIAN);
        counter("XP Bottle Counter", "XP bottles", Items.EXPERIENCE_BOTTLE);
        counter("Anchor Counter", "Anchors", Items.RESPAWN_ANCHOR);
        counter("Glowstone Counter", "Glowstone", Items.GLOWSTONE);
        counter("Cobweb Counter", "Cobwebs", Items.COBWEB);
        counter("TNT Counter", "TNT", Items.TNT);
        counter("Golden Carrot Counter", "Golden carrots", Items.GOLDEN_CARROT);
        counter("Water Bucket Counter", "Water buckets", Items.WATER_BUCKET);
        counter("Lava Bucket Counter", "Lava buckets", Items.LAVA_BUCKET);
        counter("Cobblestone Counter", "Cobblestone", Items.COBBLESTONE);
        counter("Ender Chest Counter", "Ender chests", Items.ENDER_CHEST);
        counter("Firework Counter", "Fireworks", Items.FIREWORK_ROCKET);
        counter("Snowball Counter", "Snowballs", Items.SNOWBALL);
        counter("Egg Counter", "Eggs", Items.EGG);
        counter("Diamond Counter", "Diamonds", Items.DIAMOND);
        counter("Iron Counter", "Iron ingots", Items.IRON_INGOT);
        counter("Gold Counter", "Gold ingots", Items.GOLD_INGOT);
        counter("Emerald Counter", "Emeralds", Items.EMERALD);
        counter("Netherite Counter", "Netherite ingots", Items.NETHERITE_INGOT);
        counter("Coal Counter", "Coal", Items.COAL);
        counter("Redstone Counter", "Redstone", Items.REDSTONE);
        counter("Bread Counter", "Bread", Items.BREAD);
        counter("Steak Counter", "Cooked beef", Items.COOKED_BEEF);
        counter("Torch Counter", "Torches", Items.TORCH);
        counter("Blaze Rod Counter", "Blaze rods", Items.BLAZE_ROD);
        counter("Ender Eye Counter", "Eyes of ender", Items.ENDER_EYE);
        counter("Slimeball Counter", "Slimeballs", Items.SLIME_BALL);
        add(new TextModule("Held Count", "Amount of the item stack in your hand.", Category.ITEMS, (mc, s) -> {
            ItemStack st = mc.player.getMainHandStack();
            if (st.isEmpty()) return null;
            int n = count(mc, st.getItem());
            return "Holding: " + n + "x " + st.getName().getString();
        }));

        // ======================= UTILITY
        add(new AutoSprint());
        zoom = add(new Zoom());
        add(new Warn("Low Health Warning", "Flashing warning when your health is low.", "LOW HEALTH", 0,
                (mc, s) -> mc.player.getHealth() <= s.getNum("Hearts") * 2)).num("Hearts", 4, 1, 9, 1);
        add(new Warn("Low Hunger Warning", "Flashing warning when your food level is low.", "LOW HUNGER", 1,
                (mc, s) -> mc.player.getHungerManager().getFoodLevel() <= s.getNum("Food level"))).num("Food level", 6, 1, 15, 1);
        add(new Warn("Low Armor Warning", "Flashing warning when your armor is almost broken.", "ARMOR BREAKING", 2,
                (mc, s) -> Armor.totalPct(mc) < s.getNum("Percent"))).num("Percent", 15, 5, 50, 5);
        add(new AutoRespawn());
        add(new Warn("High Ping Warning", "Warning when your ping is too high.", "HIGH PING", 3,
                (mc, s) -> Stats.ping(mc) > s.getNum("Ping (ms)"))).num("Ping (ms)", 250, 100, 1000, 50);
        add(new Warn("Low FPS Warning", "Warning when your FPS drops too low.", "LOW FPS", 4,
                (mc, s) -> mc.getCurrentFps() < s.getNum("FPS"))).num("FPS", 30, 10, 120, 5);
        add(new Warn("Inventory Full Warning", "Warning when your inventory has no free slot.", "INVENTORY FULL", 5, (mc, s) -> {
            for (int i = 0; i < 36; i++) if (mc.player.getInventory().getStack(i).isEmpty()) return false;
            return true;
        }));
        add(new Warn("Drowning Warning", "Warning when you are running out of air.", "LOW AIR", 6,
                (mc, s) -> mc.player.getAir() < mc.player.getMaxAir() * 0.35));
        add(new Warn("No Totem Warning", "Warning when you have no totem in your offhand.", "NO TOTEM", 7,
                (mc, s) -> !mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)));
        add(new Warn("Tool Durability Warning", "Warning when the tool in your hand is almost broken.", "TOOL BREAKING", 8, (mc, s) -> {
            ItemStack st = mc.player.getMainHandStack();
            return !st.isEmpty() && st.isDamageable() && Armor.pct(st) < s.getNum("Percent");
        })).num("Percent", 10, 5, 50, 5);
        add(new Warn("Memory Warning", "Warning when Minecraft is almost out of memory.", "LOW MEMORY", 9, (mc, s) -> {
            Runtime rt = Runtime.getRuntime();
            return (rt.totalMemory() - rt.freeMemory()) > rt.maxMemory() * 0.92;
        }));
        add(new Warn("Break Reminder", "Reminds you to take a break while playing.", "TAKE A BREAK", 10, (mc, s) -> {
            long min = (System.currentTimeMillis() - Stats.sessionStart) / 60000L;
            long every = (long) s.getNum("Minutes");
            long secInMin = ((System.currentTimeMillis() - Stats.sessionStart) / 1000L) % 60;
            return min > 0 && min % every == 0 && secInMin < 15;
        })).num("Minutes", 60, 15, 180, 15);
    }

    public static void tick(MinecraftClient mc) {
        for (SteezModule m : ALL) if (m.enabled) m.onTick(mc);
    }

    public static int enabledCount(Category c) {
        int n = 0;
        for (SteezModule m : ALL) if (m.cat == c && m.enabled) n++;
        return n;
    }

    public static List<SteezModule> of(Category c) {
        List<SteezModule> l = new ArrayList<>();
        for (SteezModule m : ALL) if (m.cat == c) l.add(m);
        return l;
    }
}
