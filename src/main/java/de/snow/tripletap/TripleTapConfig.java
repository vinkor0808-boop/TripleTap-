package de.snow.tripletap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.charset.StandardCharsets;

public final class TripleTapConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tripletap.json");
    public static Data data = new Data();
    private TripleTapConfig() {}
    public static void load() {
        Data defaults = new Data();
        if (!Files.exists(FILE)) { data = defaults; return; }
        try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonObject stored = JsonParser.parseReader(r).getAsJsonObject();
            int storedSchema = stored.has("schemaVersion") ? stored.get("schemaVersion").getAsInt() : 1;
            JsonObject merged = GSON.toJsonTree(defaults).getAsJsonObject();
            for (String key : stored.keySet()) merged.add(key, stored.get(key));
            // v2: Part 1 can start against grounded targets; old configs timed out too quickly.
            if (storedSchema < 2) merged.addProperty("airHitOnly", false);
            Data loaded = GSON.fromJson(merged, Data.class);
            data = loaded != null ? loaded : defaults;
        } catch (Exception e) {
            try {
                Path backup = FILE.resolveSibling(FILE.getFileName() + ".corrupt.bak");
                if (!Files.exists(backup)) Files.copy(FILE, backup);
            } catch (Exception backupError) {
                System.err.println("[TripleTap] Could not back up invalid config: " + backupError.getMessage());
            }
            System.err.println("[TripleTap] Could not read config; using defaults: " + e.getMessage());
            data = defaults;
        }
        data.sanitize();
    }
    public static void resetDefaults() { data = new Data(); TripleTapController.disarm(); save(); }
    public static void save() {
        data.sanitize();
        Path temporary = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) { GSON.toJson(data, w); }
            try { Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ignored) { Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING); }
        } catch (Exception e) {
            try { Files.deleteIfExists(temporary); } catch (Exception ignored) {}
            System.err.println("[TripleTap] Could not save config: " + e.getMessage());
        }
    }
    public static final class Data {
        public int schemaVersion=2;
        public boolean enabled=false, starterOnly=true, autoLaunch=true, autoSpot=true, p2AutoSpot=true;
        public boolean skipPart2IfTotemMiss=true, rotate=true, autoPlaceObsidian=false, autoPlaceCrystal=false;
        public boolean autoBreakCrystal=false, chase=true, autoMove=false, abortOnLand=true;
        public boolean waitImmunity=false, waitImmunity2=false, airHitOnly=false, verifyHit=true, totemHit=true, messages=true;
        public double airWait=6.0, maxWait=3.0, phaseTimeout=80.0, stepDelay=1.0, stepsPerTick=4.0;
        public double p2Radius=3.0, minHeight=0.5, predict=4.0, totemHitDelay=3.0, lastPlaceDelay=0.0;
        public double lastBreakDelay=1.0, sideDist=1.0, backOffset=1.0, maxChase=15.0;
        public double turnSpeed=60.0, viewSmooth=60.0, viewSpeed=810.0;
        public boolean sideRight=true;
        public void sanitize() {
            schemaVersion=2;
            airWait=finiteClamp(airWait,6,0,40); maxWait=finiteClamp(maxWait,3,0,100);
            phaseTimeout=finiteClamp(phaseTimeout,80,0,400); stepDelay=finiteClamp(stepDelay,1,0,20);
            stepsPerTick=finiteClamp(stepsPerTick,4,.25,20); p2Radius=finiteClamp(p2Radius,3,0,20);
            minHeight=finiteClamp(minHeight,.5,0,20); predict=finiteClamp(predict,4,0,20);
            totemHitDelay=finiteClamp(totemHitDelay,3,0,20); lastPlaceDelay=finiteClamp(lastPlaceDelay,0,0,20);
            lastBreakDelay=finiteClamp(lastBreakDelay,1,0,20); sideDist=finiteClamp(sideDist,1,0,10);
            backOffset=finiteClamp(backOffset,1,-10,10); maxChase=finiteClamp(maxChase,15,0,40);
            turnSpeed=finiteClamp(turnSpeed,60,0,180); viewSmooth=finiteClamp(viewSmooth,60,0,1000);
            viewSpeed=finiteClamp(viewSpeed,810,0,2000);
        }
        private static double finiteClamp(double value,double fallback,double min,double max) {
            if(!Double.isFinite(value))return fallback; return Math.max(min,Math.min(max,value));
        }
    }
}
