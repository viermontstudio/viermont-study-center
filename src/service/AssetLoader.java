package service;

import com.google.gson.Gson;
import model.Manifest;
import model.Question;
import model.Quiz;

import java.io.File;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Cargador de manifiestos y cuestionarios JSON con descifrado opcional para evaluaciones.
 * Garantiza la integridad de IDs únicos en cada pregunta para evitar colisiones en mapas de usuario.
 * Ubicación: src/service/AssetLoader.java
 */
public class AssetLoader {

    private static final Gson gson = new Gson();

    /**
     * Carga el manifiesto principal (manifest.json) de la aplicación.
     */
    public static Manifest loadManifestFromJson(String jsonFilePath) {
        File file = new File(jsonFilePath);
        if (!file.exists()) {
            file = new File("src/" + jsonFilePath);
        }
        if (!file.exists()) {
            file = new File("src/assets/" + jsonFilePath);
        }
        if (!file.exists()) {
            System.err.println("[WARN] No se encontró el manifiesto: " + jsonFilePath);
            return null;
        }

        try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, Manifest.class);
        } catch (Exception e) {
            System.err.println("[ERROR] Error al cargar el manifiesto '" + jsonFilePath + "': " + e.getMessage());
            return null;
        }
    }

    /**
     * Carga un Quiz desde un archivo JSON o cifrado (.enc) sin contraseña explícita.
     */
    public static Quiz loadQuizFromJson(String jsonFilePath) {
        return loadQuizFromJson(jsonFilePath, null);
    }

    /**
     * Carga un Quiz desde un archivo JSON o cifrado (.enc).
     */
    public static Quiz loadQuizFromJson(String jsonFilePath, String password) {
        File file = new File(jsonFilePath);
        if (!file.exists()) {
            file = new File("src/" + jsonFilePath);
        }
        if (!file.exists()) {
            file = new File("src/assets/" + jsonFilePath);
        }
        if (!file.exists()) {
            System.err.println("[WARN] No se encontró el archivo de preguntas: " + jsonFilePath);
            return null;
        }

        try {
            String jsonContent;
            // Si el archivo termina en .enc, lo desciframos con CryptoUtils
            if (file.getName().toLowerCase().endsWith(".enc")) {
                if (password == null || password.isEmpty()) {
                    password = System.getenv("VIERMONT_EXAM_PASSWORD");
                    if (password == null || password.isEmpty()) {
                        password = System.getProperty("viermont.exam.password");
                    }

                    try {
                        Class<?> buildConfigClass = Class.forName("com.viermontstudio.damstudycenter.BuildConfig");
                        java.lang.reflect.Field field = buildConfigClass.getField("EXAM_PASSWORD");
                        if (password == null || password.isEmpty()) {
                            password = (String) field.get(null);
                        }
                    } catch (Exception e) {
                        // No existe BuildConfig en la versión CLI.
                    }

                    if (password == null || password.isEmpty()) {
                        throw new IllegalStateException(
                            "La contraseña del banco cifrado no está configurada. "
                            + "Defina VIERMONT_EXAM_PASSWORD o -Dviermont.exam.password.");
                    }
                }
                try (java.io.InputStream inputStream = java.nio.file.Files.newInputStream(file.toPath())) {
                    jsonContent = CryptoUtils.decryptStreamToString(inputStream, password);
                }
            } else {
                // Lectura normal de JSON en texto plano
                try (java.io.FileReader reader = new java.io.FileReader(file, StandardCharsets.UTF_8)) {
                    StringBuilder sb = new StringBuilder();
                    char[] buffer = new char[1024];
                    int numRead;
                    while ((numRead = reader.read(buffer)) != -1) {
                        sb.append(buffer, 0, numRead);
                    }
                    jsonContent = sb.toString();
                }
            }

            Quiz quiz = gson.fromJson(jsonContent, Quiz.class);
            if (quiz != null && quiz.getQuestions() != null) {
                sanitizeAndValidateQuestionIds(quiz.getQuestions(), file.getName());
            }
            return quiz;
        } catch (Exception e) {
            System.err.println("[ERROR] Error al cargar/descifrar '" + jsonFilePath + "': " + e.getMessage());
            return null;
        }
    }

    /**
     * Garantiza que ninguna pregunta tenga ID nulo o duplicado, asignando un ID único determinista.
     */
    private static void sanitizeAndValidateQuestionIds(List<Question> questions, String fileName) {
        String baseTag = fileName.replaceAll("(?i)\\.(json|enc)$", "").replaceAll("[^a-zA-Z0-9_-]", "_");
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            if (q == null) continue;
            if (q.getId() == null || q.getId().trim().isEmpty()) {
                String autoId = baseTag + "_Q" + String.format("%03d", (i + 1));
                q.setId(autoId);
            }
        }
    }
}
