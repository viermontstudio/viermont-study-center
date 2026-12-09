package ui;

import model.Student;
import service.BadgeManager.GenderProfile;
import service.ConsoleInput;

/**
 * ConsoleUI.java — Interfaz de Consola con Parsers Ultra-Flexibles (v12.0) y Ajustes de Perfil (v6.1).
 * Ubicación en proyecto: src/ui/ConsoleUI.java
 */
public class ConsoleUI {

    private final ConsoleInput input;

    public ConsoleUI(ConsoleInput input) {
        if (input == null) throw new IllegalArgumentException("ConsoleInput no puede ser nulo.");
        this.input = input;
    }



    public int displayMainMenu(Student student) {
        System.out.println("=========================================================================");
        System.out.println("            🎮 APP VIERMONT STUDY CENTER — MENÚ PRINCIPAL");
        System.out.println("=========================================================================");
        System.out.println(" Estudiante: " + student.getName() + " | Perfil: " + student.getGenderProfile().name());
        System.out.println("-------------------------------------------------------------------------");
        System.out.println("   [1] 🌐  CONSULTAR TEORÍA Y APUNTES EN GITHUB");
        System.out.println("   [2] 📝  ESTUDIAR CON TEST (MODO TUTOR)");
        System.out.println("   [3] ⏱️  SIMULACRO DE EXAMEN");
        System.out.println("   [4] 📊  ESTADÍSTICAS Y DIAGNÓSTICO");
        System.out.println("   [5] 👤  PERFIL DE USUARIO Y AJUSTES");
        System.out.println("   [6] 💾  GUARDAR Y SALIR");
        System.out.println("=========================================================================");
        System.out.print(" Selecciona una opción (1-6): ");

        try {
            String line = input.readLine();
            if (line == null) return 6;
            line = line.trim();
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

            String choice = input.readLine();
            if (choice == null) return;
            choice = choice.trim();
            switch (choice) {
                case "1":
                    System.out.println();
                    System.out.print(" Introduce el nuevo nombre del estudiante [Actual: " + student.getName() + "]: ");
                    String newName = input.readLine();
                    if (newName == null) break;
                    newName = newName.trim();
                    if (!newName.isEmpty()) {
                        student.setName(newName);
                        if (progressManager.saveProgress(student)) {
                            System.out.println(" [✔] Nombre actualizado correctamente a: " + student.getName());
                        } else {
                            System.err.println(" [ERROR] El nombre cambió en esta sesión, pero no se guardó en disco.");
                        }
                        System.out.println();
                    } else {
                        System.out.println(" [i] Operación cancelada. Se mantiene el nombre actual.");
                        System.out.println();
                    }
                    break;
                case "2":
                    GenderProfile newProfile = promptGenderSelection(student.getGenderProfile());
                    student.setGenderProfile(newProfile);
                    if (!progressManager.saveProgress(student)) {
                        System.err.println(" [ERROR] El perfil cambió en esta sesión, pero no se guardó en disco.");
                    }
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

        String selection = input.readLine();
        if (selection == null) return currentProfile != null ? currentProfile : GenderProfile.NEUTRO;
        switch (selection.trim()) {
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
        String inputLine = input.readLine();
        if (inputLine == null) return;
        String confirm = inputLine.trim().toUpperCase();

        if (confirm.equals("S") || confirm.equals("SI")) {
            student.clearAllAnswersAndStats();
            if (progressManager.saveProgress(student)) {
                System.out.println(" [✔] Historial y progreso reiniciados correctamente a cero.");
            } else {
                System.err.println(" [ERROR] El progreso se reinició en memoria, pero no pudo guardarse en disco.");
            }
            System.out.println();
        } else {
            System.out.println(" [i] Operación cancelada. Tus datos se mantienen intactos.");
            System.out.println();
        }
    }
}
