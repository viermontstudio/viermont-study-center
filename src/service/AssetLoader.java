package service;

import com.google.gson.Gson;
import model.Manifest;
import model.Question;
import model.Quiz;

import java.io.File;
import java.io.FileReader;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Cargador de manifiestos y cuestionarios JSON con descifrado opcional para evaluaciones.
 * Garantiza la integridad de IDs únicos en cada pregunta para evitar colisiones en mapas de usuario.
 * Ubicación: src/service/AssetLoader.java
 */
public class AssetLoader {

    private static final Gson gson = new Gson();
    private static volatile String sessionPassword;

    /**
     * Carga el manifiesto principal (manifest.json) de la aplicación.
     */
    public static Manifest loadManifestFromJson(String jsonFilePath) {
        File file = findFile(jsonFilePath);
        if (file == null && "manifest.json".equalsIgnoreCase(new File(jsonFilePath).getName())) {
            file = findFile("manifest.enc");
        }
        if (file == null && "manifest.enc".equalsIgnoreCase(new File(jsonFilePath).getName())) {
            file = findFile("manifest.json");
        }
        if (file == null) {
            System.err.println("[WARN] No se encontró el manifiesto: " + jsonFilePath);
            return null;
        }

        try {
            String content = readContent(file, null);
            Manifest manifest = gson.fromJson(content, Manifest.class);
            if (manifest == null || manifest.getModules() == null) {
                throw new IllegalArgumentException("El manifiesto no contiene una lista de módulos.");
            }
            return manifest;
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
        File file = findFile(jsonFilePath);
        if (file == null) {
            System.err.println("[WARN] No se encontró el archivo de preguntas: " + jsonFilePath);
            return null;
        }

        try {
            String jsonContent = readContent(file, password);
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

    public static List<File> discoverQuizFiles(String moduleCode) {
        if (moduleCode == null || moduleCode.isBlank()) return new ArrayList<>();
        String normalizedCode = normalizeModuleCode(moduleCode);
        List<File> files = new ArrayList<>();
        for (File directory : assetDirectories()) {
            File[] found = directory.listFiles((dir, name) -> {
                java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("(?i)^(.+)-ut\\d+\\.enc$")
                    .matcher(name);
                return matcher.matches()
                    && normalizedCode.equals(normalizeModuleCode(matcher.group(1)));
            });
            if (found != null) files.addAll(Arrays.asList(found));
        }
        files.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        return files;
    }

    public static int countQuestions(String moduleCode) {
        int total = 0;
        List<File> files = discoverQuizFiles(moduleCode);
        if (!files.isEmpty() && !hasConfiguredPassword()) {
            return -1;
        }
        for (File file : files) {
            Quiz quiz = loadQuizFromJson(file.getAbsolutePath());
            if (quiz == null || quiz.getQuestions() == null) return -1;
            total += quiz.getQuestions().size();
        }
        return total;
    }

    public static int countAllQuestions() {
        int total = 0;
        for (model.ModuleInfo module : ModuleCatalog.getModules()) {
            int count = countQuestions(module.getId());
            if (count < 0) return -1;
            total += count;
        }
        return total;
    }

    public static String normalizeModuleCode(String moduleCode) {
        if (moduleCode == null) return "";
        String normalized = moduleCode.replace("_", "").trim().toUpperCase(Locale.ROOT);
        if ("E1".equals(normalized) || "IPE".equals(normalized)) return "IPE1";
        if ("E2".equals(normalized)) return "IPE2";
        return normalized;
    }

    public static boolean questionBelongsToModule(String questionId, String moduleCode) {
        if (questionId == null || moduleCode == null) return false;
        String normalizedCode = normalizeModuleCode(moduleCode);
        String[] idParts = questionId.toUpperCase(Locale.ROOT).split("_");
        for (int start = 0; start < idParts.length; start++) {
            StringBuilder candidate = new StringBuilder();
            for (int end = start; end < idParts.length; end++) {
                candidate.append(idParts[end]);
                if (candidate.toString().equals(normalizedCode)) return true;
                if (candidate.length() >= normalizedCode.length()) break;
            }
        }
        return false;
    }

    public static boolean hasConfiguredPassword() {
        String password = configuredPassword();
        return password != null && !password.isBlank();
    }

    public static void setSessionPassword(char[] password) {
        if (password == null || password.length == 0) {
            sessionPassword = null;
            return;
        }
        sessionPassword = new String(password);
        Arrays.fill(password, '\0');
    }

    public static void clearSessionPassword() {
        sessionPassword = null;
    }

    private static String readContent(File file, String explicitPassword) throws Exception {
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".enc")) {
            try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
                StringBuilder content = new StringBuilder();
                char[] buffer = new char[4096];
                int count;
                while ((count = reader.read(buffer)) != -1) content.append(buffer, 0, count);
                return content.toString();
            }
        }
        String password = explicitPassword;
        if (password == null || password.isBlank()) password = configuredPassword();
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                "Defina VIERMONT_EXAM_PASSWORD o -Dviermont.exam.password para leer archivos cifrados.");
        }
        try (InputStream input = Files.newInputStream(file.toPath())) {
            return CryptoUtils.decryptStreamToString(input, password);
        }
    }

    private static String configuredPassword() {
        if (sessionPassword != null && !sessionPassword.isBlank()) {
            return sessionPassword;
        }
        String password = System.getenv("VIERMONT_EXAM_PASSWORD");
        if (password == null || password.isBlank()) password = System.getProperty("viermont.exam.password");
        if (password == null || password.isBlank()) {
            try {
                Class<?> buildConfigClass = Class.forName("com.viermontstudio.damstudycenter.BuildConfig");
                password = (String) buildConfigClass.getField("EXAM_PASSWORD").get(null);
            } catch (ClassNotFoundException | NoSuchFieldException | IllegalAccessException e) {
                return null;
            }
        }
        return password;
    }

    private static File findFile(String path) {
        for (File candidate : new File[] {
            new File(path),
            new File("src", path),
            new File("src/assets", path)
        }) {
            if (candidate.isFile()) return candidate;
        }
        return null;
    }

    private static File[] assetDirectories() {
        return new File[] {
            new File("src"),
            new File("."),
            new File("src/assets"),
            new File("assets")
        };
    }

    /**
     * Garantiza que ninguna pregunta tenga ID nulo o duplicado, asignando un ID único determinista.
     */
    private static void sanitizeAndValidateQuestionIds(List<Question> questions, String fileName) {
        String baseTag = fileName.replaceAll("(?i)\\.(json|enc)$", "").replaceAll("[^a-zA-Z0-9_-]", "_");
        Set<String> ids = new HashSet<>();
        for (Question question : questions) {
            if (question != null && question.getId() != null && !question.getId().isBlank()
                && !ids.add(question.getId())) {
                throw new IllegalArgumentException(
                    "ID de pregunta duplicado '" + question.getId() + "' en " + fileName);
            }
        }
        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            if (question == null || (question.getId() != null && !question.getId().isBlank())) continue;
            String rootId = baseTag + "_Q" + String.format("%03d", i + 1);
            String candidate = rootId;
            int suffix = 2;
            while (!ids.add(candidate)) candidate = rootId + "_" + suffix++;
            question.setId(candidate);
        }
    }
}
