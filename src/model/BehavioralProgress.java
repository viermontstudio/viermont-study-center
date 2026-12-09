package model;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class BehavioralProgress {

    private Set<String> unlockedBadgeIds = new LinkedHashSet<>();
    private Set<String> correctedQuestionIds = new LinkedHashSet<>();
    private Set<String> dailyQuestionIds = new LinkedHashSet<>();
    private Map<String, Integer> retriesAfterFailureByUnit = new LinkedHashMap<>();
    private int confidentAnswerStreak;
    private int studyStreakDays;
    private int earlyStudyStreakDays;
    private String dailyQuestionDate;
    private String lastStudyDate;
    private String lastEarlyStudyDate;

    public Set<String> getUnlockedBadgeIds() {
        return Collections.unmodifiableSet(unlockedBadgeIds);
    }

    public boolean hasBadge(String badgeId) {
        return unlockedBadgeIds.contains(badgeId);
    }

    public boolean unlockBadge(String badgeId) {
        if (badgeId == null || badgeId.isBlank()) {
            throw new IllegalArgumentException("El identificador de insignia no puede estar vacío.");
        }
        return unlockedBadgeIds.add(badgeId);
    }

    public Set<String> getCorrectedQuestionIds() {
        return correctedQuestionIds;
    }

    public Set<String> getDailyQuestionIds() {
        return dailyQuestionIds;
    }

    public Map<String, Integer> getRetriesAfterFailureByUnit() {
        return retriesAfterFailureByUnit;
    }

    public int getConfidentAnswerStreak() {
        return confidentAnswerStreak;
    }

    public void setConfidentAnswerStreak(int confidentAnswerStreak) {
        this.confidentAnswerStreak = confidentAnswerStreak;
    }

    public int getStudyStreakDays() {
        return studyStreakDays;
    }

    public void setStudyStreakDays(int studyStreakDays) {
        this.studyStreakDays = studyStreakDays;
    }

    public int getEarlyStudyStreakDays() {
        return earlyStudyStreakDays;
    }

    public void setEarlyStudyStreakDays(int earlyStudyStreakDays) {
        this.earlyStudyStreakDays = earlyStudyStreakDays;
    }

    public String getDailyQuestionDate() {
        return dailyQuestionDate;
    }

    public void setDailyQuestionDate(String dailyQuestionDate) {
        this.dailyQuestionDate = dailyQuestionDate;
    }

    public String getLastStudyDate() {
        return lastStudyDate;
    }

    public void setLastStudyDate(String lastStudyDate) {
        this.lastStudyDate = lastStudyDate;
    }

    public String getLastEarlyStudyDate() {
        return lastEarlyStudyDate;
    }

    public void setLastEarlyStudyDate(String lastEarlyStudyDate) {
        this.lastEarlyStudyDate = lastEarlyStudyDate;
    }

    public void validate() {
        if (unlockedBadgeIds == null || correctedQuestionIds == null || dailyQuestionIds == null
            || retriesAfterFailureByUnit == null) {
            throw new IllegalArgumentException("Faltan colecciones del progreso conductual.");
        }
        if (confidentAnswerStreak < 0 || studyStreakDays < 0 || earlyStudyStreakDays < 0) {
            throw new IllegalArgumentException("Hay contadores conductuales negativos.");
        }
        validateDate(dailyQuestionDate);
        validateDate(lastStudyDate);
        validateDate(lastEarlyStudyDate);
        if (dailyQuestionDate == null && !dailyQuestionIds.isEmpty()) {
            throw new IllegalArgumentException("Hay preguntas diarias sin fecha asociada.");
        }
        if ((lastStudyDate == null) != (studyStreakDays == 0)
            || (lastEarlyStudyDate == null) != (earlyStudyStreakDays == 0)) {
            throw new IllegalArgumentException("Las rachas conductuales no coinciden con sus fechas.");
        }
        for (String id : unlockedBadgeIds) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Hay un identificador de insignia vacío.");
            }
        }
        for (String id : correctedQuestionIds) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Hay un identificador de pregunta corregida vacío.");
            }
        }
        for (String id : dailyQuestionIds) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Hay un identificador de pregunta diaria vacío.");
            }
        }
        for (Map.Entry<String, Integer> entry : retriesAfterFailureByUnit.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()
                || entry.getValue() == null || entry.getValue() < 0) {
                throw new IllegalArgumentException("Hay un contador de reintentos de UT inválido.");
            }
        }
    }

    private static void validateDate(String value) {
        if (value != null) LocalDate.parse(value);
    }
}
