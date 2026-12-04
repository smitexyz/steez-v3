package hu.steez.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Spotify "most szól" kiolvasása a Spotify asztali appból, API-kulcs / belépés nélkül.
 *  - Windows: a Spotify ablak címe (PowerShell, egyetlen háttérfolyamat)
 *  - macOS:   osascript
 *  - Linux:   playerctl
 */
public final class Spotify {
    public static volatile boolean available = false;
    public static volatile boolean playing = false;
    public static volatile String title = "";
    public static volatile String artist = "";

    private static volatile boolean run = false;
    private static Process proc;
    private static Thread thread;

    private static final String WIN_SCRIPT =
            "[Console]::OutputEncoding=[System.Text.Encoding]::UTF8;"
                    + "while($true){"
                    + "$p=Get-Process -Name Spotify -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle } | Select-Object -First 1;"
                    + "if($p){ Write-Output ('T:'+$p.MainWindowTitle) } else { Write-Output 'T:<none>' };"
                    + "Start-Sleep -Seconds 2 }";

    private Spotify() {}

    public static synchronized void start() {
        if (run) return;
        run = true;
        thread = new Thread(Spotify::loop, "steez-spotify");
        thread.setDaemon(true);
        thread.start();
    }

    public static synchronized void stop() {
        run = false;
        if (proc != null) { proc.destroy(); proc = null; }
        available = false;
        playing = false;
    }

    private static void loop() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (os.contains("win")) loopWindows();
            else loopPoll(os.contains("mac"));
        } catch (Exception e) {
            available = false;
        }
    }

    // ---------------------------------------------------------------- Windows
    private static void loopWindows() throws Exception {
        ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", WIN_SCRIPT);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        synchronized (Spotify.class) { proc = p; }
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (run && (line = r.readLine()) != null) {
                if (line.startsWith("T:")) applyWindowTitle(line.substring(2).trim());
            }
        } finally {
            p.destroy();
        }
    }

    private static void applyWindowTitle(String t) {
        if (t.isEmpty() || t.equals("<none>")) { available = false; playing = false; return; }
        available = true;
        int i = t.indexOf(" - ");
        if (i > 0) {
            artist = t.substring(0, i);
            title = t.substring(i + 3);
            playing = true;
        } else if (t.equals("Spotify") || t.startsWith("Spotify ")) {
            playing = false; // szünet / nincs szám
        } else {
            artist = "";
            title = t;
            playing = true;
        }
    }

    // ---------------------------------------------------------------- macOS / Linux
    private static void loopPoll(boolean mac) throws Exception {
        while (run) {
            String out = mac
                    ? exec("osascript", "-e", "if application \"Spotify\" is running then tell application \"Spotify\" to return (player state as string) & \"|\" & (artist of current track) & \"|\" & (name of current track)")
                    : exec("playerctl", "--player=spotify", "metadata", "--format", "{{status}}|{{artist}}|{{title}}");
            if (out == null || out.isBlank()) {
                available = false; playing = false;
            } else {
                String[] parts = out.trim().split("\\|", 3);
                available = true;
                if (parts.length == 3) {
                    playing = parts[0].toLowerCase(Locale.ROOT).contains("play");
                    artist = parts[1];
                    title = parts[2];
                }
            }
            Thread.sleep(2000);
        }
    }

    private static String exec(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String out;
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                out = r.readLine();
            }
            if (!p.waitFor(3, TimeUnit.SECONDS)) p.destroyForcibly();
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
