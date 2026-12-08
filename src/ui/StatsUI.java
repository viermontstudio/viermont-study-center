package ui;

import model.Student;
import service.BadgeManager;
import service.BadgeManager.GenderProfile;
import service.BadgeManager.ModuleProgress;

import java.io.File;
import java.io.InputStream;
import java.util.Scanner;

/**
 * StatsUI.java — Interfaz de Consola para Estadísticas Limpias (v12.0) + Gamificación (v6.1).
 * Total Insignias: 90
 * Detección dinámica de archivos JSON para preguntas reales.
 * 
 * Ubicación en proyecto: src/ui/StatsUI.java
 */
public class StatsUI {

    private static final Scanner scanner = new Scanner(System.in);

    public static final String[][] MODULE_CATALOG = {
        {"PR", "Programación"},
        {"BD", "Bases de Datos"},
        {"SI", "Sistemas Informáticos"},
        {"ED", "Entornos de Desarrollo"},
        {"LM", "Lenguajes de Marcas"},
        {"IPE_1", "IP Empleabilidad 1"},
        {"ING", "Inglés Técnico"},
        {"AD", "Acceso a Datos"},
        {"DI", "Desarrollo Interfaces"},
        {"PMDM", "Prog. Multimedia y Móv."},
        {"SGE", "Sist. Gestión Empresarial"},
        {"IPE_2", "IP Empleabilidad 2"},
        {"PROY", "Proyecto Integrado"}
    };

    public static void displayStatsMenu(Student student) {
        displayStatsMenu(student, scanner);
    }

    public static void displayStatsMenu(Student student, Scanner sc) {
        Scanner localScanner = (sc != null) ? sc : scanner;
        boolean back = false;
        while (!back) {
            System.out.println("=========================================================================");
            System.out.println("        📊 PANEL DE ESTADÍSTICAS Y PROGRESO DE MÓDULOS");
            System.out.println("=========================================================================");
            System.out.println(" Estudiante: " + student.getName() + " | Perfil: " + student.getGenderProfile().name());
            System.out.println("-------------------------------------------------------------------------");
            System.out.println("   [1] 🎯  Diana Radial Global (13 Módulos del Ciclo DAM)");
            System.out.println("   [2] 🔍  Detalle y Diagnóstico por Módulo Seleccionado");
            System.out.println("   [3] 🏅  Resumen de Insignias y Niveles Alcanzados");
            System.out.println("   [0] ⬅️   Volver al Menú Principal");
            System.out.println("=========================================================================");
            System.out.print(" Selecciona una opción (0-3): ");

            String choice = localScanner.nextLine().trim();
            switch (choice) {
                case "1":
                    displayRadialTarget(student);
                    break;
                case "2":
                    promptModuleDetail(student, localScanner);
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
        System.out.println("                  🎯 2.1. DIANA RADIAL GLOBAL DE DOMINIO — CICLO DAM");
        System.out.println("=========================================================================================");
        
        GenderProfile profile = student.getGenderProfile();

        System.out.printf(" %-26s | %-18s | %-12s | %s%n", "MÓDULO", "DOMINIO ESTADÍSTICO", "COBERTURA", "NIVEL ALCANZADO");
        System.out.println("-----------------------------------------------------------------------------------------");

        int totalEvaluados = 0;
        int totalDominados = 0;
        double sumaNotas = 0.0;

        for (String[] mod : MODULE_CATALOG) {
            String code = mod[0];
            String fullName = mod[1];

            ModuleProgress mp = student.getModuleProgress(code);
            double score = mp.getMaturityScore();
            int lvl = mp.getCurrentLevel();
            
            if (mp.getTimesExposed() > 0) {
                totalEvaluados++;
                sumaNotas += score;
            }
            if (lvl == 7) totalDominados++;

            String asciiBar = renderProgressBar(score);
            String badgeTitle = BadgeManager.getBadgeTitle(code, lvl, profile);
            String icon = (lvl == 7) ? "👑" : (lvl >= 5) ? "⚡" : (lvl >= 3) ? "👍" : "▫️";

            if (lvl == 0) {
                System.out.printf(" %-26s | %5.2f / 10.0 pts   | [%-10s] | Nivel 0 — Inexplorado%n",
                        fullName, score, asciiBar);
            } else {
                System.out.printf(" %-26s | %5.2f / 10.0 pts   | [%-10s] | %s Nivel %d: %s%n",
                        fullName, score, asciiBar, icon, lvl, badgeTitle);
            }
        }

        double notaMediaGlobal = (totalEvaluados > 0) ? (sumaNotas / totalEvaluados) : 0.0;
        double pctEvaluados = (totalEvaluados / 13.0) * 100.0;
        String globalBar = renderProgressBar(notaMediaGlobal);

        System.out.println("-----------------------------------------------------------------------------------------");
        System.out.printf(" Nota Media Global del Ciclo DAM:   %5.2f / 10.0 pts%n", notaMediaGlobal);
        System.out.printf(" Módulos Evaluados:                %d de 13 módulos (%.1f%%)%n", totalEvaluados, pctEvaluados);
        System.out.printf(" Avance Global del Ciclo DAM:      [%-10s] %.1f%%%n", globalBar, pctEvaluados);
        System.out.println(" Perfil de Rendimiento:            " + calculateStudentRankLabel(totalEvaluados, totalDominados));
        System.out.println("=========================================================================================");
        System.out.println();
    }
    private static void promptModuleDetail(Student student, Scanner localScanner) {
        System.out.println();
        System.out.println(" Selecciona el módulo a consultar:");
        for (int i = 0; i < MODULE_CATALOG.length; i++) {
            System.out.printf("   [%2d] %s (%s)%n", (i + 1), MODULE_CATALOG[i][1], MODULE_CATALOG[i][0]);
        }
        System.out.println("-------------------------------------------------------------------------");
        System.out.print(" Introduce el número o código del módulo (1-13 o PR, BD...): ");

        String input = localScanner.nextLine().trim();
        if (input.isEmpty()) return;

        String code = resolveModuleCode(input);
        if (code == null) {
            System.out.println(" [!] Módulo no válido. Operación cancelada.");
            System.out.println();
            return;
        }

        ModuleProgress mp = student.getModuleProgress(code);
        GenderProfile profile = student.getGenderProfile();
        int totalQuestions = getModuleTotalQuestions(code);
        int respondidas = mp.getTimesExposed();
        String fullName = getModuleName(code);

        System.out.println();
        System.out.println("=========================================================================================");
        System.out.printf("             🔍 2.2. DIAGNÓSTICO DETALLADO — %s [%s]%n", fullName.toUpperCase(), code);
        System.out.println("=========================================================================================");
        System.out.printf(" Nota Media del Módulo:       %5.2f / 10.0 pts%n", mp.getMaturityScore());
        
        if (totalQuestions == 0) {
            System.out.println(" Preguntas Respondidas:       0 / 0 preguntas disponibles");
            System.out.println(" Nivel Actual:                Nivel 0 — Inexplorado (Sin preguntas cargadas)");
            System.out.println("-----------------------------------------------------------------------------------------");
            System.out.println(" Estado de Preguntas:");
            System.out.println("   • Dominadas (C1 Correctas):     0 preguntas");
            System.out.println("   • En Repaso (Dudas/Fallos):     0 preguntas");
            System.out.println("   • Pendientes de Ver:            0 preguntas");
        } else {
            System.out.printf(" Preguntas Respondidas:       %d / %d preguntas%n", respondidas, totalQuestions);
            if (mp.getCurrentLevel() == 0) {
                System.out.println(" Nivel Actual:                Nivel 0 — Inexplorado");
            } else {
                System.out.printf(" Nivel Actual:                Nivel %d (%s)%n", 
                        mp.getCurrentLevel(), BadgeManager.getBadgeTitle(code, mp.getCurrentLevel(), profile));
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

        for (String[] mod : MODULE_CATALOG) {
            String code = mod[0];
            String fullName = mod[1];
            ModuleProgress progress = student.getModuleProgress(code);
            
            if (progress.getCurrentLevel() == 7) {
                completedWorlds++;
            }
            totalInsigniasDesbloqueadas += progress.getUnlockedBadges().size();

            int lvl = progress.getCurrentLevel();
            if (lvl == 0) {
                System.out.printf("  %-26s Nivel 0 — Inexplorado%n", fullName);
            } else {
                String badgeTitle = BadgeManager.getBadgeTitle(code, lvl, profile);
                String prefixIcon = (lvl == 7) ? "👑" : (lvl >= 5) ? "⚡" : "👍";
                System.out.printf("  %-26s %s Nivel %d: %s (Nota: %.2f)%n", 
                        fullName, prefixIcon, lvl, badgeTitle, progress.getMaturityScore());
            }
        }

        System.out.println("-----------------------------------------------------------------------------------------");
        System.out.printf(" Insignias obtenidas:          %d / 90%n", totalInsigniasDesbloqueadas);
        System.out.printf(" Módulos completados al 100%%: %d / 13%n", completedWorlds);

        if (student.hasReachedSiliconSingularity()) {
            System.out.println();
            System.out.println("=========================================================================================");
            System.out.println(" 🌟 ¡MAESTRÍA GLOBAL ALCANZADA! CARTA DE DIPLOMA TÉCNICO DESBLOQUEADA");
            System.out.println("-----------------------------------------------------------------------------------------");
            System.out.printf(" 👑 TÍTULO OFICIAL: [%s]%n", BadgeManager.getGlobalSiliconTitle(profile));
            System.out.println(" 📜 Has dominado los 13 módulos del ciclo DAM completo.");
            System.out.println("=========================================================================================");
        }

        System.out.println("=========================================================================================");
        System.out.println();
    }

    public static String resolveModuleCode(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String clean = input.trim().toUpperCase();

        try {
            int num = Integer.parseInt(clean);
            if (num >= 1 && num <= MODULE_CATALOG.length) {
                return MODULE_CATALOG[num - 1][0];
            }
        } catch (NumberFormatException ignored) {}

        for (String[] mod : MODULE_CATALOG) {
            if (mod[0].equalsIgnoreCase(clean) || mod[1].equalsIgnoreCase(clean)) {
                return mod[0];
            }
        }
        return null;
    }

    public static String getModuleName(String code) {
        for (String[] mod : MODULE_CATALOG) {
            if (mod[0].equalsIgnoreCase(code)) {
                return mod[1];
            }
        }
        return code;
    }

    /**
     * Detección dinámica de archivos JSON existentes para cada módulo.
     * Revisa src/xx-utYY.json, ./xx-utYY.json y el classpath.
     */
    public static int getModuleTotalQuestions(String code) {
        if (code == null) return 0;
        String modLower = code.toLowerCase().replace("_", "");
        
        int totalFound = 0;
        for (int ut = 1; ut <= 15; ut++) {
            String numStr = String.format("%02d", ut);
            String jsonName = modLower + "-ut" + numStr + ".json";
            String encName = modLower + "-ut" + numStr + ".enc";
            
            File fSrcJson = new File("src/" + jsonName);
            File fRootJson = new File(jsonName);
            File fSrcEnc = new File("src/" + encName);
            File fRootEnc = new File(encName);
            
            if (fSrcJson.exists() || fRootJson.exists() || fSrcEnc.exists() || fRootEnc.exists()) {
                totalFound += 30; // 30 preguntas por UT en los archivos reales
            } else {
                try (InputStream is = StatsUI.class.getClassLoader().getResourceAsStream(encName)) {
                    if (is != null) {
                        totalFound += 30;
                    } else {
                        try (InputStream isJson = StatsUI.class.getClassLoader().getResourceAsStream(jsonName)) {
                            if (isJson != null) totalFound += 30;
                        } catch (Exception ignored) {}
                    }
                } catch (Exception ignored) {}
            }
        }

        return totalFound;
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

    private static String calculateStudentRankLabel(int evaluados, int dominados) {
        if (dominados == 13) return "👑 TÉCNICO SUPERIOR DAM — MAESTRÍA COMPLETA";
        if (evaluados >= 10) return "⚡ EXCELENCIA TÉCNICA";
        if (evaluados >= 7)  return "🔥 ALUMNO AVANZADO";
        if (evaluados >= 4)  return "👍 EN PROGRESO SÓLIDO";
        if (evaluados >= 1)  return "⚖️ INICIADO EN EL CICLO";
        return "▫️ ASPIRANTE (Pendiente de evaluar)";
    }

    private static int getDominadasCount(Student student, String code) {
        int count = 0;
        for (model.UserAnswer ua : student.getUserAnswers().values()) {
            if (ua.getQuestionId().contains("_" + code.toLowerCase() + "_") || ua.getQuestionId().contains("_" + code + "_")) {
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
            if (ua.getQuestionId().contains("_" + code.toLowerCase() + "_") || ua.getQuestionId().contains("_" + code + "_")) {
                if (ua.getTimesIncorrect() > 0 || "C3".equalsIgnoreCase(ua.getLastCbmLevel())) {
                    count++;
                }
            }
        }
        return count;
    }
}
