package service;

import model.BehavioralProgress;
import model.Student;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;

public final class BehavioralBadgeManager {

    private static final int[] STREAK_MILESTONES = {7, 15, 30, 60, 90, 180, 365};

    private BehavioralBadgeManager() {
    }

    public static void recordAnswer(Student student, String questionId, boolean correct,
                                    String confidence, boolean fixedOnSecondAttempt, long timestamp) {
        Objects.requireNonNull(student, "El estudiante no puede ser null.");
        if (questionId == null || questionId.isBlank()) {
            throw new IllegalArgumentException("El identificador de pregunta no puede estar vacío.");
        }

        BehavioralProgress progress = student.getBehavioralProgress();
        boolean certainCorrect = correct && "C1".equalsIgnoreCase(confidence);
        progress.setConfidentAnswerStreak(
            certainCorrect ? progress.getConfidentAnswerStreak() + 1 : 0);
        if (progress.getConfidentAnswerStreak() >= 20) {
            unlock(progress, "FRANCOTIRADOR");
        }

        if (fixedOnSecondAttempt && progress.getCorrectedQuestionIds().add(questionId)
            && progress.getCorrectedQuestionIds().size() >= 20) {
            unlock(progress, "CAZADOR_BUGS");
        }

        LocalDate answerDate = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate();
        String dateKey = answerDate.toString();
        if (!dateKey.equals(progress.getDailyQuestionDate())) {
            progress.setDailyQuestionDate(dateKey);
            progress.getDailyQuestionIds().clear();
        }
        progress.getDailyQuestionIds().add(questionId);
        if (progress.getDailyQuestionIds().size() >= 100) {
            unlock(progress, "CENTENARIO");
        }
    }

    public static void recordSession(Student student, long startedAtMillis, long elapsedMillis,
                                     int answeredCount, int correctCount,
                                     boolean completed, boolean hadCertainFailure,
                                     double previousModuleScore, double updatedModuleScore,
                                     Map<String, Double> unitScores) {
        Objects.requireNonNull(student, "El estudiante no puede ser null.");
        if (answeredCount <= 0) return;

        BehavioralProgress progress = student.getBehavioralProgress();
        double accuracy = (double) correctCount / answeredCount;
        LocalDateTime start = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(startedAtMillis), ZoneId.systemDefault());

        if (start.getHour() < 6 && accuracy > 0.80) {
            unlock(progress, "AVE_NOCTURNA");
        }
        if (elapsedMillis >= 0 && elapsedMillis / 1000.0 / answeredCount < 15.0 && accuracy >= 0.90) {
            unlock(progress, "VELOCISTA_CODIGO");
        }
        if (previousModuleScore > 8.0 && updatedModuleScore < 1.0 && hadCertainFailure) {
            unlock(progress, "ANGEL_CAIDO");
        }
        if (previousModuleScore < 1.0 && updatedModuleScore > 8.0) {
            unlock(progress, "FENIX");
        }

        evaluateModuleAchievements(student);

        if (!completed) return;

        recordUnitRetries(progress, unitScores);
        unlock(progress, "PRIMEROS_PASOS");
        if (answeredCount >= 30 && correctCount == answeredCount) {
            unlock(progress, "SESION_PERFECTA");
        }

        LocalDate studyDate = start.toLocalDate();
        int dailyStreak = advanceStreak(progress.getLastStudyDate(),
            progress.getStudyStreakDays(), studyDate);
        progress.setLastStudyDate(studyDate.toString());
        progress.setStudyStreakDays(dailyStreak);
        for (int milestone : STREAK_MILESTONES) {
            if (dailyStreak >= milestone) {
                unlock(progress, "RACHA_" + milestone + "_DIAS");
            }
        }

        if (start.getHour() >= 6 && start.getHour() < 9) {
            int morningStreak = advanceStreak(progress.getLastEarlyStudyDate(),
                progress.getEarlyStudyStreakDays(), studyDate);
            progress.setLastEarlyStudyDate(studyDate.toString());
            progress.setEarlyStudyStreakDays(morningStreak);
            if (morningStreak >= 7) {
                unlock(progress, "MADRUGADOR");
            }
        }
    }

    public static void reconcileModuleAchievements(Student student) {
        Objects.requireNonNull(student, "El estudiante no puede ser null.");
        evaluateModuleAchievements(student);
    }

    private static void recordUnitRetries(BehavioralProgress progress, Map<String, Double> unitScores) {
        if (unitScores == null) return;
        for (Map.Entry<String, Double> entry : unitScores.entrySet()) {
            String unitKey = entry.getKey();
            Double score = entry.getValue();
            if (unitKey == null || unitKey.isBlank() || score == null || !Double.isFinite(score)) continue;

            Integer retries = progress.getRetriesAfterFailureByUnit().get(unitKey);
            if (retries == null) {
                if (score < 5.0) {
                    progress.getRetriesAfterFailureByUnit().put(unitKey, 0);
                }
            } else {
                int completedRetries = retries + 1;
                if (completedRetries >= 5) {
                    unlock(progress, "PERSEVERANTE");
                    progress.getRetriesAfterFailureByUnit().remove(unitKey);
                } else {
                    progress.getRetriesAfterFailureByUnit().put(unitKey, completedRetries);
                }
            }
        }
    }

    private static int advanceStreak(String lastDateValue, int currentStreak, LocalDate today) {
        if (lastDateValue == null) return 1;
        LocalDate lastDate = LocalDate.parse(lastDateValue);
        if (lastDate.equals(today)) return currentStreak;
        return ChronoUnit.DAYS.between(lastDate, today) == 1 ? currentStreak + 1 : 1;
    }

    private static void evaluateModuleAchievements(Student student) {
        BadgeManager.ModuleProgress dataAccess = student.findModuleProgress("AD");
        BadgeManager.ModuleProgress interfaces = student.findModuleProgress("DI");
        if (ModuleCatalog.containsCode("AD") && ModuleCatalog.containsCode("DI")
            && dataAccess != null && dataAccess.getCurrentLevel() == 6
            && interfaces != null && interfaces.getCurrentLevel() == 6) {
            unlock(student.getBehavioralProgress(), "ARQUITECTO_FULLSTACK");
        }

        int advancedModules = 0;
        for (model.ModuleInfo module : ModuleCatalog.getModules()) {
            BadgeManager.ModuleProgress progress = student.findModuleProgress(module.getId());
            if (progress != null && progress.getCurrentLevel() == 6) advancedModules++;
        }
        if (advancedModules >= 5) {
            unlock(student.getBehavioralProgress(), "MULTIDISCIPLINAR");
        }

        BadgeManager.ModuleProgress systems = student.findModuleProgress("SI");
        BadgeManager.ModuleProgress programming = student.findModuleProgress("PR");
        if (ModuleCatalog.containsCode("SI") && ModuleCatalog.containsCode("PR")
            && systems != null && systems.getCurrentLevel() == 6
            && programming != null && programming.getCurrentLevel() == 6) {
            unlock(student.getBehavioralProgress(), "ALIANZA_SISTEMAS_CODIGO");
        }
    }

    private static void unlock(BehavioralProgress progress, String badgeId) {
        progress.unlockBadge(badgeId);
    }
}
