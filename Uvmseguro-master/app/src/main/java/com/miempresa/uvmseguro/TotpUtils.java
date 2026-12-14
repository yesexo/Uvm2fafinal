package com.miempresa.uvmseguro;

import java.security.SecureRandom;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class TotpUtils {

    private static final String BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    public static final int TIME_STEP_SECONDS = 30;

    // 🔑 AQUÍ SE GENERA LA CLAVE SECRETA ALEATORIA BASE32 PARA GOOGLE AUTHENTICATOR
    public static String generateSecretKey() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(BASE32_CHARS.charAt(random.nextInt(BASE32_CHARS.length())));
        }
        return sb.toString();
    }

    // 🔑 AQUÍ SE DECODIFICA LA CLAVE SECRETA BASE32 A BYTES
    public static byte[] decodeBase32(String base32) {
        if (base32 == null) return new byte[0];
        String clean = base32.toUpperCase().replaceAll("[^A-Z2-7]", "");
        int numBytes = clean.length() * 5 / 8;
        byte[] bytes = new byte[numBytes];
        int buffer = 0;
        int bitsLeft = 0;
        int byteIndex = 0;

        for (char c : clean.toCharArray()) {
            int val;
            if (c >= 'A' && c <= 'Z') {
                val = c - 'A';
            } else if (c >= '2' && c <= '7') {
                val = c - '2' + 26;
            } else {
                continue;
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8 && byteIndex < numBytes) {
                bytes[byteIndex++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return bytes;
    }

    // ⏱️ AQUÍ SE GENERA EL CÓDIGO TOTP DE 6 DÍGITOS USANDO HMAC-SHA1 Y BLOQUES DE 30S (RFC 6238)
    public static String generateTotp(String base32Secret, long timeStep) {
        try {
            byte[] keyBytes = decodeBase32(base32Secret);
            byte[] data = new byte[8];
            long tempTime = timeStep;
            for (int i = 7; i >= 0; i--) {
                data[i] = (byte) (tempTime & 0xFF);
                tempTime >>= 8;
            }

            SecretKeySpec signKey = new SecretKeySpec(keyBytes, "HmacSHA1");
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(signKey);
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0xF;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);

            int otp = binary % 1000000;
            return String.format("%06d", otp);
        } catch (Exception e) {
            return null;
        }
    }

    // ⏱️ AQUÍ SE CALCULA EL PASO DE TIEMPO UNIX DIVIDIDO EN BLOQUES DE 30 SEGUNDOS
    public static long getCurrentTimeStep() {
        return (System.currentTimeMillis() / 1000) / TIME_STEP_SECONDS;
    }

    public static long verifyCode(String base32Secret, String userCode) {
        if (base32Secret == null || userCode == null || userCode.trim().length() != 6) {
            return -1L;
        }

        String cleanCode = userCode.trim();
        long currentStep = getCurrentTimeStep();

        for (int i = -1; i <= 1; i++) {
            long stepToTest = currentStep + i;
            String generated = generateTotp(base32Secret, stepToTest);
            if (cleanCode.equals(generated)) {
                return stepToTest;
            }
        }

        return -1L;
    }
}
