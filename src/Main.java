import model.GameMode;
import model.Student;
import service.AssetLoader;
import service.ConsoleInput;
import service.ProgressManager;
import service.ModuleCatalog;
import ui.ConsoleUI;
import ui.StatsUI;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

        if (!configureExamPassword()) {
            AssetLoader.clearSessionPassword();
            return;
        }
        model.Manifest manifest = AssetLoader.loadManifestFromJson("manifest.json");
        if (manifest == null) {
            System.err.println();
            System.err.println(" [ERROR] No se pudo abrir el manifiesto cifrado.");
            System.err.println("         La clave puede ser incorrecta o el archivo .enc puede estar dañada.");
            System.err.println("         Corrige la clave y vuelve a iniciar el programa.");
            AssetLoader.clearSessionPassword();
            return;
        }

        ProgressManager progressManager = new ProgressManager(PROGRESS_PATH);
        Student student = progressManager.loadProgress();
        ConsoleInput input = new ConsoleInput(new Scanner(System.in, StandardCharsets.UTF_8));
        ConsoleUI consoleUI = new ConsoleUI(input);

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
                    if (input.readLine() == null) running = false;
                    System.out.println();
                    break;
                case 2:
                    runTestSessionFlow(student, input, progressManager, GameMode.TUTOR);
                    break;
                case 3:
                    runTestSessionFlow(student, input, progressManager, GameMode.SIMULACRO);
                    break;
                case 4:
                    StatsUI.displayStatsMenu(student, input);
                    break;
                case 5:
                    consoleUI.displaySettingsMenu(student, progressManager);
                    break;
                case 6:
                    System.out.println();
                    if (progressManager.saveProgress(student)) {
                        System.out.println(" [✔] Progreso guardado exitosamente en " + PROGRESS_PATH);
                    } else {
                        System.err.println(" [ERROR] No se pudo guardar el progreso en " + PROGRESS_PATH + ".");
                    }
                    System.out.println(" ¡Hasta pronto! Sigue perfeccionando tu aprendizaje.");
                    System.out.println();
                    running = false;
                    break;
                default:
                    System.out.println();
                    System.out.println(" [!] Opción no válida. Por favor, selecciona una opción entre 1 y 6.");
                    System.out.println();
                    break;
            }
        }
        AssetLoader.clearSessionPassword();
    }

    private static boolean configureExamPassword() {
        if (AssetLoader.hasConfiguredPassword()) {
            return true;
        }

        java.io.Console console = System.console();
        if (console == null) {
            System.err.println();
            System.err.println(" [ERROR] No hay consola interactiva disponible.");
            System.err.println("         Ejecuta el programa desde Windows Terminal, PowerShell o una consola.");
            System.err.println("         Si prefieres una variable de entorno, configura");
            System.err.println("         VIERMONT_EXAM_PASSWORD en esa misma sesión antes de iniciar.");
            return false;
        }

        char[] password;
        try {
            password = console.readPassword("Clave privada de los bancos de preguntas: ");
        } catch (Exception e) {
            System.err.println(" [ERROR] No se pudo leer la clave de forma segura.");
            return false;
        }
        if (password == null || password.length == 0) {
            System.err.println(" [ERROR] La clave no puede estar vacía.");
            return false;
        }

        AssetLoader.setSessionPassword(password);
        java.util.Arrays.fill(password, '\0');
        return true;
    }

    private static void runTestSessionFlow(Student student, ConsoleInput input,
                                           ProgressManager progressManager, GameMode mode) {
        boolean selectingModule = true;
        while (selectingModule) {
            System.out.println();
            System.out.println("=========================================================================");
            System.out.println("   INICIAR TEST / AUTOEVALUACION POR MODULO Y UNIDADES (UTs)");
            System.out.println("=========================================================================");
            System.out.println(" Selecciona el modulo para el test:");
            java.util.List<model.ModuleInfo> modules = ModuleCatalog.getModules();
            if (modules.isEmpty()) {
                System.out.println(" [!] El manifiesto no define módulos.");
                return;
            }
            for (int i = 0; i < modules.size(); i++) {
                model.ModuleInfo module = modules.get(i);
                String c = module.getId();
                int qCount = StatsUI.getModuleTotalQuestions(c);
                if (qCount > 0) {
                    System.out.printf("   [%2d] %-26s%n", (i + 1), module.getName());
                } else if (qCount < 0) {
                    System.out.printf("   [%2d] %-26s (banco no verificable)%n",
                        (i + 1), module.getName());
                } else {
                    System.out.printf("   [%2d] \u001B[38;5;240m%-26s\u001B[0m%n", (i + 1), module.getName());
                }
            }
            System.out.println("-------------------------------------------------------------------------");
            System.out.printf(" Introduce el numero (1-%d) o codigo del modulo [0 = Volver]: ",
                modules.size());

            String moduleSelection = input.readLine();
            if (moduleSelection == null || moduleSelection.trim().isEmpty()
                || moduleSelection.trim().equals("0")) {
                System.out.println(" [i] Operacion cancelada.");
                System.out.println();
                return;
            }

            String code = StatsUI.resolveModuleCode(moduleSelection);
            if (code == null) {
                System.out.println(" [!] Modulo no valido. Intentalo de nuevo.");
                System.out.println();
                continue;
            }

            int availableQuestions = StatsUI.getModuleTotalQuestions(code);
            if (availableQuestions < 0) {
                System.out.println(" [!] No se pudo verificar el banco cifrado. Comprueba la clave y la integridad del archivo.");
                return;
            }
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
            String unitSelection = input.readLine();
            if (unitSelection == null) return;
            String uts = unitSelection.trim();
            if (!uts.isEmpty()) {
                System.out.println("   [i] Filtro de UTs seleccionado: " + uts);
            }

            controller.TestEngine.runTestSession(student, code, uts, mode, input);
            if (!progressManager.saveProgress(student)) {
                System.err.println(" [ERROR] No se pudo guardar el progreso de la sesión.");
            }
            return;
        }
    }

    private static void displayAvailableUnitsDynamic(String code) {
        System.out.println();
        System.out.println(" Unidades de Trabajo detectadas para [" + StatsUI.getModuleName(code) + "]:");
        model.ModuleInfo moduleInfo = ModuleCatalog.findByCode(code);

        boolean foundAny = false;
        for (java.io.File file : AssetLoader.discoverQuizFiles(code)) {
            Matcher matcher = Pattern.compile("(?i)-ut(\\d+)\\.enc$").matcher(file.getName());
            if (!matcher.find()) continue;
            String unitId = "UT" + String.format("%02d", Integer.parseInt(matcher.group(1)));
            String title = "Unidad de Trabajo " + unitId.substring(2);
            if (moduleInfo != null && moduleInfo.getUnits() != null) {
                for (model.UnitInfo unit : moduleInfo.getUnits()) {
                    String sourceFile = unit.getJsonFile(moduleInfo.getId());
                    if (sourceFile != null && sourceFile.replaceAll("(?i)\\.json$", ".enc")
                        .equalsIgnoreCase(file.getName())) {
                        unitId = unit.getId();
                        title = unit.getTitle();
                        break;
                    }
                }
            }
            System.out.println("   • " + unitId + ": " + title);
            foundAny = true;
        }
        if (!foundAny) System.out.println("   • [Sin bancos cifrados disponibles]");
        System.out.println();
    }
}
