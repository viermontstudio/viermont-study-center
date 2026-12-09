package model;

/**
 * Ficha de historial de progreso acumulado por ID unívoco de pregunta.
 * Permite al motor TestEngine clasificar la pregunta en 7 niveles de prioridad.
 * Ubicación: src/model/UserAnswer.java
 */
public class UserAnswer {
    private String questionId;
    private int timesExposed;
    private int timesCorrect;
    private int timesIncorrect;
    private String lastCbmLevel; // "C1", "C2", "C3"
    private long lastSeenTimestamp;

    public UserAnswer() {
    }

    public UserAnswer(String questionId) {
        this.questionId = questionId;
        this.timesExposed = 0;
        this.timesCorrect = 0;
        this.timesIncorrect = 0;
        this.lastCbmLevel = "C1";
        this.lastSeenTimestamp = System.currentTimeMillis();
    }

    public void recordAnswer(boolean isCorrect, String cbmLevel) {
        recordAnswer(isCorrect, cbmLevel, System.currentTimeMillis());
    }

    public void recordAnswer(boolean isCorrect, String cbmLevel, long timestamp) {
        this.timesExposed++;
        if (isCorrect) {
            this.timesCorrect++;
        } else {
            this.timesIncorrect++;
        }
        this.lastCbmLevel = (cbmLevel != null) ? cbmLevel : "C1";
        this.lastSeenTimestamp = timestamp;
    }

    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public int getTimesExposed() {
        return timesExposed;
    }

    public void setTimesExposed(int timesExposed) {
        this.timesExposed = timesExposed;
    }

    public int getTimesCorrect() {
        return timesCorrect;
    }

    public void setTimesCorrect(int timesCorrect) {
        this.timesCorrect = timesCorrect;
    }

    public int getTimesIncorrect() {
        return timesIncorrect;
    }

    public void setTimesIncorrect(int timesIncorrect) {
        this.timesIncorrect = timesIncorrect;
    }

    public String getLastCbmLevel() {
        return lastCbmLevel;
    }

    public void setLastCbmLevel(String lastCbmLevel) {
        this.lastCbmLevel = lastCbmLevel;
    }

    public long getLastSeenTimestamp() {
        return lastSeenTimestamp;
    }

    public void setLastSeenTimestamp(long lastSeenTimestamp) {
        this.lastSeenTimestamp = lastSeenTimestamp;
    }
}
