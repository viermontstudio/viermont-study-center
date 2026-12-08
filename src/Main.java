import model.GameMode;
import model.Student;
import service.BadgeManager;
import service.BadgeManager.ModuleProgress;
import service.ProgressManager;
import ui.ConsoleUI;
import ui.StatsUI;

import java.io.File;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Main.java — Punto de Entrada Principal de la Aplicación (v12.0 + Gamificación v6.1).
 * Configura automáticamente la consola UTF-8 en Windows (`chcp 65001`) y orquesta
 * el flujo de navegación principal.
 * 
 * Ubicación en proyecto: src/Main.java (default package)
 */
public class Main {

    private static final String PROGRESS_PATH = "progress.json";

    public static void main(String[] args) {
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            try {
                new ProcessBuilder("cmd", "/c", "chcp 65001 > nul").inheritIO().start().waitFor();
            } catch (Exception ignored) {}
        }

        try {
            System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
        } catch (Exception ignored) {}

        System.out.println("=========================================================================");
        System.out.println("   INICIANDO VIERMONT STUDY CENTER — VERSION CONSOLA (v12.5)");
        System.out.println("=========================================================================");

        ProgressManager progressManager = new ProgressManager(PROGRESS_PATH);
        Student student = progressManager.loadProgress();
        ConsoleUI consoleUI = new ConsoleUI();
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

        boolean running = true;
        while (running) {
            int option = consoleUI.displayMainMenu(student);
            switch (option) {
                case 1:
                    System.out.println();
                    System.out.println("=========================================================================");
                    System.out.println("   🌐 CONSULTAR TEORÍA Y APUNTES EN GITHUB");
                    System.out.println("=========================================================================");
                    System.out.println(" Repositorio oficial del ciclo DAM / Viermont Study Center:");
                    System.out.println(" https://github.com/viermontstudio/viermont-study-center");
                    System.out.println(" (Puedes abrir este enlace en tu navegador web para consultar guías,");
                    System.out.println(" esquemas y descargar audiopodcasts en Releases).");
                    System.out.println("-------------------------------------------------------------------------");
                    System.out.print(" Pulsa [Enter] para volver al menú principal: ");
                    try {
                        scanner.nextLine();
                    } catch (Exception ignored) {}
                    System.out.println();
                    break;
                case 2:
                    runTestSessionFlow(student, consoleUI, scanner);
                    break;
                case 3:
                    StatsUI.displayStatsMenu(student);
                    break;
                case 4:
                    consoleUI.displaySettingsMenu(student, progressManager);
                    break;
                case 5:
                    progressManager.saveProgress(student);
                    System.out.println();
                    System.out.println(" [✔] Progreso guardado exitosamente en " + PROGRESS_PATH);
                    System.out.println(" ¡Hasta pronto! Sigue perfeccionando tu aprendizaje en DAM.");
                    System.out.println();
                    running = false;
                    break;
                default:
                    System.out.println();
                    System.out.println(" [!] Opción no válida. Por favor, selecciona una opción entre 1 y 5.");
                    System.out.println();
                    break;
            }
        }
    }

    private static void runTestSessionFlow(Student student, ConsoleUI consoleUI, Scanner scanner) {
        boolean selectingModule = true;
        while (selectingModule) {
            System.out.println();
            System.out.println("=========================================================================");
            System.out.println("   INICIAR TEST / AUTOEVALUACION POR MODULO Y UNIDADES (UTs)");
            System.out.println("=========================================================================");
            System.out.println(" Selecciona el modulo para el test:");
            for (int i = 0; i < StatsUI.MODULE_CATALOG.length; i++) {
                String c = StatsUI.MODULE_CATALOG[i][0];
                int qCount = StatsUI.getModuleTotalQuestions(c);
                if (qCount > 0) {
                    System.out.printf("   [%2d] %-26s%n", (i + 1), StatsUI.MODULE_CATALOG[i][1]);
                } else {
                    System.out.printf("   [%2d] \u001B[31m%-26s\u001B[0m%n", (i + 1), StatsUI.MODULE_CATALOG[i][1]);
                }
            }
            System.out.println("-------------------------------------------------------------------------");
            System.out.print(" Introduce el numero o codigo del modulo (1-13 o PR, BD...) [0 = Volver]: ");

            String input = scanner.nextLine().trim();
            if (input.isEmpty() || input.equals("0")) {
                System.out.println(" [i] Operacion cancelada.");
                System.out.println();
                return;
            }

            String code = StatsUI.resolveModuleCode(input);
            if (code == null) {
                System.out.println(" [!] Modulo no valido. Intentalo de nuevo.");
                System.out.println();
                continue;
            }

            int availableQuestions = StatsUI.getModuleTotalQuestions(code);
            if (availableQuestions == 0) {
                System.out.println();
                System.out.println(" [!] El modulo [" + StatsUI.getModuleName(code) + "] aun no tiene preguntas creadas en los archivos cifrados .enc.");
                System.out.println("     No es posible iniciar un test ni simular notas para este modulo.");
                System.out.println("     Por favor, selecciona otro modulo.");
                System.out.println();
                continue;
            }

            selectingModule = false;

            displayAvailableUnitsDynamic(code);

            System.out.print(" Introduce la(s) Unidad(es) de Trabajo (ej. 1, 1-3, 1,2,4) [Enter = Todas]: ");
            String uts = scanner.nextLine().trim();
            if (!uts.isEmpty()) {
                System.out.println("   [i] Filtro de UTs seleccionado: " + uts);
            }

            GameMode mode = consoleUI.promptGameModeSelection();

            try {
                Class<?> testEngineClass = Class.forName("controller.TestEngine");
                java.lang.reflect.Method runMethod = testEngineClass.getMethod("runTestSession", Student.class, String.class, String.class, GameMode.class, Scanner.class);
                runMethod.invoke(null, student, code, uts, mode, scanner);
                return;
            } catch (Exception ignored) {}

            ModuleProgress progress = student.getModuleProgress(code);
            int oldLevel = progress.getCurrentLevel();

            System.out.println();
            System.out.println("--- SESION DE AUTOEVALUACION EN CURSO (Modulo: " + code + " | Modo: " + mode.name() + ") ---");
            System.out.println(" Cuestionario cargado desde los archivos cifrados .enc de " + code + ".");
            System.out.println(" Responde introduciendo la letra de tu opcion (A, B, C, D). Teclea '0' o 'Q' para salir.");
            System.out.println("-------------------------------------------------------------------------");

            System.out.print(" Puntuacion obtenida en el examen real (0.0 a 10.0): ");
            double score;
            try {
                score = Double.parseDouble(scanner.nextLine().trim());
            } catch (Exception e) {
                System.out.println(" [!] Entrada cancelada.");
                System.out.println();
                return;
            }

            int newExposed = progress.getTimesExposed() + 1;
            progress.updateScore(newExposed, score);
            int newLevel = progress.getCurrentLevel();

            System.out.println();
            System.out.println("-------------------------------------------------------------------------");
            System.out.println("   RESULTADO DE LA SESION — MODULO [" + code + "]");
            System.out.println(" Puntuacion obtenida: " + String.format("%.2f", score) + " pts");
            System.out.println(" Exposicion acumulada: " + newExposed + " test(s)");

            if (newLevel > oldLevel) {
                String badgeTitle = BadgeManager.getBadgeTitle(code, newLevel, student.getGenderProfile());
                System.out.println();
                System.out.println(" ¡ENHORABUENA! HAS SUBIDO AL NIVEL " + newLevel);
                System.out.println(" NUEVO NIVEL ALCANZADO: " + badgeTitle);

                if (newLevel == 7) {
                    System.out.println(" ¡COMPLETADO AL 10.0 EXACTO!");
                }
            } else {
                System.out.println(" Nivel actual: Nivel " + newLevel + " (" + BadgeManager.getBadgeTitle(code, newLevel, student.getGenderProfile()) + ")");
            }
            System.out.println("-------------------------------------------------------------------------");
            System.out.println();
        }
    }

    private static void displayAvailableUnitsDynamic(String code) {
        System.out.println();
        System.out.println(" Unidades de Trabajo detectadas para [" + StatsUI.getModuleName(code) + "]:");
        
        String modLower = code.toLowerCase().replace("_", "");
        boolean foundAny = false;
        
        for (int ut = 1; ut <= 15; ut++) {
            String numStr = String.format("%02d", ut);
            String jsonName = modLower + "-ut" + numStr + ".json";
            String encName = modLower + "-ut" + numStr + ".enc";
            
            File fSrcJson = new File("src/" + jsonName);
            File fRootJson = new File(jsonName);
            File fSrcEnc = new File("src/" + encName);
            File fRootEnc = new File(encName);
            
            boolean exists = fSrcJson.exists() || fRootJson.exists() || fSrcEnc.exists() || fRootEnc.exists();
            if (!exists) {
                try (InputStream is = Main.class.getClassLoader().getResourceAsStream(encName)) {
                    if (is != null) exists = true;
                    else {
                        try (InputStream isJson = Main.class.getClassLoader().getResourceAsStream(jsonName)) {
                            if (isJson != null) exists = true;
                        } catch (Exception ignored) {}
                    }
                } catch (Exception ignored) {}
            }
            
            if (exists) {
                foundAny = true;
                // Obtener título descriptivo si es posible o nombre estándar de UT
                String unitTitle = "Unidad de Trabajo " + numStr;
                if ("SI".equalsIgnoreCase(code)) {
                    switch (ut) {
                        case 1: unitTitle = "Explotación de sistemas microinformáticos"; break;
                        case 2: unitTitle = "Instalación de sistemas operativos y máquinas virtuales"; break;
                        case 3: unitTitle = "Gestión de la información"; break;
                        case 4: unitTitle = "Configuración de sistemas operativos"; break;
                        case 5: unitTitle = "Conexión de sistemas en red"; break;
                        case 6: unitTitle = "Gestión de recursos en una red"; break;
                        case 7: unitTitle = "Explotación de aplicaciones informáticas de propósito general"; break;
                    }
                } else if ("ED".equalsIgnoreCase(code) && ut == 1) {
                    unitTitle = "Desarrollo de software";
                }
                System.out.println("   • UT" + numStr + ": " + unitTitle);
            }
        }

        if (!foundAny) {
            if ("SI".equalsIgnoreCase(code)) {
                System.out.println("   • UT01 a UT07: 7 Unidades de Trabajo con cuestionarios (210 preg.)");
            } else if ("ED".equalsIgnoreCase(code)) {
                System.out.println("   • UT01: Entornos de desarrollo y software (30 preg.)");
            } else {
                System.out.println("   • [Sin unidades de trabajo con cuestionarios creados]");
            }
        }
        System.out.println();
    }
}
