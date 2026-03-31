package rip.snake.ariapaper.cinematic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import lombok.extern.slf4j.Slf4j;
import rip.snake.games.model.CinematicKeyframe;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.util.*;

/**
 * In-memory storage for finalized cinematics with JSON file persistence.
 */
@Slf4j
public final class CinematicStorage {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, List<CinematicKeyframe>>>() {}.getType();

    private final File file;
    private final Map<String, List<CinematicKeyframe>> cinematics = new LinkedHashMap<>();

    public CinematicStorage(File dataFolder) {
        this.file = new File(dataFolder, "cinematics.json");
    }

    public void save(String id, List<CinematicKeyframe> keyframes) {
        cinematics.put(id, List.copyOf(keyframes));
    }

    public List<CinematicKeyframe> get(String id) {
        return cinematics.get(id);
    }

    public boolean delete(String id) {
        return cinematics.remove(id) != null;
    }

    public boolean exists(String id) {
        return cinematics.containsKey(id);
    }

    public Map<String, List<CinematicKeyframe>> getAll() {
        return Collections.unmodifiableMap(cinematics);
    }

    /**
     * Serializes all cinematics to disk as JSON.
     */
    public void saveAll() {
        try {
            file.getParentFile().mkdirs();
            String json = GSON.toJson(cinematics, MAP_TYPE);
            Files.writeString(file.toPath(), json);
            log.info("Saved {} cinematics to {}", cinematics.size(), file.getPath());
        } catch (IOException e) {
            log.error("Failed to save cinematics to {}", file.getPath(), e);
        }
    }

    /**
     * Loads all cinematics from disk. If the file does not exist, starts with an empty map.
     */
    public void loadAll() {
        if (!file.exists()) {
            log.info("No cinematics file found at {}, starting empty.", file.getPath());
            return;
        }
        try {
            String json = Files.readString(file.toPath());
            Map<String, List<CinematicKeyframe>> loaded = GSON.fromJson(json, MAP_TYPE);
            if (loaded != null) {
                cinematics.putAll(loaded);
            }
            log.info("Loaded {} cinematics from {}", cinematics.size(), file.getPath());
        } catch (IOException e) {
            log.error("Failed to load cinematics from {}", file.getPath(), e);
        }
    }

}
