package cl.ucn.app.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class ClaveService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String PREFIJO = "pbkdf2_sha256$";
    private static final int ITERACIONES = 600_000;

    private ClaveService() {
    }

    public static String generar(String clave) {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIJO + ITERACIONES + "$" + encoder.encodeToString(sal)
                + "$" + encoder.encodeToString(derivar(clave, sal, ITERACIONES));
    }

    public static boolean verificar(String clave, String guardada) {
        if (clave == null || guardada == null) {
            return false;
        }
        // Las cuentas de demostración de la base compartida todavía usan el formato anterior.
        if (!guardada.startsWith(PREFIJO)) {
            return guardada.equals(clave);
        }
        String[] datos = guardada.substring(PREFIJO.length()).split("\\$", -1);
        if (datos.length != 3) {
            return false;
        }
        try {
            int iteraciones = Integer.parseInt(datos[0]);
            byte[] sal = Base64.getDecoder().decode(datos[1]);
            byte[] hash = Base64.getDecoder().decode(datos[2]);
            return iteraciones > 0 && iteraciones <= 2_000_000 && sal.length == 16 && hash.length == 32
                    && MessageDigest.isEqual(hash, derivar(clave, sal, iteraciones));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivar(String clave, byte[] sal, int iteraciones) {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo procesar la contraseña.", e);
        } finally {
            spec.clearPassword();
        }
    }
}
