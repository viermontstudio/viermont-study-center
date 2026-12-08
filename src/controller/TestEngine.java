package controller;

import model.Question;
import model.QuestionProgress;
import model.Student;

import java.util.*;

/**
 * Motor de selección priorizada de preguntas para DAM Study Center.
 * Algoritmo estricto de priorización y desempate:
 * 1. Puntuación de Madurez (0 a 10) ascendente (0 primero, 10 al final).
 * 2. Menor número de veces expuesta (timesExposed) a igual puntuación.
 * 3. Barajado aleatorio en caso de empate exacto en puntuación y veces expuesta.
 * Ubicación: src/controller/TestEngine.java
 */
public class TestEngine {

    public static List<Question> selectPrioritizedQuestions(List<Question> availableQuestions, Student student, int limit) {
        if (availableQuestions == null || availableQuestions.isEmpty()) {
            return new ArrayList<>();
        }

        List<Question> sorted = new ArrayList<>(availableQuestions);

        // Ordenar primero por puntuación ascendente, luego por veces expuesta ascendente
        sorted.sort((q1, q2) -> {
            QuestionProgress p1 = student != null ? student.getProgressForQuestion(q1.getId()) : null;
            QuestionProgress p2 = student != null ? student.getProgressForQuestion(q2.getId()) : null;

            int score1 = p1 != null ? p1.getPuntuacionMadurez() : 0;
            int score2 = p2 != null ? p2.getPuntuacionMadurez() : 0;

            if (score1 != score2) {
                return Integer.compare(score1, score2); // 0 puntos entran primero, 10 al final
            }

            int exp1 = p1 != null ? p1.getTimesExposed() : 0;
            int exp2 = p2 != null ? p2.getTimesExposed() : 0;

            return Integer.compare(exp1, exp2); // Menos veces expuesta entra primero
        });

        // Aplicar azar como desempate únicamente en bloques con exacto score y exacto timesExposed
        List<Question> result = new ArrayList<>();
        int i = 0;
        int n = sorted.size();
        Random random = new Random();

        while (i < n) {
            int j = i;
            QuestionProgress baseP = student != null ? student.getProgressForQuestion(sorted.get(i).getId()) : null;
            int baseScore = baseP != null ? baseP.getPuntuacionMadurez() : 0;
            int baseExp = baseP != null ? baseP.getTimesExposed() : 0;

            while (j < n) {
                QuestionProgress p = student != null ? student.getProgressForQuestion(sorted.get(j).getId()) : null;
                int s = p != null ? p.getPuntuacionMadurez() : 0;
                int e = p != null ? p.getTimesExposed() : 0;
                if (s == baseScore && e == baseExp) {
                    j++;
                } else {
                    break;
                }
            }

            List<Question> group = new ArrayList<>(sorted.subList(i, j));
            Collections.shuffle(group, random);
            result.addAll(group);

            i = j;
        }

        if (limit > 0 && limit < result.size()) {
            return new ArrayList<>(result.subList(0, limit));
        }

        return result;
    }

    /**
     * Ejecuta una sesión interactiva de test por consola, cargando los JSONs reales
     * y aplicando el modo de juego seleccionado (SIMULACRO, ENTRENAMIENTO, TUTOR).
     */
    public static void runTestSession(Student student, String moduleCode, String utsFilter, model.GameMode mode, Scanner scanner) {
        System.out.println();
        System.out.println("=========================================================================");
        System.out.println("   SESIÓN DE AUTOEVALUACIÓN INTERACTIVA (" + moduleCode + " - " + mode + ")");
        System.out.println("=========================================================================");

        List<Question> allQuestions = new ArrayList<>();
        
        // Detectar y cargar archivos cifrados .enc (o .json) de UTs para el módulo
        java.io.File dir = new java.io.File("src");
        java.io.File[] files = dir.listFiles((d, name) -> name.toLowerCase().startsWith(moduleCode.toLowerCase() + "-ut") && (name.toLowerCase().endsWith(".enc") || name.toLowerCase().endsWith(".json")));
        if (files == null || files.length == 0) {
            dir = new java.io.File(".");
            files = dir.listFiles((d, name) -> name.toLowerCase().startsWith(moduleCode.toLowerCase() + "-ut") && (name.toLowerCase().endsWith(".enc") || name.toLowerCase().endsWith(".json")));
        }

        if (files != null) {
            Arrays.sort(files);
            for (java.io.File f : files) {
                model.Quiz quiz = service.AssetLoader.loadQuizFromJson(f.getAbsolutePath());
                if (quiz != null && quiz.getQuestions() != null) {
                    allQuestions.addAll(quiz.getQuestions());
                }
            }
        }

        // Filtrar por UTs si se especificó un filtro en utsFilter
        if (utsFilter != null && !utsFilter.trim().isEmpty() && !utsFilter.equalsIgnoreCase("TODAS")) {
            List<Question> filteredQuestions = new ArrayList<>();
            String cleanFilter = utsFilter.toLowerCase().replaceAll("ut", "").trim();
            for (java.io.File f : files) {
                Integer utNum = extractUtNumber(f.getName());
                if (utNum != null && isUtMatched(utNum, cleanFilter)) {
                    model.Quiz qz = service.AssetLoader.loadQuizFromJson(f.getAbsolutePath());
                    if (qz != null && qz.getQuestions() != null) {
                        filteredQuestions.addAll(qz.getQuestions());
                    }
                }
            }
            allQuestions = filteredQuestions;
        }

        if (allQuestions.isEmpty()) {
            System.out.println(" [!] No se encontraron preguntas JSON para el módulo " + moduleCode + ".");
            System.out.println();
            return;
        }

        int requestedLimit = 40;
        int timeLimitMinutes = 60;
        if (mode == model.GameMode.SIMULACRO) {
            System.out.println();
            System.out.println(" [i] Configuración del Simulacro de Examen:");
            System.out.println("     Preguntas totales disponibles en el banco: " + allQuestions.size());
            System.out.print("     Introduce el número de preguntas para el simulacro [Por defecto: 40, Enter = 40]: ");
            String limitInput = scanner.nextLine().trim();
            if (!limitInput.isEmpty()) {
                try {
                    int parsed = Integer.parseInt(limitInput);
                    if (parsed > 0) {
                        requestedLimit = Math.min(parsed, allQuestions.size());
                    }
                } catch (NumberFormatException ignored) {}
            }

            System.out.print("     Introduce el límite de tiempo en minutos [Por defecto: 60 min, Enter = 60]: ");
            String timeInput = scanner.nextLine().trim();
            if (!timeInput.isEmpty()) {
                try {
                    int parsedTime = Integer.parseInt(timeInput);
                    if (parsedTime > 0) {
                        timeLimitMinutes = parsedTime;
                    }
                } catch (NumberFormatException ignored) {}
            }

            System.out.println(" [✔] Simulacro configurado: " + requestedLimit + " preguntas | Límite de tiempo: " + timeLimitMinutes + " minutos.");
        } else {
            requestedLimit = allQuestions.size();
        }

        List<Question> questionsToAsk = selectPrioritizedQuestions(allQuestions, student, requestedLimit);
        if (questionsToAsk.isEmpty()) {
            questionsToAsk = allQuestions;
        }

        long startTimeMillis = System.currentTimeMillis();
        List<Integer> userChoices = new ArrayList<>();
        List<Boolean> correctnessResults = new ArrayList<>();
        List<Question> askedQuestionsList = new ArrayList<>();

        int correctCount = 0;
        int totalAnswered = 0;

        for (int i = 0; i < questionsToAsk.size(); i++) {
            Question q = questionsToAsk.get(i);
            
            if (mode == model.GameMode.SIMULACRO) {
                long elapsedMinutes = (System.currentTimeMillis() - startTimeMillis) / (1000 * 60);
                if (elapsedMinutes >= timeLimitMinutes) {
                    System.out.println();
                    System.out.println(" ⏰ ¡TIEMPO AGOTADO! El tiempo límite de " + timeLimitMinutes + " minutos ha finalizado.");
                    break;
                }
            }

            System.out.println();
            System.out.println("-------------------------------------------------------------------------");
            System.out.println(" Pregunta " + (i + 1) + " de " + questionsToAsk.size() + " [ID: " + q.getId() + "]");
            System.out.println("-------------------------------------------------------------------------");
            System.out.println(" " + q.getStatement());
            System.out.println();

            List<String> options = q.getOptions();
            for (int o = 0; o < options.size(); o++) {
                char letter = (char) ('A' + o);
                System.out.println("   [" + letter + "] " + options.get(o));
            }
            System.out.println("-------------------------------------------------------------------------");
            if (mode == model.GameMode.TUTOR) {
                System.out.print(" Elige opción (A, B, C, D) [Añade '?' si tienes duda, ej: B?] [0/Q salir]: ");
            } else {
                System.out.print(" Elige opción (A, B, C, D) [0 o Q para salir]: ");
            }

            int chosenIndex = -1;
            boolean hasDoubt = false;
            boolean exitRequested = false;
            while (true) {
                String lineInput = scanner.nextLine();
                if (lineInput == null) {
                    exitRequested = true;
                    break;
                }
                String input = lineInput.trim().toUpperCase();
                if (input.equals("0") || input.equals("Q")) {
                    System.out.println(" [i] Sesión interrumpida por el usuario. Guardando progreso...");
                    exitRequested = true;
                    break;
                }

                if (mode == model.GameMode.TUTOR) {
                    if (input.endsWith("?")) {
                        hasDoubt = true;
                        input = input.substring(0, input.length() - 1).trim();
                    } else if (input.startsWith("?")) {
                        hasDoubt = true;
                        input = input.substring(1).trim();
                    }
                }
                
                chosenIndex = -1;
                if (input.equals("A")) chosenIndex = 0;
                else if (input.equals("B")) chosenIndex = 1;
                else if (input.equals("C")) chosenIndex = 2;
                else if (input.equals("D")) chosenIndex = 3;

                if (chosenIndex >= 0 && chosenIndex < options.size()) {
                    break;
                }

                if (mode == model.GameMode.TUTOR) {
                    System.out.println(" [!] Opción no válida. Introduce A, B, C o D (opcional '?', ej: B?):");
                    System.out.print(" Elige opción (A, B, C, D) [Añade '?' si tienes duda] [0/Q salir]: ");
                } else {
                    System.out.println(" [!] Opción no válida. Por favor, introduce A, B, C o D (o 0/Q para salir):");
                    System.out.print(" Elige opción (A, B, C, D) [0 o Q para salir]: ");
                }
            }

            if (exitRequested) {
                break;
            }

            boolean isCorrect = (chosenIndex == q.getAnswerIndex());
            askedQuestionsList.add(q);
            userChoices.add(chosenIndex);
            correctnessResults.add(isCorrect);

            if (isCorrect) {
                correctCount++;
            }
            totalAnswered++;

            if (mode == model.GameMode.TUTOR) {
                if (isCorrect) {
                    System.out.println(" ✅ ¡RESPUESTA CORRECTA!");
                } else {
                    System.out.println(" ❌ ¡RESPUESTA INCORRECTA! La opción correcta era: " + (char)('A' + q.getAnswerIndex()));
                }

                if (q.getExtendedExplanation() != null && !q.getExtendedExplanation().isEmpty()) {
                    System.out.println(" 📖 Explicación: " + q.getExtendedExplanation());
                }

                if (q.getOptionExplanations() != null && !q.getOptionExplanations().isEmpty()) {
                    System.out.println(" 📋 Desglose de opciones:");
                    for (Map.Entry<String, String> entry : q.getOptionExplanations().entrySet()) {
                        System.out.println("    [" + entry.getKey() + "] " + entry.getValue());
                    }
                }
            }


            if (student != null) {
                model.UserAnswer ua = student.getUserAnswers().get(q.getId());
                if (ua == null) {
                    ua = new model.UserAnswer(q.getId());
                    student.addUserAnswer(ua);
                }
                String cbmLevel = "C1";
                if (mode == model.GameMode.TUTOR && hasDoubt) {
                    cbmLevel = "C3";
                }
                ua.recordAnswer(isCorrect, cbmLevel);
            }
        }

        if (mode == model.GameMode.SIMULACRO && totalAnswered > 0) {
            System.out.println();
            System.out.println("=========================================================================");
            System.out.println("            RESULTADOS DEL SIMULACRO DE EXAMEN");
            System.out.println("=========================================================================");
            double finalScore = ((double) correctCount / totalAnswered) * 10.0;
            long totalSecondsElapsed = (System.currentTimeMillis() - startTimeMillis) / 1000;
            long mins = totalSecondsElapsed / 60;
            long secs = totalSecondsElapsed % 60;

            System.out.println(" Preguntas contestadas: " + totalAnswered + " de " + questionsToAsk.size());
            System.out.println(" Aciertos: " + correctCount + " | Fallos: " + (totalAnswered - correctCount));
            System.out.println(" Nota estimada: " + String.format("%.2f", finalScore) + " / 10.0 pts");
            System.out.println(" Tiempo empleado: " + mins + " min " + secs + " seg (Límite: " + timeLimitMinutes + " min)");
            System.out.println("-------------------------------------------------------------------------");
            System.out.println("                  DESGLOSE Y REVISIÓN DE PREGUNTAS");
            System.out.println("-------------------------------------------------------------------------");
            for (int k = 0; k < askedQuestionsList.size(); k++) {
                Question q = askedQuestionsList.get(k);
                boolean correct = correctnessResults.get(k);
                int userChoice = userChoices.get(k);
                char userLetter = (userChoice >= 0) ? (char) ('A' + userChoice) : '-';
                char correctLetter = (char) ('A' + q.getAnswerIndex());

                System.out.println("[" + (k + 1) + "] " + (correct ? "✅ ACIERTO" : "❌ FALLO") + " | Tu respuesta: " + userLetter + " | Correcta: " + correctLetter);
                System.out.println("    Enunciado: " + q.getStatement());
                if (q.getExtendedExplanation() != null && !q.getExtendedExplanation().isEmpty()) {
                    System.out.println("    Explicación: " + q.getExtendedExplanation());
                }
                System.out.println("-------------------------------------------------------------------------");
            }
        } else if (mode == model.GameMode.TUTOR) {
            System.out.println();



            System.out.println("=========================================================================");
            System.out.println("                 RESULTADO DE LA SESIÓN DE ESTUDIO");
            System.out.println("=========================================================================");
            System.out.println(" Preguntas respondidas: " + totalAnswered);
            System.out.println(" Aciertos: " + correctCount);
            double finalScore = totalAnswered > 0 ? ((double) correctCount / totalAnswered) * 10.0 : 0.0;
            System.out.printf(" Nota estimada: %.2f / 10.0%n", finalScore);
            System.out.println("=========================================================================");
            System.out.println();
        }

        if (student != null && totalAnswered > 0) {
            double finalScore = ((double) correctCount / totalAnswered) * 10.0;
            service.BadgeManager.ModuleProgress progress = student.getModuleProgress(moduleCode);
            int previousExposures = progress.getTimesExposed();
            double previousScore = progress.getMaturityScore();
            int exposed = previousExposures + 1;
            double maturityScore = previousExposures > 0
                ? ((previousScore * previousExposures) + finalScore) / exposed
                : finalScore;
            progress.updateScore(exposed, maturityScore);
        }
    }

    private static Integer extractUtNumber(String fileName) {
        java.util.regex.Matcher matcher =
            java.util.regex.Pattern.compile("(?i)-ut0*(\\d+)\\.").matcher(fileName);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static boolean isUtMatched(int utNum, String filter) {
        if (filter.isEmpty()) return true;
        String[] parts = filter.split(",");
        for (String part : parts) {
            part = part.trim();
            if (part.contains("-")) {
                String[] range = part.split("-", 2);
                try {
                    int start = Integer.parseInt(range[0].replaceAll("[^0-9]", ""));
                    int end = Integer.parseInt(range[1].replaceAll("[^0-9]", ""));
                    if (utNum >= start && utNum <= end) return true;
                } catch (Exception ignored) {}
            } else {
                try {
                    int target = Integer.parseInt(part.replaceAll("[^0-9]", ""));
                    if (utNum == target) return true;
                } catch (Exception ignored) {}
            }
        }
        return false;
    }

}
