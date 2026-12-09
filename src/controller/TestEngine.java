package controller;

import model.Question;
import model.QuestionProgress;
import model.Student;
import service.AssetLoader;
import service.BehavioralBadgeManager;
import service.ConsoleInput;
import service.StudyAnalytics;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TestEngine {

    public static List<Question> selectPrioritizedQuestions(List<Question> availableQuestions,
                                                            Student student, int limit) {
        if (availableQuestions == null || availableQuestions.isEmpty()) return new ArrayList<>();

        List<Question> sorted = new ArrayList<>(availableQuestions);
        sorted.sort((q1, q2) -> {
            QuestionProgress p1 = student != null ? student.getProgressForQuestion(q1.getId()) : null;
            QuestionProgress p2 = student != null ? student.getProgressForQuestion(q2.getId()) : null;
            int score1 = p1 != null ? p1.getPuntuacionMadurez() : 0;
            int score2 = p2 != null ? p2.getPuntuacionMadurez() : 0;
            if (score1 != score2) return Integer.compare(score1, score2);
            int exposed1 = p1 != null ? p1.getTimesExposed() : 0;
            int exposed2 = p2 != null ? p2.getTimesExposed() : 0;
            return Integer.compare(exposed1, exposed2);
        });

        List<Question> prioritized = new ArrayList<>();
        Random random = new Random();
        int index = 0;
        while (index < sorted.size()) {
            QuestionProgress base = student != null
                ? student.getProgressForQuestion(sorted.get(index).getId()) : null;
            int baseScore = base != null ? base.getPuntuacionMadurez() : 0;
            int baseExposed = base != null ? base.getTimesExposed() : 0;
            int end = index;
            while (end < sorted.size()) {
                QuestionProgress progress = student != null
                    ? student.getProgressForQuestion(sorted.get(end).getId()) : null;
                int score = progress != null ? progress.getPuntuacionMadurez() : 0;
                int exposed = progress != null ? progress.getTimesExposed() : 0;
                if (score != baseScore || exposed != baseExposed) break;
                end++;
            }
            List<Question> tied = new ArrayList<>(sorted.subList(index, end));
            Collections.shuffle(tied, random);
            prioritized.addAll(tied);
            index = end;
        }

        if (limit > 0 && limit < prioritized.size()) {
            return new ArrayList<>(prioritized.subList(0, limit));
        }
        return prioritized;
    }

    public static void runTestSession(Student student, String moduleCode, String utsFilter,
                                      model.GameMode mode, ConsoleInput input) {
        if (mode == null || input == null) return;

        System.out.println();
        System.out.println("=========================================================================");
        System.out.println("   SESIÓN DE AUTOEVALUACIÓN INTERACTIVA (" + moduleCode + " - " + mode + ")");
        System.out.println("=========================================================================");

        List<File> files = AssetLoader.discoverQuizFiles(moduleCode);
        if (files.isEmpty()) {
            System.out.println(" [!] No se encontraron bancos .enc para el módulo " + moduleCode + ".");
            return;
        }
        if (!AssetLoader.hasConfiguredPassword()) {
            System.out.println(" [!] Falta VIERMONT_EXAM_PASSWORD; no se puede descifrar el banco.");
            return;
        }

        Set<Integer> selectedUnits;
        try {
            selectedUnits = parseUtFilter(utsFilter);
        } catch (IllegalArgumentException e) {
            System.out.println(" [!] Filtro de UT no válido: " + e.getMessage());
            return;
        }

        List<Question> allQuestions = new ArrayList<>();
        Map<String, String> questionUnits = new LinkedHashMap<>();
        for (File file : files) {
            Integer unit = extractUtNumber(file.getName());
            if (unit == null || (selectedUnits != null && !selectedUnits.contains(unit))) continue;
            model.Quiz quiz = AssetLoader.loadQuizFromJson(file.getAbsolutePath());
            if (quiz != null && quiz.getQuestions() != null) {
                String unitId = quiz.getUnitId() != null
                    ? quiz.getUnitId().toUpperCase(java.util.Locale.ROOT)
                    : String.format(java.util.Locale.ROOT, "UT%02d", unit);
                for (Question question : quiz.getQuestions()) {
                    if (question != null && question.getId() != null) {
                        questionUnits.put(question.getId(), unitId);
                    }
                }
                allQuestions.addAll(quiz.getQuestions());
            }
        }
        if (allQuestions.isEmpty()) {
            System.out.println(" [!] No se pudieron cargar preguntas; revisa el filtro, la clave y el manifiesto.");
            return;
        }

        Set<String> questionIds = new HashSet<>();
        for (Question question : allQuestions) {
            if (question == null || question.getId() == null || !questionIds.add(question.getId())) {
                String id = question == null ? "(pregunta nula)" : question.getId();
                System.err.println("[ERROR] ID nulo o duplicado en el banco de " + moduleCode + ": " + id);
                return;
            }
        }

        int requestedLimit = 30;
        int timeLimitMinutes = 60;
        int defaultQuestionCount = Math.min(requestedLimit, allQuestions.size());
        if (mode == model.GameMode.SIMULACRO) {
            System.out.println();
            System.out.println(" [i] Configuración del Simulacro de Examen:");
        }
        System.out.printf("     Número de preguntas [por defecto %d; máximo %d]: ",
            defaultQuestionCount, allQuestions.size());
        String limitLine = input.readLine();
        if (limitLine == null) return;
        requestedLimit = parsePositiveInt(limitLine, defaultQuestionCount, allQuestions.size());

        if (mode == model.GameMode.SIMULACRO) {
            System.out.println("     Preguntas totales disponibles en el banco: " + allQuestions.size());
            System.out.print("     Límite de tiempo en minutos [por defecto 60]: ");
            String timeLine = input.readLine();
            if (timeLine == null) return;
            timeLimitMinutes = parsePositiveInt(timeLine, 60, Integer.MAX_VALUE);
            System.out.println(" [✔] Simulacro: " + requestedLimit + " preguntas | " + timeLimitMinutes + " minutos.");
        } else {
            System.out.println(" [✔] Modo Tutor: " + requestedLimit + " preguntas.");
        }

        List<Question> questions = selectPrioritizedQuestions(allQuestions, student, requestedLimit);
        if (questions.isEmpty()) questions = allQuestions;

        long startMillis = System.currentTimeMillis();
        long startNanos = System.nanoTime();
        long timeLimitNanos = TimeUnit.MINUTES.toNanos(timeLimitMinutes);
        List<Integer> userChoices = new ArrayList<>();
        List<Boolean> correctness = new ArrayList<>();
        List<Question> askedQuestions = new ArrayList<>();
        Map<String, Boolean> userResults = new LinkedHashMap<>();
        Map<String, String> cbmLevels = new LinkedHashMap<>();
        int correctCount = 0;
        boolean timeExpired = false;
        boolean inputEnded = false;
        boolean interrupted = false;

        for (int i = 0; i < questions.size(); i++) {
            if (mode == model.GameMode.SIMULACRO
                && System.nanoTime() - startNanos >= timeLimitNanos) {
                timeExpired = true;
                break;
            }

            Question question = questions.get(i);
            System.out.println();
            System.out.println("-------------------------------------------------------------------------");
            System.out.println(" Pregunta " + (i + 1) + " de " + questions.size() + " [ID: " + question.getId() + "]");
            System.out.println("-------------------------------------------------------------------------");
            System.out.println(" " + question.getStatement());
            System.out.println();
            List<String> options = question.getOptions();
            for (int option = 0; option < options.size(); option++) {
                System.out.println("   [" + (char) ('A' + option) + "] " + options.get(option));
            }
            System.out.println("-------------------------------------------------------------------------");
            System.out.print(" Responde A-D; ~ = certeza intermedia; ? = duda; 0/Q = salir: ");

            int chosenIndex = -1;
            String cbmLevel = "C1";
            boolean answerAccepted = false;
            boolean userRequestedExit = false;
            while (true) {
                String response;
                if (mode == model.GameMode.SIMULACRO) {
                    long remaining = timeLimitNanos - (System.nanoTime() - startNanos);
                    response = remaining > 0 ? input.readLine(remaining, TimeUnit.NANOSECONDS) : null;
                    if (response == null) {
                        if (input.isClosed()) {
                            inputEnded = true;
                        } else {
                            timeExpired = true;
                            System.out.println();
                            System.out.println(" ⏰ ¡TIEMPO AGOTADO! El límite de tiempo ha finalizado.");
                        }
                        break;
                    }
                } else {
                    response = input.readLine();
                    if (response == null) {
                        inputEnded = true;
                        break;
                    }
                }

                String answer = response.trim().toUpperCase();
                if (answer.equals("0") || answer.equals("Q")) {
                    System.out.println(" [i] Sesión interrumpida. Guardando el progreso parcial...");
                    userRequestedExit = true;
                    interrupted = true;
                    break;
                }

                String confidence = "C1";
                if (answer.endsWith("?")) {
                    confidence = "C3";
                    answer = answer.substring(0, answer.length() - 1).trim();
                } else if (answer.endsWith("~")) {
                    confidence = "C2";
                    answer = answer.substring(0, answer.length() - 1).trim();
                }

                chosenIndex = answer.length() == 1 ? answer.charAt(0) - 'A' : -1;
                if (chosenIndex >= 0 && chosenIndex < options.size()) {
                    cbmLevel = confidence;
                    answerAccepted = true;
                    break;
                }
                System.out.println(" [!] Respuesta no válida. Usa A-D, opcionalmente '~' o '?'.");
                System.out.print(" Respuesta: ");
            }

            if (timeExpired || inputEnded || userRequestedExit || !answerAccepted) break;

            boolean isCorrect = chosenIndex == question.getAnswerIndex();
            long answerTimestamp = System.currentTimeMillis();
            askedQuestions.add(question);
            userChoices.add(chosenIndex);
            correctness.add(isCorrect);
            userResults.put(question.getId(), isCorrect);
            cbmLevels.put(question.getId(), cbmLevel);
            if (isCorrect) correctCount++;

            if (mode == model.GameMode.TUTOR) {
                System.out.println(isCorrect
                    ? " ✅ ¡RESPUESTA CORRECTA!"
                    : " ❌ ¡RESPUESTA INCORRECTA! La opción correcta era: "
                        + (char) ('A' + question.getAnswerIndex()));
                if (question.getExtendedExplanation() != null && !question.getExtendedExplanation().isEmpty()) {
                    System.out.println(" 📖 Explicación: " + question.getExtendedExplanation());
                }
                if (question.getOptionExplanations() != null && !question.getOptionExplanations().isEmpty()) {
                    System.out.println(" 📋 Desglose de opciones:");
                    question.getOptionExplanations().forEach((key, value) ->
                        System.out.println("    [" + key + "] " + value));
                }
            }

            if (student != null) {
                model.UserAnswer answer = student.getUserAnswers().get(question.getId());
                boolean fixedOnSecondAttempt = answer != null && answer.getTimesExposed() == 1
                    && answer.getTimesIncorrect() == 1 && isCorrect;
                if (answer == null) {
                    answer = new model.UserAnswer(question.getId());
                    student.addUserAnswer(answer);
                }
                answer.recordAnswer(isCorrect, cbmLevel, answerTimestamp);
                BehavioralBadgeManager.recordAnswer(student, question.getId(), isCorrect,
                    cbmLevel, fixedOnSecondAttempt, answerTimestamp);
            }
        }

        long sessionElapsedMillis = Math.max(0, System.currentTimeMillis() - startMillis);
        if (timeExpired) {
            System.out.println(" ⏰ Sesión finalizada al alcanzar el límite de tiempo.");
        }
        if (inputEnded) {
            System.out.println(" [i] Fin de entrada; se conserva el progreso contestado.");
        }

        double finalScore = StudyAnalytics.calculateCbmRealKnowledgeScore(userResults, cbmLevels);
        if (mode == model.GameMode.SIMULACRO) {
            long elapsedSeconds = sessionElapsedMillis / 1000;
            System.out.println();
            System.out.println("=========================================================================");
            System.out.println("            RESULTADOS DEL SIMULACRO DE EXAMEN");
            System.out.println("=========================================================================");
            System.out.println(" Preguntas contestadas: " + userResults.size() + " de " + questions.size());
            System.out.println(" Aciertos: " + correctCount + " | Fallos: " + (userResults.size() - correctCount));
            System.out.printf(" Nota CBM estimada: %.2f / 10.0 pts%n", finalScore);
            System.out.println(" Tiempo empleado: " + (elapsedSeconds / 60) + " min "
                + (elapsedSeconds % 60) + " seg (Límite: " + timeLimitMinutes + " min)");
            System.out.println("-------------------------------------------------------------------------");
            for (int i = 0; i < askedQuestions.size(); i++) {
                Question question = askedQuestions.get(i);
                int choice = userChoices.get(i);
                System.out.println("[" + (i + 1) + "] " + (correctness.get(i) ? "ACIERTO" : "FALLO")
                    + " | Tu respuesta: " + (char) ('A' + choice)
                    + " | Correcta: " + (char) ('A' + question.getAnswerIndex()));
                System.out.println("    Enunciado: " + question.getStatement());
                System.out.println("    Certeza: " + cbmLevels.get(question.getId()));
                if (question.getExtendedExplanation() != null && !question.getExtendedExplanation().isEmpty()) {
                    System.out.println("    Explicación: " + question.getExtendedExplanation());
                }
                System.out.println("-------------------------------------------------------------------------");
            }
        } else {
            System.out.println();
            System.out.println("=========================================================================");
            System.out.println("                 RESULTADO DE LA SESIÓN DE ESTUDIO");
            System.out.println("=========================================================================");
            System.out.println(" Preguntas respondidas: " + userResults.size());
            System.out.println(" Aciertos: " + correctCount);
            System.out.printf(" Nota CBM estimada: %.2f / 10.0%n", finalScore);
            System.out.println("=========================================================================");
        }

        if (student != null && !userResults.isEmpty()) {
            service.BadgeManager.ModuleProgress progress = student.getModuleProgress(moduleCode);
            int previousSessions = progress.getTimesExposed();
            double previousScore = progress.getMaturityScore();
            int sessions = previousSessions + 1;
            double average = previousSessions > 0
                ? ((previousScore * previousSessions) + finalScore) / sessions
                : finalScore;
            progress.updateScore(sessions, average);
            boolean hadCertainFailure = userResults.entrySet().stream().anyMatch(entry ->
                Boolean.FALSE.equals(entry.getValue()) && "C1".equals(cbmLevels.get(entry.getKey())));
            boolean completed = !interrupted && !inputEnded && !timeExpired
                && userResults.size() == questions.size();
            BehavioralBadgeManager.recordSession(student, startMillis,
                sessionElapsedMillis, userResults.size(), correctCount,
                completed, hadCertainFailure, previousScore, average,
                calculateUnitScores(moduleCode, questionUnits, userResults, cbmLevels));
        }
    }

    private static Map<String, Double> calculateUnitScores(String moduleCode,
                                                            Map<String, String> questionUnits,
                                                            Map<String, Boolean> userResults,
                                                            Map<String, String> cbmLevels) {
        Map<String, Map<String, Boolean>> resultsByUnit = new LinkedHashMap<>();
        Map<String, Map<String, String>> confidenceByUnit = new LinkedHashMap<>();
        for (Map.Entry<String, Boolean> answer : userResults.entrySet()) {
            String unitId = questionUnits.get(answer.getKey());
            if (unitId == null) continue;
            resultsByUnit.computeIfAbsent(unitId, ignored -> new LinkedHashMap<>())
                .put(answer.getKey(), answer.getValue());
            confidenceByUnit.computeIfAbsent(unitId, ignored -> new LinkedHashMap<>())
                .put(answer.getKey(), cbmLevels.get(answer.getKey()));
        }

        Map<String, Double> scores = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Boolean>> unit : resultsByUnit.entrySet()) {
            String unitKey = moduleCode + "-" + unit.getKey();
            scores.put(unitKey, StudyAnalytics.calculateCbmRealKnowledgeScore(
                unit.getValue(), confidenceByUnit.get(unit.getKey())));
        }
        return scores;
    }

    public static Set<Integer> parseUtFilter(String filter) {
        if (filter == null || filter.isBlank() || filter.trim().equalsIgnoreCase("TODAS")) return null;
        Set<Integer> units = new LinkedHashSet<>();
        Pattern pattern = Pattern.compile("(?i)(?:UT)?(\\d+)(?:-(?:UT)?(\\d+))?");
        for (String token : filter.trim().split("[,\\s]+")) {
            Matcher matcher = pattern.matcher(token);
            if (!matcher.matches()) throw new IllegalArgumentException("formato no reconocido: " + token);
            int start = Integer.parseInt(matcher.group(1));
            int end = matcher.group(2) == null ? start : Integer.parseInt(matcher.group(2));
            if (start < 1 || end < start) throw new IllegalArgumentException("rango no válido: " + token);
            for (int unit = start; unit <= end; unit++) units.add(unit);
        }
        return units;
    }

    private static Integer extractUtNumber(String fileName) {
        Matcher matcher = Pattern.compile("(?i)-ut0*(\\d+)\\.enc$").matcher(fileName);
        if (!matcher.find()) return null;
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parsePositiveInt(String value, int fallback, int maximum) {
        if (value == null || value.isBlank()) return fallback;
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? Math.min(parsed, maximum) : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
