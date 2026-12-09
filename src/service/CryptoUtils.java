package service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;

public final class CryptoUtils {

    private static final byte[] MAGIC = {'V', 'S', 'C', 'G'};
    private static final byte FORMAT_VERSION = 1;
    private static final int KEY_SIZE = 256;
    private static final int ITERATIONS = 210_000;
    private static final int SALT_SIZE = 16;
    private static final int NONCE_SIZE = 12;
    private static final int TAG_SIZE_BITS = 128;
    private static final int HEADER_SIZE = MAGIC.length + 1 + SALT_SIZE + NONCE_SIZE;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final byte[] LEGACY_SALT =
        "DAM_STUDY_CENTER_SALT_2026".getBytes(StandardCharsets.UTF_8);
    private static final byte[] LEGACY_IV =
        "DAM_STUDY_IV_123".getBytes(StandardCharsets.UTF_8);
    private static final int LEGACY_ITERATIONS = 65_536;

    private CryptoUtils() {
    }

    public static String decryptStreamToString(InputStream encryptedStream, String password) throws Exception {
        byte[] encryptedBytes = encryptedStream.readAllBytes();
        if (!isGcmFormat(encryptedBytes)) {
            throw new IllegalArgumentException(
                "Formato .enc legado AES-CBC. Migre el archivo con CifradorTest antes de cargarlo.");
        }
        return new String(decryptGcm(encryptedBytes, password), StandardCharsets.UTF_8);
    }

    public static byte[] encryptStringToBytes(String plainText, String password) throws Exception {
        if (plainText == null) {
            throw new IllegalArgumentException("El contenido que se va a cifrar no puede ser nulo.");
        }
        byte[] salt = new byte[SALT_SIZE];
        byte[] nonce = new byte[NONCE_SIZE];
        RANDOM.nextBytes(salt);
        RANDOM.nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt, ITERATIONS),
            new GCMParameterSpec(TAG_SIZE_BITS, nonce));
        cipher.updateAAD(header(salt, nonce));
        byte[] ciphertext = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

        byte[] result = Arrays.copyOf(header(salt, nonce), HEADER_SIZE + ciphertext.length);
        System.arraycopy(ciphertext, 0, result, HEADER_SIZE, ciphertext.length);
        return result;
    }

    public static boolean isGcmFormat(byte[] data) {
        if (data == null || data.length < HEADER_SIZE + TAG_SIZE_BITS / 8) {
            return false;
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) return false;
        }
        return data[MAGIC.length] == FORMAT_VERSION;
    }

    public static String decryptLegacyCbcForMigration(InputStream encryptedStream, String password) throws Exception {
        byte[] encryptedBytes = encryptedStream.readAllBytes();
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE,
            deriveKey(password, LEGACY_SALT, LEGACY_ITERATIONS),
            new IvParameterSpec(LEGACY_IV));
        return new String(cipher.doFinal(encryptedBytes), StandardCharsets.UTF_8);
    }

    private static byte[] decryptGcm(byte[] data, String password) throws Exception {
        byte[] salt = Arrays.copyOfRange(data, MAGIC.length + 1, MAGIC.length + 1 + SALT_SIZE);
        byte[] nonce = Arrays.copyOfRange(data, MAGIC.length + 1 + SALT_SIZE, HEADER_SIZE);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt, ITERATIONS),
            new GCMParameterSpec(TAG_SIZE_BITS, nonce));
        cipher.updateAAD(Arrays.copyOf(data, HEADER_SIZE));
        return cipher.doFinal(data, HEADER_SIZE, data.length - HEADER_SIZE);
    }

    private static byte[] header(byte[] salt, byte[] nonce) {
        byte[] header = new byte[HEADER_SIZE];
        System.arraycopy(MAGIC, 0, header, 0, MAGIC.length);
        header[MAGIC.length] = FORMAT_VERSION;
        System.arraycopy(salt, 0, header, MAGIC.length + 1, salt.length);
        System.arraycopy(nonce, 0, header, MAGIC.length + 1 + salt.length, nonce.length);
        return header;
    }

    private static SecretKey deriveKey(String password, byte[] salt, int iterations) throws Exception {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La clave del banco cifrado no está configurada.");
        }
        char[] passwordChars = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(passwordChars, salt, iterations, KEY_SIZE);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return new SecretKeySpec(factory.generateSecret(spec).getEncoded(), "AES");
        } finally {
            spec.clearPassword();
            Arrays.fill(passwordChars, '\0');
        }
    }
}
