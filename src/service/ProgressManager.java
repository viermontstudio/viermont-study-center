package service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import model.BehavioralProgress;
import model.Student;
import model.UserAnswer;
import service.BadgeManager.GenderProfile;
import service.BadgeManager.ModuleProgress;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class ProgressManager {

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final File progressFile;

    public ProgressManager(String filePath) {
        this.progressFile = new File(filePath);
    }

    public Student loadProgress() {
        if (!progressFile.exists()) {
            return new Student("STU-001", "Estudiante", "", GenderProfile.NEUTRO);
        }

        try {
            String json = Files.readString(progressFile.toPath(), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();

            String id = getString(root, "id", "STU-001");
            String name = getString(root, "name", "Estudiante");
            String email = getString(root, "email", "");
            GenderProfile gender = parseGender(getString(root, "genderProfile", "NEUTRO"));
            Student student = new Student(id, name, email, gender);

            if (root.has("modules") && root.get("modules").isJsonObject()) {
                JsonObject modules = root.getAsJsonObject("modules");
                for (String code : modules.keySet()) {
                    if (!modules.get(code).isJsonObject()) continue;
                    JsonObject module = modules.getAsJsonObject(code);
                    int exposed = getInt(module, "timesExposed", 0);
                    double score = getDouble(module, "maturityScore", 0.0);
                    ModuleProgress progress = student.getModuleProgress(code);
                    progress.updateScore(exposed, score);

                    if (module.has("unlockedBadges") && module.get("unlockedBadges").isJsonArray()) {
                        module.getAsJsonArray("unlockedBadges").forEach(element -> {
                            if (element.isJsonPrimitive()) {
                                try {
                                    progress.unlockBadge(element.getAsInt());
                                } catch (Exception ignored) {}
                            }
                        });
                    }
                }
            }

            if (root.has("userAnswers") && root.get("userAnswers").isJsonObject()) {
                JsonObject answers = root.getAsJsonObject("userAnswers");
                for (String key : answers.keySet()) {
                    if (!answers.get(key).isJsonObject()) continue;
                    JsonObject answer = answers.getAsJsonObject(key);
                    String questionId = getString(answer, "questionId", key);
                    int exposed = getInt(answer, "timesExposed", 0);
                    int correct = getInt(answer, "timesCorrect", 0);
                    int incorrect = getInt(answer, "timesIncorrect", 0);
                    if (questionId.isBlank() || !questionId.equals(key)
                        || exposed < 0 || correct < 0 || incorrect < 0
                        || (long) correct + incorrect > exposed) {
                        throw new IllegalArgumentException(
                            "Datos de respuesta inconsistentes para la pregunta '" + key + "'.");
                    }

                    String lastCbmLevel = getString(answer, "lastCbmLevel", "C1");
                    if (!"C1".equals(lastCbmLevel) && !"C2".equals(lastCbmLevel)
                        && !"C3".equals(lastCbmLevel)) {
                        throw new IllegalArgumentException(
                            "Nivel CBM inválido para la pregunta '" + questionId + "'.");
                    }
                    UserAnswer ua = new UserAnswer(questionId);
                    ua.setTimesExposed(exposed);
                    ua.setTimesCorrect(correct);
                    ua.setTimesIncorrect(incorrect);
                    ua.setLastCbmLevel(lastCbmLevel);
                    ua.setLastSeenTimestamp(getLong(answer, "lastSeenTimestamp", System.currentTimeMillis()));
                    student.addUserAnswer(ua);
                }
            }
            if (root.has("behavioralProgress")) {
                if (!root.get("behavioralProgress").isJsonObject()) {
                    throw new IllegalArgumentException("behavioralProgress debe ser un objeto JSON.");
                }
                BehavioralProgress behavioralProgress =
                    gson.fromJson(root.getAsJsonObject("behavioralProgress"), BehavioralProgress.class);
                if (behavioralProgress == null) {
                    throw new IllegalArgumentException("No se pudo leer el progreso conductual.");
                }
                behavioralProgress.validate();
                for (String badgeId : behavioralProgress.getUnlockedBadgeIds()) {
                    BadgeManager.getBehavioralBadgeTitle(badgeId);
                }
                student.setBehavioralProgress(behavioralProgress);
            }
            BehavioralBadgeManager.reconcileModuleAchievements(student);
            return student;
        } catch (Exception e) {
            throw new IllegalStateException(
                "No se pudo leer el progreso existente en " + progressFile.getAbsolutePath()
                    + ". El archivo se conserva sin cambios para evitar sobrescribirlo.",
                e);
        }
    }

    public boolean saveProgress(Student student) {
        if (student == null) {
            System.err.println("[ERROR] No se puede guardar un estudiante nulo.");
            return false;
        }

        File tempFile = null;
        try {
            File parentDir = progressFile.getAbsoluteFile().getParentFile();
            if (parentDir != null && !parentDir.exists() && !parentDir.mkdirs()) {
                throw new IOException("No se pudo crear el directorio de progreso");
            }

            JsonObject root = new JsonObject();
            root.addProperty("id", student.getId());
            root.addProperty("name", student.getName());
            root.addProperty("email", student.getEmail());
            root.addProperty("genderProfile", student.getGenderProfile().name());

            JsonObject modules = new JsonObject();
            for (ModuleProgress progress : student.getModuleProgressMap().values()) {
                JsonObject module = new JsonObject();
                module.addProperty("timesExposed", progress.getTimesExposed());
                module.addProperty("maturityScore", progress.getMaturityScore());
                module.addProperty("currentLevel", progress.getCurrentLevel());
                module.add("unlockedBadges", gson.toJsonTree(progress.getUnlockedBadges()));
                modules.add(progress.getModuleCode(), module);
            }
            root.add("modules", modules);
            root.add("behavioralProgress", gson.toJsonTree(student.getBehavioralProgress()));

            JsonObject answers = new JsonObject();
            for (UserAnswer answer : student.getUserAnswers().values()) {
                JsonObject item = new JsonObject();
                item.addProperty("questionId", answer.getQuestionId());
                item.addProperty("timesExposed", answer.getTimesExposed());
                item.addProperty("timesCorrect", answer.getTimesCorrect());
                item.addProperty("timesIncorrect", answer.getTimesIncorrect());
                item.addProperty("lastCbmLevel",
                    answer.getLastCbmLevel() != null ? answer.getLastCbmLevel() : "C1");
                item.addProperty("lastSeenTimestamp", answer.getLastSeenTimestamp());
                answers.add(answer.getQuestionId(), item);
            }
            root.add("userAnswers", answers);

            tempFile = new File(progressFile.getAbsolutePath() + ".tmp");
            Files.writeString(tempFile.toPath(), gson.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tempFile.toPath(), progressFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile.toPath(), progressFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile.toPath());
                } catch (IOException cleanupError) {
                    e.addSuppressed(cleanupError);
                }
            }
            System.err.println("[ERROR] No se pudo guardar progress.json: " + e.getMessage());
            return false;
        }
    }

    private static GenderProfile parseGender(String value) {
        try {
            return GenderProfile.valueOf(value);
        } catch (Exception e) {
            System.err.println("[WARN] Perfil de género inválido en progress.json; se usará NEUTRO.");
            return GenderProfile.NEUTRO;
        }
    }

    private static String getString(JsonObject object, String key, String fallback) {
        if (!object.has(key) || object.get(key).isJsonNull()) return fallback;
        try {
            return object.get(key).getAsString();
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int getInt(JsonObject object, String key, int fallback) {
        if (!object.has(key)) return fallback;
        if (object.get(key).isJsonNull()) {
            warnInvalidValue(key);
            return -1;
        }
        try {
            return object.get(key).getAsBigDecimal().intValueExact();
        } catch (Exception e) {
            warnInvalidValue(key);
            return -1;
        }
    }

    private static long getLong(JsonObject object, String key, long fallback) {
        if (!object.has(key)) return fallback;
        if (object.get(key).isJsonNull()) {
            warnInvalidValue(key);
            return fallback;
        }
        try {
            return object.get(key).getAsLong();
        } catch (Exception e) {
            warnInvalidValue(key);
            return fallback;
        }
    }

    private static double getDouble(JsonObject object, String key, double fallback) {
        if (!object.has(key)) return fallback;
        if (object.get(key).isJsonNull()) {
            warnInvalidValue(key);
            return Double.NaN;
        }
        try {
            return object.get(key).getAsDouble();
        } catch (Exception e) {
            warnInvalidValue(key);
            return Double.NaN;
        }
    }

    private static void warnInvalidValue(String key) {
        System.err.println("[WARN] Valor inválido en progress.json: " + key);
    }
}
