package service;

import model.Student;

import java.util.*;

/**
 * Servicio de analítica de estudio y cálculo de métricas avanzadas (Seguridad, Dominio por Módulo y Cobertura).
 * Ubicación: src/service/StudyAnalytics.java
 */
public class StudyAnalytics {

    /** C1 is certainty (+2/-3); C2 and C3 are uncertain answers (+1/-1). */
    public static double calculateCbmPoints(Map<String, Boolean> userResults, Map<String, String> userCbmLevels) {
        if (userResults == null || userResults.isEmpty()) return 0.0;
        double pts = 0.0;
        for (Map.Entry<String, Boolean> entry : userResults.entrySet()) {
            String qId = entry.getKey();
            if (entry.getValue() == null) continue;
            boolean isCorrect = entry.getValue();
            String cbm = (userCbmLevels != null) ? userCbmLevels.getOrDefault(qId, "C1") : "C1";

            if ("C1".equalsIgnoreCase(cbm)) {
                pts += isCorrect ? 2.0 : -3.0;
            } else if ("C2".equalsIgnoreCase(cbm) || "C3".equalsIgnoreCase(cbm)) {
                pts += isCorrect ? 1.0 : -1.0;
            } else {
                throw new IllegalArgumentException("Nivel CBM no válido para " + qId + ": " + cbm);
            }
        }
        return pts;
    }

    /** Maps the documented per-answer range [-3, +2] to a 0-10 module score. */
    public static double calculateCbmRealKnowledgeScore(Map<String, Boolean> userResults, Map<String, String> userCbmLevels) {
        int total = 0;
        if (userResults != null) {
            for (Boolean result : userResults.values()) if (result != null) total++;
        }
        if (total == 0) return 0.0;
        double normalized = ((calculateCbmPoints(userResults, userCbmLevels) + (3.0 * total))
            / (5.0 * total)) * 10.0;
        return Math.max(0.0, Math.min(10.0, normalized));
    }

    /**
     * Calcula la cobertura del plan actual basada en preguntas únicas respondidas.
     */
    public static double calculateRealCycleCoverage(Student student) {
        if (student == null || student.getUserAnswers() == null) return 0.0;
        int totalQuestions = AssetLoader.countAllQuestions();
        if (totalQuestions <= 0) return 0.0;
        int uniqueAnswered = 0;
        for (String questionId : student.getUserAnswers().keySet()) {
            for (model.ModuleInfo module : ModuleCatalog.getModules()) {
                if (AssetLoader.questionBelongsToModule(questionId, module.getId())) {
                    uniqueAnswered++;
                    break;
                }
            }
        }
        double percentage = ((double) uniqueAnswered / totalQuestions) * 100.0;
        return Math.min(100.0, percentage);
    }

    /**
     * Devuelve una barra de progreso ASCII de 20 segmentos.
     */
    public static String getProgressBar20Segments(double percentage) {
        int bars = (int) Math.round((percentage / 100.0) * 20.0);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 20; i++) {
            if (i < bars) sb.append("#");
            else sb.append("-");
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * Calcula la puntuación del radar para cada módulo (0.0 a 10.0).
     */
    public static Map<String, Double> calculateRadarScores(Student student) {
        Map<String, Double> scores = new LinkedHashMap<>();
        if (student == null) return scores;

        for (model.ModuleInfo module : ModuleCatalog.getModules()) {
            double avg = student.getModuleAverage(module.getId());
            scores.put(module.getId(), avg);
        }
        return scores;
    }

    /**
     * Devuelve el título de rango del estudiante según su nota media global.
     */
    public static String getStudentRankTitle(double globalAverage) {
        if (globalAverage >= 9.0) return "Maestría del Plan de Estudios";
        if (globalAverage >= 7.5) return "Desempeño avanzado";
        if (globalAverage >= 5.0) return "Dominio en Desarrollo";
        return "En Formación";
    }
}
