package mc.sayda.twilight_lib.supporter;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.config.TwilightConfig;
import org.slf4j.Logger;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/** Fetches supporters.json from GitHub and caches it. */
public class SupporterService {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String SUPPORTERS_URL = "https://raw.githubusercontent.com/mcjojo3/twilight-database/main/supporters.json";
    private static final Set<String> VALID_TIERS = Set.of("stone", "bronze", "silver", "gold", "platinum");

    private static final AtomicReference<Map<String, SupporterData>> supporterCache = new AtomicReference<>(
            new ConcurrentHashMap<>());
    private static volatile long lastFetchTime = 0;
    private static final AtomicReference<CompletableFuture<Void>> activeFetch = new AtomicReference<>(null);

    public static CompletableFuture<Void> fetchSupporters() {
        long currentTime = System.currentTimeMillis();
        long cacheDurationMinutes = 60;
        try {
            cacheDurationMinutes = TwilightConfig.SUPPORTER_CACHE_DURATION_MINUTES.get();
        } catch (IllegalStateException e) {
            // config not loaded yet, keep the default
        }
        long cacheDurationMs = cacheDurationMinutes * 60L * 1000L;

        if (currentTime - lastFetchTime < cacheDurationMs && !supporterCache.get().isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }

        CompletableFuture<Void> currentFetch = activeFetch.get();
        if (currentFetch != null && !currentFetch.isDone()) {
            return currentFetch;
        }

        CompletableFuture<Void> nextFetch = CompletableFuture.runAsync(() -> {
            try {
                boolean primarySuccess = false;
                try {
                    LOGGER.info("Here you go! Refreshing supporter data...");
                    if (fetchFromUrlWithRetries(SUPPORTERS_URL)) {
                        primarySuccess = true;
                        lastFetchTime = System.currentTimeMillis();
                    }
                } catch (Exception e) {
                    LOGGER.warn("How did I?! Uuuughh! Primary URL failed: {}", e.getMessage());
                }

                if (!primarySuccess) {
                    try {
                        String backupUrl = TwilightConfig.SUPPORTER_BACKUP_URL.get();
                        if (fetchFromUrlWithRetries(backupUrl)) {
                            lastFetchTime = System.currentTimeMillis();
                        }
                    } catch (Exception e) {
                        LOGGER.error("How did I?! Uuuughh! Both supporter URLs failed: {}", e.getMessage());
                    }
                }
            } finally {
                activeFetch.set(null);
            }
        });

        // Another thread may have started a fetch in the meantime
        if (activeFetch.compareAndSet(null, nextFetch)) {
            return nextFetch;
        } else {
            return activeFetch.get();
        }
    }

    /** Fetches supporters from a URL, with retries. Returns true on success. */
    private static boolean fetchFromUrlWithRetries(String urlString) {
        int maxRetries = 3;
        int retryDelay = 2000;
        try {
            maxRetries = TwilightConfig.SUPPORTER_FETCH_MAX_RETRIES.get();
            retryDelay = TwilightConfig.SUPPORTER_FETCH_RETRY_DELAY_MS.get();
        } catch (IllegalStateException e) {
            // config not loaded yet, keep the defaults
        }

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            if (attempt > 0) {
                LOGGER.info("While I wait, I will stay happy! Retry attempt {}/{} for {}", attempt, maxRetries,
                        urlString);
                try {
                    Thread.sleep(retryDelay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }

            if (fetchFromUrl(urlString)) {
                if (attempt > 0) {
                    LOGGER.info("We are going to be best friends! Retry successful on attempt {}", attempt + 1);
                }
                return true;
            }
        }

        LOGGER.warn("How did I?! Uuuughh! All {} retry attempts failed for {}", maxRetries + 1, urlString);
        return false;
    }

    /** Fetches supporters from a URL. Returns true on success. */
    private static boolean fetchFromUrl(String urlString) {
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(urlString).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            int connectTimeout = 5000;
            int readTimeout = 5000;
            try {
                connectTimeout = TwilightConfig.SUPPORTER_CONNECT_TIMEOUT_MS.get();
                readTimeout = TwilightConfig.SUPPORTER_READ_TIMEOUT_MS.get();
            } catch (IllegalStateException e) {
                // config not loaded yet, keep the defaults
            }
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setRequestProperty("User-Agent", "TwilightLib-Minecraft-Mod");

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                try (InputStreamReader isr = new InputStreamReader(conn.getInputStream())) {
                    parseSupportersJsonFromReader(isr);
                    return true;
                }
            } else {
                LOGGER.warn("How did I?! Uuuughh! Failed to fetch from {}. Response code: {}", urlString, responseCode);
                return false;
            }
        } catch (Exception e) {
            LOGGER.error("How did I?! Uuuughh! Error fetching from {}: {}", urlString, e.getMessage());
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Parses supporters.json. Tiers grant from SupporterRegistry, and the cosmetics
     * field adds manual extras that outlive the tier.
     */
    private static void parseSupportersJsonFromReader(InputStreamReader reader) {
        Map<String, SupporterData> newCache = new ConcurrentHashMap<>();
        try {
            Gson gson = new Gson();
            JsonObject root = gson.fromJson(reader, JsonObject.class);

            if (root == null) {
                LOGGER.error(
                        "Is this the best physical representation you can manifest? JSON parsing returned null root object");
                return;
            }

            if (!root.has("supporters")) {
                LOGGER.error(
                        "Is this the best physical representation you can manifest? JSON missing 'supporters' array");
                return;
            }

            JsonArray supporters = root.getAsJsonArray("supporters");

            // Cap the list so a broken or hostile file can't eat all the memory
            int maxSupporters = 100000;
            try {
                maxSupporters = TwilightConfig.MAX_SUPPORTERS.get();
            } catch (IllegalStateException ex) {
                // config not loaded yet, keep the default
            }

            for (JsonElement element : supporters) {
                try {
                    if (newCache.size() >= maxSupporters) {
                        LOGGER.error(
                                "Or, what. Supporter list exceeds maximum size of {}. Truncating remaining entries to prevent memory exhaustion.",
                                maxSupporters);
                        break;
                    }

                    JsonObject supporter = element.getAsJsonObject();

                    if (!supporter.has("uuid") || supporter.get("uuid").isJsonNull()) {
                        LOGGER.warn(
                                "Is this the best physical representation you can manifest? Skipping supporter entry without UUID");
                        continue;
                    }

                    String uuid = validateJsonString(supporter.get("uuid").getAsString(), "uuid");

                    try {
                        UUID.fromString(uuid);
                    } catch (IllegalArgumentException e) {
                        LOGGER.warn(
                                "Is this the best physical representation you can manifest? Invalid UUID format '{}', skipping supporter entry",
                                uuid);
                        continue;
                    }

                    String name = supporter.has("name")
                            ? validateJsonString(supporter.get("name").getAsString(), "name")
                            : "Unknown";

                    // No tier (or "none") still allows manual cosmetics
                    String tier = supporter.has("tier")
                            ? validateJsonString(supporter.get("tier").getAsString(), "tier")
                            : null;

                    if (tier != null && !tier.equals("none") && !VALID_TIERS.contains(tier.toLowerCase())) {
                        LOGGER.warn("Or, what. Unknown supporter tier '{}' for {}. Treating as no tier.", tier, name);
                        tier = null;
                    }

                    Set<String> manualTrails = new HashSet<>();
                    Set<String> manualAddons = new HashSet<>();
                    Set<String> manualEffects = new HashSet<>();

                    if (supporter.has("cosmetics")) {
                        JsonObject cosmetics = supporter.getAsJsonObject("cosmetics");
                        if (cosmetics.has("trails")) {
                            manualTrails = jsonArrayToSet(cosmetics.getAsJsonArray("trails"));
                        }
                        if (cosmetics.has("addons")) {
                            manualAddons = jsonArrayToSet(cosmetics.getAsJsonArray("addons"));
                        }
                        if (cosmetics.has("effects")) {
                            manualEffects = jsonArrayToSet(cosmetics.getAsJsonArray("effects"));
                        }
                    }

                    SupporterData data = new SupporterData(uuid, name, tier, manualTrails, manualAddons, manualEffects);
                    newCache.put(uuid, data);
                } catch (Exception entryError) {
                    LOGGER.warn("This will be fine! Things break all the time. Skipping malformed supporter entry: {}",
                            entryError.getMessage());
                }
            }

            // An empty result is more likely a bad file than everyone leaving, so keep the old cache
            if (!newCache.isEmpty()) {
                supporterCache.set(newCache);
            } else {
                LOGGER.warn(
                        "Wait... they aren't coming back? Parsed JSON contained no valid supporter entries - keeping old cache");
            }
        } catch (Exception e) {
            LOGGER.error("How did I?! Uuuughh! Fatal error parsing supporters JSON, keeping old cache", e);
        }
    }

    /** Returns the value, or throws if it's longer than the configured limit. */
    private static String validateJsonString(String value, String fieldName) {
        int maxLength = 1000;
        try {
            maxLength = TwilightConfig.MAX_JSON_FIELD_LENGTH.get();
        } catch (Exception ignored) {
            // config not loaded yet, keep the default
        }

        if (value != null && value.length() > maxLength) {
            throw new IllegalArgumentException("JSON field '" + fieldName + "' too long: " + value.length() + " (max "
                    + maxLength + ")");
        }
        return value;
    }

    private static Set<String> jsonArrayToSet(JsonArray array) {
        Set<String> set = new HashSet<>();
        if (array != null) {
            int maxSize = 500;
            try {
                maxSize = TwilightConfig.MAX_COSMETIC_LIST_SIZE.get();
            } catch (Exception ignored) {
                // config not loaded yet, keep the default
            }

            if (array.size() > maxSize) {
                LOGGER.error("Or, what. Cosmetic array too large: {} items (max {})", array.size(), maxSize);
                return set;
            }
            for (JsonElement element : array) {
                String value = element.getAsString();
                set.add(validateJsonString(value, "array element"));
            }
        }
        return set;
    }

    /** Whether the UUID is in the supporter list (with or without an active tier). */
    public static boolean isSupporter(String uuid) {
        return supporterCache.get().containsKey(uuid);
    }

    public static Optional<SupporterData> getSupporterData(String uuid) {
        return Optional.ofNullable(supporterCache.get().get(uuid));
    }

    /** A snapshot of every supporter, for admin commands. */
    public static Collection<SupporterData> getAllSupporters() {
        return new ArrayList<>(supporterCache.get().values());
    }

    /** Refetches even if the cache is still fresh. */
    public static CompletableFuture<Void> forceRefresh() {
        lastFetchTime = 0;
        return fetchSupporters();
    }
}
