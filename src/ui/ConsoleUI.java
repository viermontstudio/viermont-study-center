package ui;

import model.GameMode;
import model.Student;
import service.BadgeManager.GenderProfile;

import java.util.Scanner;

/**
 * ConsoleUI.java — Interfaz de Consola con Parsers Ultra-Flexibles (v12.0) y Ajustes de Perfil (v6.1).
 * Ubicación en proyecto: src/ui/ConsoleUI.java
 */
public class ConsoleUI {

    private final Scanner scanner;

    public ConsoleUI() {
        this.scanner = new Scanner(System.in);
    }

    public ConsoleUI(Scanner scanner) {
        this.scanner = (scanner != null) ? scanner : new Scanner(System.in);
    }



    public int displayMainMenu(Student student) {
        System.out.println("=========================================================================");
        System.out.println("            🎮 APP VIERMONT STUDY CENTER — MENÚ PRINCIPAL");
        System.out.println("=========================================================================");
        System.out.println(" Estudiante: " + student.getName() + " | Perfil: " + student.getGenderProfile().name());
        System.out.println("-------------------------------------------------------------------------");
        System.out.println("   [1] 🌐  CONSULTAR TEORÍA Y APUNTES EN GITHUB");
        System.out.println("   [2] 📝  INICIAR TEST / AUTOEVALUACIÓN");
        System.out.println("   [3] 📊  PANEL DE ESTADÍSTICAS");
        System.out.println("   [4] 👤  PERFIL DE USUARIO Y AJUSTES");
        System.out.println("   [5] 💾  GUARDAR Y SALIR");
        System.out.println("=========================================================================");
        System.out.print(" Selecciona una opción (1-5): ");

        try {
            String line = scanner.nextLine().trim();
            return Integer.parseInt(line);
        } catch (Exception e) {
            return -1;
        }
    }

    public void displaySettingsMenu(Student student, service.ProgressManager progressManager) {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("=========================================================================");
            System.out.println("        👤 PERFIL DE USUARIO Y AJUSTES DE SISTEMA");
            System.out.println("=========================================================================");
            System.out.println("   [1] ✏️   Cambiar Nombre de Estudiante (Actual: " + student.getName() + ")");
            System.out.println("   [2] 👤  Cambiar Perfil de Avatar y Género (Actual: " + student.getGenderProfile().name() + ")");
            System.out.println("   [3] 🔄  Reiniciar Historial y Estadísticas de Estudio");
            System.out.println("   [0] ⬅️   Volver al Menú Principal");
            System.out.println("=========================================================================");
            System.out.print(" Selecciona una opción (0-3): ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    System.out.println();
                    System.out.print(" Introduce el nuevo nombre del estudiante [Actual: " + student.getName() + "]: ");
                    String newName = scanner.nextLine().trim();
                    if (!newName.isEmpty()) {
                        student.setName(newName);
                        progressManager.saveProgress(student);
                        System.out.println(" [✔] Nombre actualizado correctamente a: " + student.getName());
                        System.out.println();
                    } else {
                        System.out.println(" [i] Operación cancelada. Se mantiene el nombre actual.");
                        System.out.println();
                    }
                    break;
                case "2":
                    GenderProfile newProfile = promptGenderSelection(student.getGenderProfile());
                    student.setGenderProfile(newProfile);
                    progressManager.saveProgress(student);
                    break;
                case "3":
                    promptResetStatistics(student, progressManager);
                    break;
                case "0":
                    back = true;
                    break;
                default:
                    System.out.println();
                    System.out.println(" [!] Opción no válida. Selecciona entre 0 y 3.");
                    System.out.println();
                    break;
            }
        }
    }

    public GameMode promptGameModeSelection() {
        while (true) {
            System.out.println();
            System.out.println("-------------------------------------------------------------------------");
            System.out.println(" 🎮 SELECCIÓN DE MODO DE ESTUDIO");
            System.out.println("-------------------------------------------------------------------------");
            System.out.println("   [1] ⏱️  Simulacro de Examen");
            System.out.println("   [2] 🏫 Modo Tutor");
            System.out.println("-------------------------------------------------------------------------");
            System.out.print(" Selecciona un modo (1-2) [Por defecto: 1]: ");

            String input = scanner.nextLine().trim();
            if (input.isEmpty() || input.equals("1")) {
                System.out.println(" [✔] Modo seleccionado: SIMULACRO DE EXAMEN");
                System.out.println();
                return GameMode.SIMULACRO;
            } else if (input.equals("2")) {
                System.out.println(" [✔] Modo seleccionado: MODO TUTOR");
                System.out.println();
                return GameMode.TUTOR;
            } else {
                System.out.println();
                System.out.println(" [!] Opción no válida. Por favor, selecciona 1 o 2.");
                System.out.println();
            }
        }
    }

    public GenderProfile promptGenderSelection(GenderProfile currentProfile) {
        System.out.println();
        System.out.println("=========================================================================");
        System.out.println("   👤 CONFIGURACIÓN DE PERFIL DE AVATAR Y GÉNERO");
        System.out.println("=========================================================================");
        System.out.println("   [1] ♂️   Perfil Masculino");
        System.out.println("   [2] ♀️   Perfil Femenino");
        System.out.println("   [3] ⚧️   Perfil Neutro");
        System.out.println("-------------------------------------------------------------------------");
        System.out.print(" Opciones (1-3) [Actual: " + (currentProfile != null ? currentProfile.name() : "NEUTRO") + "]: ");

        String input = scanner.nextLine().trim();
        switch (input) {
            case "1":
                System.out.println(" [✔] Perfil configurado a: MASCULINO ♂");
                System.out.println();
                return GenderProfile.MASCULINO;
            case "2":
                System.out.println(" [✔] Perfil configurado a: FEMENINO ♀");
                System.out.println();
                return GenderProfile.FEMENINO;
            case "3":
                System.out.println(" [✔] Perfil configurado a: NEUTRO ⚧");
                System.out.println();
                return GenderProfile.NEUTRO;
            default:
                System.out.println(" [i] Se mantiene el perfil actual.");
                System.out.println();
                return (currentProfile != null) ? currentProfile : GenderProfile.NEUTRO;
        }
    }

    private void promptResetStatistics(Student student, service.ProgressManager progressManager) {
        System.out.println();
        System.out.println("-------------------------------------------------------------------------");
        System.out.println(" ⚠️ ATENCIÓN: REINICIAR TODO EL HISTORIAL Y PROGRESO DE ESTUDIO");
        System.out.println("-------------------------------------------------------------------------");
        System.out.println(" Esta acción BORRARÁ PERMANENTEMENTE todo el registro de respuestas,");
        System.out.println(" las notas medias de los módulos y las insignias obtenidas.");
        System.out.print(" ¿Estás seguro de que deseas borrar todo tu progreso actual? (S/N): ");
        String confirm = scanner.nextLine().trim().toUpperCase();

        if (confirm.equals("S") || confirm.equals("SI")) {
            student.clearAllAnswersAndStats();
            progressManager.saveProgress(student);
            System.out.println(" [✔] Historial y progreso reiniciados correctamente a cero.");
            System.out.println();
        } else {
            System.out.println(" [i] Operación cancelada. Tus datos se mantienen intactos.");
            System.out.println();
        }
    }
}
