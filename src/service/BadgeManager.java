package service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ui.StatsUI;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * BadgeManager.java — Estándar Oficial de Gamificación v6.3 (Total 100 Insignias)
 * Ubicación en proyecto: src/service/BadgeManager.java
 */
public class BadgeManager {

    public enum ProgressState {
        UNEXPLORED,
        VALID,
        INVALID_DATA
    }

    public enum GenderProfile {
        MASCULINO,
        FEMENINO,
        NEUTRO
    }

    public static class ModuleProgress {
        private final String moduleCode;
        private int timesExposed;
        private double maturityScore;
        private int currentLevel;
        private final Set<Integer> unlockedBadges = new HashSet<>();

        public ModuleProgress(String moduleCode) {
            this.moduleCode = moduleCode;
            this.timesExposed = 0;
            this.maturityScore = 0.0;
            this.currentLevel = 0;
        }

        public String getModuleCode() { return moduleCode; }
        public int getTimesExposed() { return timesExposed; }
        public double getMaturityScore() { return maturityScore; }
        public int getCurrentLevel() { return currentLevel; }
        public Set<Integer> getUnlockedBadges() { return Collections.unmodifiableSet(unlockedBadges); }
        public ProgressState getProgressState() {
            if (timesExposed < 0 || !Double.isFinite(maturityScore)
                || maturityScore < 0.0 || maturityScore > 10.0) {
                return ProgressState.INVALID_DATA;
            }
            return timesExposed == 0 ? ProgressState.UNEXPLORED : ProgressState.VALID;
        }

        public void unlockBadge(int level) {
            if (level >= 1 && level <= 6) {
                unlockedBadges.add(level);
            }
        }

        public void updateScore(int timesExposed, double maturityScore) {
            this.timesExposed = timesExposed;
            this.maturityScore = maturityScore;
            if (getProgressState() == ProgressState.INVALID_DATA) {
                this.currentLevel = -1;
                return;
            }
            int newLevel = calculateLevel(timesExposed, maturityScore);

            if (newLevel > this.currentLevel) {
                if (newLevel == 6) {
                    for (int l = 1; l <= 6; l++) {
                        unlockBadge(l);
                    }
                } else if (newLevel >= 1 && newLevel <= 5) {
                    unlockBadge(newLevel);
                }
                this.currentLevel = newLevel;
            } else if (newLevel < this.currentLevel) {
                this.currentLevel = newLevel;
            }
        }
    }

    public static int calculateLevel(int timesExposed, double puntuacionMadurez) {
        if (timesExposed < 0 || !Double.isFinite(puntuacionMadurez)
            || puntuacionMadurez < 0.0 || puntuacionMadurez > 10.0) {
            return -1;
        }
        if (timesExposed == 0) return puntuacionMadurez == 0.0 ? 0 : -1;
        if (puntuacionMadurez < 2.0) return 0;
        if (puntuacionMadurez < 3.5) return 1;
        if (puntuacionMadurez < 5.0) return 2;
        if (puntuacionMadurez < 6.5) return 3;
        if (puntuacionMadurez < 8.0) return 4;
        if (puntuacionMadurez < 10.0) return 5;
        return 6;
    }

    private static final JsonObject BADGE_CONFIG = loadBadgeConfig();

    private static JsonObject loadBadgeConfig() {
        try {
            Path configPath = locateBadgeConfig();
            try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
                JsonObject config = JsonParser.parseReader(reader).getAsJsonObject();
                JsonObject modules = config.getAsJsonObject("modules");
                JsonObject titles = config.getAsJsonObject("badge_titles");
                JsonObject defaultTitles = config.getAsJsonObject("default_badge_titles");
                JsonObject globalTitles = config.getAsJsonObject("global_titles");
                JsonObject defaultGlobalTitles = config.getAsJsonObject("default_global_titles");
                JsonObject behavioralBadges = config.getAsJsonObject("behavioral_badges");
                if (modules == null || titles == null || defaultTitles == null
                    || globalTitles == null || defaultGlobalTitles == null || behavioralBadges == null) {
                    throw new IllegalArgumentException("Faltan módulos o títulos en BadgesConfig.json.");
                }
                int expectedBadgeCount = modules.size() * 6 + behavioralBadges.size() + 1;
                if (!config.has("total_badges") || config.get("total_badges").getAsInt() != expectedBadgeCount) {
                    throw new IllegalArgumentException("El total de insignias no coincide con los catálogos configurados.");
                }
                for (String moduleCode : modules.keySet()) {
                    JsonObject moduleTitles = titles.getAsJsonObject(moduleCode);
                    if (moduleTitles == null) {
                        throw new IllegalArgumentException("No hay títulos configurados para " + moduleCode + ".");
                    }
                    for (int level = 1; level <= 6; level++) {
                        JsonObject variants = moduleTitles.getAsJsonObject(Integer.toString(level));
                        if (variants == null) {
                            throw new IllegalArgumentException(
                                "Faltan títulos de nivel " + level + " para " + moduleCode + ".");
                        }
                        for (GenderProfile profile : GenderProfile.values()) {
                            if (!variants.has(profile.name()) || variants.get(profile.name()).isJsonNull()
                                || variants.get(profile.name()).getAsString().isBlank()) {
                                throw new IllegalArgumentException("Falta el título " + profile.name()
                                    + " para " + moduleCode + " nivel " + level + ".");
                            }
                        }
                    }
                }
                for (int level = 1; level <= 6; level++) {
                    JsonObject variants = defaultTitles.getAsJsonObject(Integer.toString(level));
                    if (variants == null) {
                        throw new IllegalArgumentException("Faltan títulos genéricos de nivel " + level + ".");
                    }
                    for (GenderProfile profile : GenderProfile.values()) {
                        if (!variants.has(profile.name()) || variants.get(profile.name()).isJsonNull()
                            || variants.get(profile.name()).getAsString().isBlank()) {
                            throw new IllegalArgumentException("Falta el título genérico " + profile.name()
                                + " de nivel " + level + ".");
                        }
                    }
                }
                for (String badgeId : behavioralBadges.keySet()) {
                    JsonObject badge = behavioralBadges.getAsJsonObject(badgeId);
                    if (badge == null || !badge.has("title") || badge.get("title").isJsonNull()
                        || badge.get("title").getAsString().isBlank()) {
                        throw new IllegalArgumentException("Falta el título conductual " + badgeId + ".");
                    }
                }
                for (GenderProfile profile : GenderProfile.values()) {
                    if (!globalTitles.has(profile.name()) || globalTitles.get(profile.name()).isJsonNull()
                        || globalTitles.get(profile.name()).getAsString().isBlank()) {
                        throw new IllegalArgumentException("Falta el título global " + profile.name() + ".");
                    }
                    if (!defaultGlobalTitles.has(profile.name())
                        || defaultGlobalTitles.get(profile.name()).isJsonNull()
                        || defaultGlobalTitles.get(profile.name()).getAsString().isBlank()) {
                        throw new IllegalArgumentException("Falta el título global genérico " + profile.name() + ".");
                    }
                }
                return config;
            }
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar el catálogo de insignias: " + e.getMessage(), e);
        }
    }

    private static Path locateBadgeConfig() throws Exception {
        Path workingDirectory = Paths.get(System.getProperty("user.dir"));
        Path[] candidates = {
            workingDirectory.resolve(Paths.get("src", "data", "BadgesConfig.json")),
            workingDirectory.resolve(Paths.get("data", "BadgesConfig.json"))
        };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) return candidate;
        }

        Path classesLocation = Paths.get(BadgeManager.class.getProtectionDomain()
            .getCodeSource().getLocation().toURI());
        if (Files.isDirectory(classesLocation) && classesLocation.getParent() != null) {
            Path candidate = classesLocation.getParent().resolve(
                Paths.get("src", "data", "BadgesConfig.json"));
            if (Files.isRegularFile(candidate)) return candidate;
        }
        throw new IOException("No se encontró src/data/BadgesConfig.json.");
    }
    public static String getBadgeTitle(String moduleCode, int level, GenderProfile profile) {
        if (level < 0) return "Datos inválidos";
        if (level == 0) {
            return "Inexplorado";
        }
        if (level > 6) {
            throw new IllegalArgumentException("Nivel de insignia fuera de rango: " + level);
        }
        Objects.requireNonNull(moduleCode, "El código del módulo no puede ser null.");
        Objects.requireNonNull(profile, "El perfil de género no puede ser null.");
        JsonObject moduleTitles = findConfiguredModuleTitles(moduleCode);
        JsonObject variants = moduleTitles == null
            ? BADGE_CONFIG.getAsJsonObject("default_badge_titles").getAsJsonObject(Integer.toString(level))
            : moduleTitles.getAsJsonObject(Integer.toString(level));
        if (variants == null || !variants.has(profile.name())) {
            throw new IllegalStateException(
                "No hay título configurado para " + moduleCode + ", nivel " + level + ", perfil " + profile + ".");
        }
        String rankTitle = variants.get(profile.name()).getAsString();
        return rankTitle;
    }

    public static String getGlobalBadgeTitle(GenderProfile profile) {
        Objects.requireNonNull(profile, "El perfil de género no puede ser null.");
        if (ModuleCatalog.getModules().isEmpty()) {
            return BADGE_CONFIG.getAsJsonObject("default_global_titles")
                .get(profile.name()).getAsString();
        }
        for (model.ModuleInfo module : ModuleCatalog.getModules()) {
            if (findConfiguredModuleTitles(module.getId()) == null) {
                return BADGE_CONFIG.getAsJsonObject("default_global_titles")
                    .get(profile.name()).getAsString();
            }
        }
        return BADGE_CONFIG.getAsJsonObject("global_titles").get(profile.name()).getAsString();
    }

    private static JsonObject findConfiguredModuleTitles(String moduleCode) {
        JsonObject titles = BADGE_CONFIG.getAsJsonObject("badge_titles");
        JsonObject moduleTitles = titles.getAsJsonObject(moduleCode);
        if (moduleTitles != null) return moduleTitles;
        String normalizedCode = AssetLoader.normalizeModuleCode(moduleCode);
        for (String configuredCode : titles.keySet()) {
            if (normalizedCode.equals(AssetLoader.normalizeModuleCode(configuredCode))) {
                return titles.getAsJsonObject(configuredCode);
            }
        }
        return null;
    }

    public static String getBehavioralBadgeTitle(String badgeId) {
        Objects.requireNonNull(badgeId, "El identificador de insignia no puede ser null.");
        JsonObject badge = BADGE_CONFIG.getAsJsonObject("behavioral_badges").getAsJsonObject(badgeId);
        if (badge == null) {
            throw new IllegalArgumentException("No hay título configurado para la insignia " + badgeId + ".");
        }
        return badge.get("title").getAsString();
    }

    public static int getBehavioralBadgeCount() {
        int count = 0;
        for (String badgeId : BADGE_CONFIG.getAsJsonObject("behavioral_badges").keySet()) {
            if (isBehavioralBadgeAvailable(badgeId)) count++;
        }
        return count;
    }

    public static boolean isBehavioralBadgeAvailable(String badgeId) {
        if (!BADGE_CONFIG.getAsJsonObject("behavioral_badges").has(badgeId)) return false;
        if ("ARQUITECTO_FULLSTACK".equals(badgeId)) {
            return ModuleCatalog.containsCode("AD") && ModuleCatalog.containsCode("DI");
        }
        if ("ALIANZA_SISTEMAS_CODIGO".equals(badgeId)) {
            return ModuleCatalog.containsCode("SI") && ModuleCatalog.containsCode("PR");
        }
        if ("MULTIDISCIPLINAR".equals(badgeId)) {
            return ModuleCatalog.getModules().size() >= 5;
        }
        return true;
    }

    public static int getTotalBadgeCount() {
        return ModuleCatalog.getModules().size() * 6 + getBehavioralBadgeCount() + 1;
    }

    public static String formatConsoleBadgeString(ModuleProgress progress, GenderProfile profile) {
        int lvl = progress.getCurrentLevel();
        String code = progress.getModuleCode();
        String fullName = StatsUI.getModuleName(code);
        if (lvl == 0) {
            String status = progress.getProgressState() == ProgressState.UNEXPLORED
                ? "Nivel 0 — Inexplorado, sin insignia"
                : "Nivel 0 — Por debajo del mínimo, sin insignia";
            return String.format("  %-26s %s", fullName, status);
        }
        String badgeTitle = getBadgeTitle(code, lvl, profile);
        String badgeLabel = lvl == 6 ? "Insignia 6 — Legendaria: " : "Insignia " + lvl + ": ";
        return String.format("  %-26s %s%s (Nota: %.2f)",
            fullName, badgeLabel, badgeTitle, progress.getMaturityScore());
    }
}
