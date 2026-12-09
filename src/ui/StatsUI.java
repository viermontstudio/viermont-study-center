package ui;

import model.Student;
import service.BadgeManager;
import service.BadgeManager.GenderProfile;
import service.BadgeManager.ModuleProgress;
import service.AssetLoader;
import service.ConsoleInput;
import service.ModuleCatalog;
import model.ModuleInfo;

import java.util.List;

/**
 * StatsUI.java — Interfaz de Consola para Estadísticas Limpias (v12.0) + Gamificación (v6.1).
 * Total Insignias: 100
 * Detección dinámica de archivos JSON para preguntas reales.
 * 
 * Ubicación en proyecto: src/ui/StatsUI.java
 */
public class StatsUI {

    public static void displayStatsMenu(Student student, ConsoleInput input) {
        boolean back = false;
        while (!back) {
            System.out.println("=========================================================================");
            System.out.println("        📊 PANEL DE ESTADÍSTICAS Y PROGRESO DE MÓDULOS");
            System.out.println("=========================================================================");
            System.out.println(" Estudiante: " + student.getName() + " | Perfil: " + student.getGenderProfile().name());
            System.out.println("-------------------------------------------------------------------------");
            System.out.printf("   [1] 🎯  Diana Radial Global (%d módulos)%n", ModuleCatalog.getModules().size());
            System.out.println("   [2] 🔍  Detalle y Diagnóstico por Módulo Seleccionado");
            System.out.println("   [3] 🏅  Resumen de Insignias y Niveles Alcanzados");
            System.out.println("   [0] ⬅️   Volver al Menú Principal");
            System.out.println("=========================================================================");
            System.out.print(" Selecciona una opción (0-3): ");

            String choice = input.readLine();
            if (choice == null) return;
            choice = choice.trim();
            switch (choice) {
                case "1":
                    displayRadialTarget(student);
                    break;
                case "2":
                    promptModuleDetail(student, input);
                    break;
                case "3":
                    displayBadgesSummary(student);
                    break;
                case "0":
                    back = true;
                    break;
                default:
                    System.out.println();
                    System.out.println(" [!] Opción no válida. Por favor, selecciona una opción entre 0 y 3.");
                    System.out.println();
                    break;
            }
        }
    }



    public static void displayRadialTarget(Student student) {
        System.out.println();
        System.out.println("=========================================================================================");
        System.out.println("                  🎯 2.1. DIANA RADIAL GLOBAL DE DOMINIO");
        System.out.println("=========================================================================================");
        
        GenderProfile profile = student.getGenderProfile();

        System.out.printf(" %-26s | %-18s | %-12s | %s%n", "MÓDULO", "DOMINIO ESTADÍSTICO", "COBERTURA", "NIVEL ALCANZADO");
        System.out.println("-----------------------------------------------------------------------------------------");

        int totalEvaluados = 0;
        int totalDominados = 0;
        List<ModuleInfo> modules = ModuleCatalog.getModules();
        double sumaNotas = 0.0;

        for (ModuleInfo mod : modules) {
            String code = mod.getId();
            String fullName = mod.getName();

            ModuleProgress mp = student.getModuleProgress(code);
            double score = mp.getMaturityScore();
            int lvl = mp.getCurrentLevel();
            
            if (mp.getProgressState() == BadgeManager.ProgressState.VALID) {
                totalEvaluados++;
                sumaNotas += score;
            }
            if (lvl == 6) totalDominados++;

            String asciiBar = renderProgressBar(score);
            String badgeTitle = BadgeManager.getBadgeTitle(code, lvl, profile);
            String icon = (lvl == 6) ? "👑" : (lvl >= 5) ? "⚡" : (lvl >= 3) ? "👍" : "▫️";

            if (lvl < 0) {
                System.out.printf(" %-26s | %5.2f / 10.0 pts   | [%-10s] | Datos inválidos%n",
                        fullName, score, asciiBar);
            } else if (lvl == 0) {
                String status = mp.getProgressState() == BadgeManager.ProgressState.UNEXPLORED
                    ? "Nivel 0 — Inexplorado, sin insignia"
                    : "Nivel 0 — Por debajo del mínimo, sin insignia";
                System.out.printf(" %-26s | %5.2f / 10.0 pts   | [%-10s] | %s%n",
                    fullName, score, asciiBar, status);
            } else {
                String badgeLabel = lvl == 6 ? "Insignia 6 — Legendaria: " : "Insignia " + lvl + ": ";
                System.out.printf(" %-26s | %5.2f / 10.0 pts   | [%-10s] | %s %s%n",
                    fullName, score, asciiBar, icon, badgeLabel + badgeTitle);
            }
        }

        double notaMediaGlobal = (totalEvaluados > 0) ? (sumaNotas / totalEvaluados) : 0.0;
        double pctEvaluados = modules.isEmpty() ? 0.0 : (totalEvaluados * 100.0) / modules.size();
        String globalBar = renderProgressBar(notaMediaGlobal);

        System.out.println("-----------------------------------------------------------------------------------------");
        System.out.printf(" Nota Media Global del Plan:        %5.2f / 10.0 pts%n", notaMediaGlobal);
        System.out.printf(" Módulos Evaluados:                %d de %d (%.1f%%)%n",
            totalEvaluados, modules.size(), pctEvaluados);
        System.out.printf(" Avance Global del Plan:           [%-10s] %.1f%%%n", globalBar, pctEvaluados);
        System.out.println(" Perfil de Rendimiento:            "
            + calculateStudentRankLabel(totalEvaluados, totalDominados, modules.size()));
        System.out.println("=========================================================================================");
        System.out.println();
    }
    private static void promptModuleDetail(Student student, ConsoleInput input) {
        System.out.println();
        System.out.println(" Selecciona el módulo a consultar:");
        List<ModuleInfo> modules = ModuleCatalog.getModules();
        if (modules.isEmpty()) {
            System.out.println(" [!] El manifiesto no define módulos.");
            return;
        }
        for (int i = 0; i < modules.size(); i++) {
            ModuleInfo module = modules.get(i);
            System.out.printf("   [%2d] %s (%s)%n", (i + 1), module.getName(), module.getId());
        }
        System.out.println("-------------------------------------------------------------------------");
        System.out.printf(" Introduce el número (1-%d) o código del módulo: ", modules.size());

        String selection = input.readLine();
        if (selection == null || selection.trim().isEmpty()) return;

        String code = resolveModuleCode(selection);
        if (code == null) {
            System.out.println(" [!] Módulo no válido. Operación cancelada.");
            System.out.println();
            return;
        }

        ModuleProgress mp = student.getModuleProgress(code);
        GenderProfile profile = student.getGenderProfile();
        int totalQuestions = getModuleTotalQuestions(code);
        int respondidas = getAnsweredQuestionCount(student, code);
        String fullName = getModuleName(code);

        System.out.println();
        System.out.println("=========================================================================================");
        System.out.printf("             🔍 2.2. DIAGNÓSTICO DETALLADO — %s [%s]%n", fullName.toUpperCase(), code);
        System.out.println("=========================================================================================");
        System.out.printf(" Nota Media del Módulo:       %5.2f / 10.0 pts%n", mp.getMaturityScore());
        
        if (totalQuestions < 0) {
            System.out.println(" Preguntas disponibles:        Banco cifrado no verificable; comprueba clave e integridad");
            System.out.println(" Nivel Actual:                No se puede verificar sin descifrar el banco");
        } else if (totalQuestions == 0) {
            System.out.println(" Preguntas Respondidas:       0 / 0 preguntas disponibles");
            System.out.println(" Nivel Actual:                Nivel 0 — Inexplorado (Sin preguntas cargadas)");
            System.out.println("-----------------------------------------------------------------------------------------");
            System.out.println(" Estado de Preguntas:");
            System.out.println("   • Dominadas (C1 Correctas):     0 preguntas");
            System.out.println("   • En Repaso (Dudas/Fallos):     0 preguntas");
            System.out.println("   • Pendientes de Ver:            0 preguntas");
        } else {
            System.out.printf(" Preguntas Respondidas:       %d / %d preguntas%n", respondidas, totalQuestions);
            if (mp.getCurrentLevel() < 0) {
                System.out.println(" Nivel Actual:                Datos inválidos");
            } else if (mp.getCurrentLevel() == 0) {
                String status = mp.getProgressState() == BadgeManager.ProgressState.UNEXPLORED
                    ? "Nivel 0 — Inexplorado; sin insignia"
                    : "Nivel 0 — Por debajo del mínimo (2.0); sin insignia";
                System.out.println(" Nivel Actual:                " + status);
            } else {
                int level = mp.getCurrentLevel();
                String badgeTitle = BadgeManager.getBadgeTitle(code, level, profile);
                String badgeLabel = level == 6 ? " — Insignia 6, Legendaria" : " — Insignia " + level;
                System.out.printf(" Nivel Actual:                Nivel %d%s (%s)%n",
                    level, badgeLabel, badgeTitle);
            }
            System.out.println("-----------------------------------------------------------------------------------------");
            System.out.println(" Estado de Preguntas:");
            System.out.printf("   • Dominadas (C1 Correctas): %4d preguntas%n", getDominadasCount(student, code));
            System.out.printf("   • En Repaso (Dudas/Fallos): %4d preguntas%n", getEnRepasoCount(student, code));
            System.out.printf("   • Pendientes de Ver:        %4d preguntas%n", Math.max(0, totalQuestions - respondidas));
        }
        System.out.println("=========================================================================================");
        System.out.println();
    }

    public static void displayBadgesSummary(Student student) {
        GenderProfile profile = student.getGenderProfile();
        
        System.out.println();
        System.out.println("=========================================================================================");
        System.out.println("            🏅 2.3. RESUMEN DE INSIGNIAS Y NIVELES DE PROGRESO");
        System.out.println("=========================================================================================");
        System.out.printf(" Estudiante: %s | ID: %s | Perfil de Género: %s%n", 
                student.getName(), student.getId(), profile.name());
        System.out.println("-----------------------------------------------------------------------------------------");

        int completedWorlds = 0;
        int totalInsigniasDesbloqueadas = 0;
        List<ModuleInfo> modules = ModuleCatalog.getModules();

        for (ModuleInfo mod : modules) {
            String code = mod.getId();
            String fullName = mod.getName();
            ModuleProgress progress = student.getModuleProgress(code);
            
            if (progress.getCurrentLevel() == 6) {
                completedWorlds++;
            }
            totalInsigniasDesbloqueadas += progress.getUnlockedBadges().size();

            int lvl = progress.getCurrentLevel();
            if (lvl < 0) {
                System.out.printf("  %-26s Datos inválidos%n", fullName);
            } else if (lvl == 0) {
                String status = progress.getProgressState() == BadgeManager.ProgressState.UNEXPLORED
                    ? "Nivel 0 — Inexplorado; sin insignia"
                    : "Nivel 0 — Por debajo del mínimo; sin insignia";
                System.out.printf("  %-26s %s%n", fullName, status);
            } else {
                String badgeTitle = BadgeManager.getBadgeTitle(code, lvl, profile);
                String prefixIcon = (lvl == 6) ? "👑" : (lvl >= 5) ? "⚡" : "👍";
                String badgeLabel = lvl == 6 ? "Insignia 6 — Legendaria: " : "Insignia " + lvl + ": ";
                System.out.printf("  %-26s %s Nivel %d: %s%s (Nota: %.2f)%n",
                    fullName, prefixIcon, lvl, badgeLabel, badgeTitle, progress.getMaturityScore());
            }
        }

        System.out.println("-----------------------------------------------------------------------------------------");
        int behavioralBadges = 0;
        for (String badgeId : student.getBehavioralProgress().getUnlockedBadgeIds()) {
            if (BadgeManager.isBehavioralBadgeAvailable(badgeId)) behavioralBadges++;
        }
        int globalBadges = student.hasReachedGlobalBadge() ? 1 : 0;
        System.out.printf(" Insignias obtenidas:           %d / %d%n",
            totalInsigniasDesbloqueadas + behavioralBadges + globalBadges, BadgeManager.getTotalBadgeCount());
        System.out.printf(" Insignias modulares:           %d / %d%n",
            totalInsigniasDesbloqueadas, modules.size() * 6);
        System.out.printf(" Logros conductuales:           %d / %d%n",
            behavioralBadges, BadgeManager.getBehavioralBadgeCount());
        System.out.printf(" Insignia global:               %d / 1%n", globalBadges);
        for (String badgeId : student.getBehavioralProgress().getUnlockedBadgeIds()) {
            if (BadgeManager.isBehavioralBadgeAvailable(badgeId)) {
                System.out.println("   • " + BadgeManager.getBehavioralBadgeTitle(badgeId));
            }
        }
        System.out.printf(" Módulos completados al 100%%: %d / %d%n", completedWorlds, modules.size());

        if (student.hasReachedGlobalBadge()) {
            System.out.println();
            System.out.println("=========================================================================================");
            System.out.println(" 🌟 ¡INSIGNIA GLOBAL LEGENDARIA ALCANZADA!");
            System.out.println("-----------------------------------------------------------------------------------------");
            System.out.printf(" 👑 INSIGNIA GLOBAL: [%s]%n", BadgeManager.getGlobalBadgeTitle(profile));
            System.out.println(" 📜 Has alcanzado el nivel máximo en todos los módulos del plan.");
            System.out.println("=========================================================================================");
        }

        System.out.println("=========================================================================================");
        System.out.println();
    }

    public static String resolveModuleCode(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String clean = input.trim().toUpperCase();
        List<ModuleInfo> modules = ModuleCatalog.getModules();

        try {
            int num = Integer.parseInt(clean);
            if (num >= 1 && num <= modules.size()) {
                return modules.get(num - 1).getId();
            }
        } catch (NumberFormatException ignored) {}

        for (ModuleInfo mod : modules) {
            if (mod.getId().equalsIgnoreCase(clean)
                || AssetLoader.normalizeModuleCode(mod.getId()).equals(AssetLoader.normalizeModuleCode(clean))
                || mod.getName().equalsIgnoreCase(clean)) {
                return mod.getId();
            }
        }
        return null;
    }

    public static String getModuleName(String code) {
        ModuleInfo module = ModuleCatalog.findByCode(code);
        return module == null ? code : module.getName();
    }

    /**
     * Detección dinámica de archivos JSON existentes para cada módulo.
     * Revisa src/xx-utYY.json, ./xx-utYY.json y el classpath.
     */
    public static int getModuleTotalQuestions(String code) {
        if (code == null) return 0;
        return AssetLoader.countQuestions(code);
    }

    private static String renderProgressBar(double score) {
        int totalSegments = 10;
        int filled = (int) Math.round((score / 10.0) * totalSegments);
        filled = Math.max(0, Math.min(totalSegments, filled));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < totalSegments; i++) {
            if (i < filled) {
                sb.append("●");
            } else {
                sb.append("○");
            }
        }
        return sb.toString();
    }

    private static String calculateStudentRankLabel(int evaluados, int dominados, int totalModules) {
        if (totalModules > 0 && dominados == totalModules) return "👑 MAESTRÍA COMPLETA";
        if (totalModules > 0 && evaluados >= Math.ceil(totalModules * 0.75)) return "⚡ EXCELENCIA TÉCNICA";
        if (totalModules > 0 && evaluados >= Math.ceil(totalModules * 0.5)) return "🔥 ALUMNO AVANZADO";
        if (totalModules > 0 && evaluados >= Math.ceil(totalModules * 0.25)) return "👍 EN PROGRESO SÓLIDO";
        if (evaluados >= 1)  return "⚖️ INICIADO EN EL CICLO";
        return "▫️ ASPIRANTE (Pendiente de evaluar)";
    }

    private static int getDominadasCount(Student student, String code) {
        int count = 0;
        for (model.UserAnswer ua : student.getUserAnswers().values()) {
            if (questionBelongsToModule(ua.getQuestionId(), code)) {
                if (ua.getTimesCorrect() > 0 && "C1".equalsIgnoreCase(ua.getLastCbmLevel())) {
                    count++;
                }
            }
        }
        return count;
    }

    private static int getEnRepasoCount(Student student, String code) {
        int count = 0;
        for (model.UserAnswer ua : student.getUserAnswers().values()) {
            if (questionBelongsToModule(ua.getQuestionId(), code)) {
                if (ua.getTimesIncorrect() > 0 || "C3".equalsIgnoreCase(ua.getLastCbmLevel())) {
                    count++;
                }
            }
        }
        return count;
    }

    private static int getAnsweredQuestionCount(Student student, String code) {
        int count = 0;
        for (model.UserAnswer answer : student.getUserAnswers().values()) {
            if (questionBelongsToModule(answer.getQuestionId(), code)) count++;
        }
        return count;
    }

    private static boolean questionBelongsToModule(String questionId, String code) {
        return AssetLoader.questionBelongsToModule(questionId, code);
    }
}
