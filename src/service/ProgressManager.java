package service;

import model.Student;
import model.UserAnswer;
import service.BadgeManager.GenderProfile;
import service.BadgeManager.ModuleProgress;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * ProgressManager.java — Gestor de Persistencia Local (progress.json).
 * Utiliza char Q = '"' e impresiones seguras por línea para evitar errores de comilla no cerrada.
 * 
 * Ubicación en proyecto: src/service/ProgressManager.java
 */
public class ProgressManager {

    private static final char Q = '"';
    private final File progressFile;

    public ProgressManager(String filePath) {
        this.progressFile = new File(filePath);
    }

    public Student loadProgress() {
        if (!progressFile.exists()) {
            return new Student("STU-001", "Estudiante DAM", "estudiante@dam.edu", GenderProfile.NEUTRO);
        }

        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(progressFile), StandardCharsets.UTF_8)) {
            StringBuilder sb = new StringBuilder();
            char[] buffer = new char[1024];
            int charsRead;
            while ((charsRead = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, charsRead);
            }
            return parseStudentFromJson(sb.toString());
        } catch (Exception e) {
            System.err.println("[WARN] Error al leer progress.json: " + e.getMessage());
            return new Student("STU-001", "Estudiante DAM", "estudiante@dam.edu", GenderProfile.NEUTRO);
        }
    }

    public boolean saveProgress(Student student) {
        try {
            File parentDir = progressFile.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }

            String jsonOutput = formatStudentToJson(student);
            try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(progressFile), StandardCharsets.UTF_8)) {
                writer.write(jsonOutput);
                writer.flush();
            }
            return true;
        } catch (IOException e) {
            System.err.println("[ERROR] No se pudo guardar progress.json: " + e.getMessage());
            return false;
        }
    }

    private String formatStudentToJson(Student student) {
        StringBuilder json = new StringBuilder();
        json.append("{").append('\n');
        json.append("  ").append(Q).append("id").append(Q).append(": ").append(Q).append(student.getId()).append(Q).append(",").append('\n');
        json.append("  ").append(Q).append("name").append(Q).append(": ").append(Q).append(student.getName()).append(Q).append(",").append('\n');
        json.append("  ").append(Q).append("email").append(Q).append(": ").append(Q).append(student.getEmail()).append(Q).append(",").append('\n');
        json.append("  ").append(Q).append("genderProfile").append(Q).append(": ").append(Q).append(student.getGenderProfile().name()).append(Q).append(",").append('\n');
        
        // Módulos
        json.append("  ").append(Q).append("modules").append(Q).append(": {").append('\n');
        Map<String, ModuleProgress> map = student.getModuleProgressMap();
        int count = 0;
        for (Map.Entry<String, ModuleProgress> entry : map.entrySet()) {
            count++;
            ModuleProgress mp = entry.getValue();
            json.append("    ").append(Q).append(entry.getKey()).append(Q).append(": {").append('\n');
            json.append("      ").append(Q).append("timesExposed").append(Q).append(": ").append(mp.getTimesExposed()).append(",").append('\n');
            json.append("      ").append(Q).append("maturityScore").append(Q).append(": ").append(String.format(Locale.US, "%.4f", mp.getMaturityScore())).append(",").append('\n');
            json.append("      ").append(Q).append("currentLevel").append(Q).append(": ").append(mp.getCurrentLevel()).append(",").append('\n');
            json.append("      ").append(Q).append("unlockedBadges").append(Q).append(": ").append(mp.getUnlockedBadges().toString()).append('\n');
            if (count < map.size()) {
                json.append("    },").append('\n');
            } else {
                json.append("    }").append('\n');
            }
        }
        json.append("  },").append('\n');

        // Respuestas
        json.append("  ").append(Q).append("userAnswers").append(Q).append(": {").append('\n');
        Map<String, UserAnswer> ansMap = student.getUserAnswers();
        int aCount = 0;
        for (Map.Entry<String, UserAnswer> entry : ansMap.entrySet()) {
            aCount++;
            UserAnswer ua = entry.getValue();
            json.append("    ").append(Q).append(entry.getKey()).append(Q).append(": {").append('\n');
            json.append("      ").append(Q).append("questionId").append(Q).append(": ").append(Q).append(ua.getQuestionId()).append(Q).append(",").append('\n');
            json.append("      ").append(Q).append("timesExposed").append(Q).append(": ").append(ua.getTimesExposed()).append(",").append('\n');
            json.append("      ").append(Q).append("timesCorrect").append(Q).append(": ").append(ua.getTimesCorrect()).append(",").append('\n');
            json.append("      ").append(Q).append("timesIncorrect").append(Q).append(": ").append(ua.getTimesIncorrect()).append(",").append('\n');
            json.append("      ").append(Q).append("lastCbmLevel").append(Q).append(": ").append(Q).append(ua.getLastCbmLevel() != null ? ua.getLastCbmLevel() : "C1").append(Q).append(",").append('\n');
            json.append("      ").append(Q).append("lastSeenTimestamp").append(Q).append(": ").append(ua.getLastSeenTimestamp()).append('\n');
            if (aCount < ansMap.size()) {
                json.append("    },").append('\n');
            } else {
                json.append("    }").append('\n');
            }
        }
        json.append("  }").append('\n');
        json.append("}").append('\n');
        return json.toString();
    }

    private Student parseStudentFromJson(String json) {
        String id = extractJsonField(json, "id", "STU-001");
        String name = extractJsonField(json, "name", "Estudiante DAM");
        String email = extractJsonField(json, "email", "estudiante@dam.edu");
        String genderStr = extractJsonField(json, "genderProfile", "NEUTRO");
        
        GenderProfile profile;
        try {
            profile = GenderProfile.valueOf(genderStr);
        } catch (Exception e) {
            profile = GenderProfile.NEUTRO;
        }

        Student student = new Student(id, name, email, profile);
        
        for (String code : student.getModuleProgressMap().keySet()) {
            String searchPattern = Q + code + Q;
            if (json.contains(searchPattern)) {
                int exposed = extractJsonInt(json, code, "timesExposed", 0);
                double score = extractJsonDouble(json, code, "maturityScore", 0.0);
                student.getModuleProgress(code).updateScore(exposed, score);
            }
        }

        return student;
    }

    private String extractJsonField(String json, String key, String defaultVal) {
        String target = Q + key + Q + ": " + Q;
        int idx = json.indexOf(target);
        if (idx == -1) return defaultVal;
        int start = idx + target.length();
        int end = json.indexOf(Q, start);
        return (end != -1) ? json.substring(start, end) : defaultVal;
    }

    private int extractJsonInt(String json, String module, String key, int defaultVal) {
        String modulePattern = Q + module + Q;
        int modIdx = json.indexOf(modulePattern);
        if (modIdx == -1) return defaultVal;
        String target = Q + key + Q + ": ";
        int idx = json.indexOf(target, modIdx);
        if (idx == -1) return defaultVal;
        int start = idx + target.length();
        int end = json.indexOf(",", start);
        if (end == -1) end = json.indexOf("}", start);
        try {
            return Integer.parseInt(json.substring(start, end).trim());
        } catch (Exception e) {
            return defaultVal;
        }
    }

    private double extractJsonDouble(String json, String module, String key, double defaultVal) {
        String modulePattern = Q + module + Q;
        int modIdx = json.indexOf(modulePattern);
        if (modIdx == -1) return defaultVal;
        String target = Q + key + Q + ": ";
        int idx = json.indexOf(target, modIdx);
        if (idx == -1) return defaultVal;
        int start = idx + target.length();
        int end = json.indexOf(",", start);
        if (end == -1) end = json.indexOf("}", start);
        try {
            return Double.parseDouble(json.substring(start, end).trim());
        } catch (Exception e) {
            return defaultVal;
        }
    }
}
