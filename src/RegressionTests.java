import controller.TestEngine;
import model.Student;
import model.UserAnswer;
import service.BadgeManager;
import service.CryptoUtils;
import service.ProgressManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public class RegressionTests {

    public static void main(String[] args) throws Exception {
        testLevelBoundaries();
        testUtFilter();
        testGcmRoundTripAndTampering();
        testProgressPersistence();
        System.out.println("Todas las pruebas de regresión han pasado.");
    }

    private static void testLevelBoundaries() {
        assertEquals(0, BadgeManager.calculateLevel(1, 1.99), "nivel 0 inferior");
        assertEquals(1, BadgeManager.calculateLevel(1, 2.0), "nivel 1 inferior");
        assertEquals(2, BadgeManager.calculateLevel(1, 3.5), "nivel 2 inferior");
        assertEquals(3, BadgeManager.calculateLevel(1, 5.0), "nivel 3 inferior");
        assertEquals(4, BadgeManager.calculateLevel(1, 6.5), "nivel 4 inferior");
        assertEquals(5, BadgeManager.calculateLevel(1, 8.0), "nivel 5 inferior");
        assertEquals(6, BadgeManager.calculateLevel(1, 10.0), "nivel 6 exacto");
        assertEquals(-1, BadgeManager.calculateLevel(0, 1.0), "datos inconsistentes");
    }

    private static void testUtFilter() {
        Set<Integer> units = TestEngine.parseUtFilter("1, UT3-5, 7");
        assertEquals(5, units.size(), "cantidad de UT");
        assertEquals(true, units.contains(1) && units.contains(3)
            && units.contains(5) && units.contains(7), "contenidos de UT");
        try {
            TestEngine.parseUtFilter("5-3");
            throw new AssertionError("Se aceptó un rango UT inverso");
        } catch (IllegalArgumentException expected) {
        }
    }

    private static void testGcmRoundTripAndTampering() throws Exception {
        String plainText = "{\"pregunta\":\"prueba UTF-8 ñ á\"}";
        String password = "clave-de-prueba";
        byte[] encrypted = CryptoUtils.encryptStringToBytes(plainText, password);
        String decrypted = CryptoUtils.decryptStreamToString(
            new java.io.ByteArrayInputStream(encrypted), password);
        assertEquals(plainText, decrypted, "AES-GCM round-trip");

        byte[] tampered = encrypted.clone();
        tampered[tampered.length - 1] ^= 1;
        try {
            CryptoUtils.decryptStreamToString(
                new java.io.ByteArrayInputStream(tampered), password);
            throw new AssertionError("Se aceptó contenido manipulado");
        } catch (javax.crypto.AEADBadTagException expected) {
        }
    }

    private static void testProgressPersistence() throws Exception {
        Path tempFile = Files.createTempFile("viermont-progress-", ".json");
        try {
            ProgressManager manager = new ProgressManager(tempFile.toString());
            Student student = new Student("STU-TEST", "Prueba", "", BadgeManager.GenderProfile.NEUTRO);
            UserAnswer answer = new UserAnswer("PREG_TEST_001");
            answer.recordAnswer(true, "C2", 123456789L);
            student.addUserAnswer(answer);
            student.getModuleProgress("SI").updateScore(1, 7.5);

            if (!manager.saveProgress(student)) {
                throw new AssertionError("No se pudo guardar el progreso de prueba");
            }
            Student restored = manager.loadProgress();
            UserAnswer restoredAnswer = restored.getUserAnswers().get("PREG_TEST_001");
            if (restoredAnswer == null) {
                throw new AssertionError("No se restauró la respuesta");
            }
            assertEquals(1, restoredAnswer.getTimesExposed(), "contador expuesto");
            assertEquals(1, restoredAnswer.getTimesCorrect(), "contador correcto");
            assertEquals("C2", restoredAnswer.getLastCbmLevel(), "nivel CBM");
            assertEquals(123456789L, restoredAnswer.getLastSeenTimestamp(), "marca temporal");
            assertEquals(7.5, restored.getModuleProgress("SI").getMaturityScore(),
                "madurez del módulo");
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static void assertEquals(int expected, int actual, String caseName) {
        if (expected != actual) {
            throw new AssertionError(caseName + ": esperado " + expected + ", obtenido " + actual);
        }
    }

    private static void assertEquals(long expected, long actual, String caseName) {
        if (expected != actual) {
            throw new AssertionError(caseName + ": esperado " + expected + ", obtenido " + actual);
        }
    }

    private static void assertEquals(double expected, double actual, String caseName) {
        if (Double.compare(expected, actual) != 0) {
            throw new AssertionError(caseName + ": esperado " + expected + ", obtenido " + actual);
        }
    }

    private static void assertEquals(boolean expected, boolean actual, String caseName) {
        if (expected != actual) {
            throw new AssertionError(caseName + ": esperado " + expected + ", obtenido " + actual);
        }
    }

    private static void assertEquals(String expected, String actual, String caseName) {
        if (!expected.equals(actual)) {
            throw new AssertionError(caseName + ": esperado " + expected + ", obtenido " + actual);
        }
    }
}
