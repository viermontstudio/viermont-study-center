import com.google.gson.JsonParser;
import service.CryptoUtils;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

public class CifradorTest {

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Exception e) {
            System.err.println("[ERROR] " + e.getMessage());
            System.exit(1);
        }
    }

    private static void run(String[] args) throws Exception {
        if (args.length < 2 || args.length > 4) {
            printUsage();
            throw new IllegalArgumentException("Faltan argumentos.");
        }

        String password = System.getenv("VIERMONT_EXAM_PASSWORD");
        if (password == null || password.isBlank()) {
            password = System.getProperty("viermont.exam.password");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                "Configure VIERMONT_EXAM_PASSWORD o -Dviermont.exam.password antes de cifrar.");
        }

        String operation = args[0].toLowerCase(Locale.ROOT);
        boolean replaceExisting = "encrypt".equals(operation)
            && args.length == 4 && "--replace".equalsIgnoreCase(args[3]);
        if (args.length == 4 && !replaceExisting) {
            printUsage();
            throw new IllegalArgumentException("Opción desconocida: " + args[3]);
        }
        if ("migrate".equals(operation) && args.length != 3) {
            printUsage();
            throw new IllegalArgumentException("La migración requiere una carpeta de salida separada.");
        }
        File sourceDir = new File(args[1]);
        File outputDir = new File(args.length == 3 ? args[2] : args[1]);
        if ("encrypt".equals(operation) && args.length == 4) {
            outputDir = new File(args[2]);
        }
        if (!sourceDir.isDirectory()) {
            throw new IllegalArgumentException("La carpeta de entrada no existe: " + sourceDir);
        }
        if (!outputDir.isDirectory() && !outputDir.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta de salida: " + outputDir);
        }

        File[] files;
        if ("encrypt".equals(operation)) {
            files = sourceDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".json"));
        } else if ("migrate".equals(operation)) {
            if (sourceDir.getCanonicalFile().equals(outputDir.getCanonicalFile())) {
                throw new IllegalArgumentException(
                    "Para migrar, usa una carpeta de salida distinta y conserva intactos los originales.");
            }
            files = sourceDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".enc"));
        } else {
            printUsage();
            throw new IllegalArgumentException("Operación desconocida: " + operation);
        }

        if (files == null || files.length == 0) {
            throw new IllegalArgumentException("No se encontraron archivos de entrada en " + sourceDir);
        }
        Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));

        int converted = 0;
        int alreadyCurrent = 0;
        for (File file : files) {
            byte[] original = Files.readAllBytes(file.toPath());
            if ("migrate".equals(operation) && CryptoUtils.isGcmFormat(original)) {
                alreadyCurrent++;
                continue;
            }

            String plainText = "encrypt".equals(operation)
                ? new String(original, StandardCharsets.UTF_8)
                : CryptoUtils.decryptLegacyCbcForMigration(new ByteArrayInputStream(original), password);
            if (!JsonParser.parseString(plainText).isJsonObject()) {
                throw new IOException("El contenido de " + file.getName() + " no es un objeto JSON válido.");
            }
            byte[] encrypted = CryptoUtils.encryptStringToBytes(plainText, password);
            String verified = CryptoUtils.decryptStreamToString(new ByteArrayInputStream(encrypted), password);
            if (!plainText.equals(verified)) {
                throw new IOException("Falló la verificación de " + file.getName());
            }

            String outputName = "encrypt".equals(operation)
                ? file.getName().replaceFirst("(?i)\\.json$", ".enc")
                : file.getName();
            Path output = new File(outputDir, outputName).toPath();
            if (Files.exists(output) && !replaceExisting) {
                throw new IOException("Ya existe el archivo de salida; no se sobrescribe: " + output);
            }
            writeAtomically(outputDir.toPath(), output, encrypted, replaceExisting);
            converted++;
            System.out.println("[OK] " + file.getName() + " -> " + output);
        }

        System.out.printf("Proceso completado: %d convertidos, %d ya estaban en AES-GCM.%n",
            converted, alreadyCurrent);
    }

    private static void writeAtomically(Path directory, Path output, byte[] encrypted,
                                        boolean replaceExisting) throws IOException {
        Path temporary = Files.createTempFile(directory, ".cifrador-", ".tmp");
        Path backup = output.resolveSibling(output.getFileName() + ".bak");
        boolean moved = false;
        boolean backupCreated = false;
        try {
            Files.write(temporary, encrypted);
            if (Files.exists(output)) {
                if (!replaceExisting) {
                    throw new IOException("Ya existe el archivo de salida; no se sobrescribe: " + output);
                }
                if (Files.exists(backup)) {
                    throw new IOException("Ya existe la copia de seguridad; no se sobrescribe: " + backup);
                }
                backupCreated = true;
                Files.copy(output, backup);
            }
            if (replaceExisting) {
                try {
                    Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                try {
                    Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temporary, output);
                }
            }
            moved = true;
        } catch (IOException e) {
            if (backupCreated) {
                try {
                    Files.deleteIfExists(backup);
                } catch (IOException cleanupError) {
                    e.addSuppressed(cleanupError);
                }
            }
            throw e;
        } finally {
            if (!moved) Files.deleteIfExists(temporary);
        }
    }

    private static void printUsage() {
        System.out.println("Uso:");
        System.out.println("  CifradorTest encrypt <carpeta-json> [carpeta-salida] [--replace]");
        System.out.println("  CifradorTest migrate <carpeta-enc-antiguos> <carpeta-salida-distinta>");
    }
}
