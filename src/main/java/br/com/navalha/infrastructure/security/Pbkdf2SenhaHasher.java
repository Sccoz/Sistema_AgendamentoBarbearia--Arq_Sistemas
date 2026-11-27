package br.com.navalha.infrastructure.security;

import br.com.navalha.application.port.SenhaHasher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Adaptador de senha: PBKDF2-HMAC-SHA256 com sal aleatório (disponível no JDK 8). */
public final class Pbkdf2SenhaHasher implements SenhaHasher {
    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACOES = 120_000;
    private static final int BITS = 256;
    private final SecureRandom random = new SecureRandom();

    @Override public String gerar(String senha) {
        byte[] sal = new byte[16];
        random.nextBytes(sal);
        byte[] hash = derivar(senha, sal, ITERACOES, BITS);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERACOES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash);
    }

    @Override public boolean confere(String senha, String armazenado) {
        try {
            String[] p = armazenado.split("\\$");
            if (p.length != 4 || !p[0].equals("pbkdf2")) return false;
            int iteracoes = Integer.parseInt(p[1]);
            if (iteracoes < 1 || iteracoes > 5_000_000) return false;
            byte[] sal = Base64.getDecoder().decode(p[2]);
            byte[] esperado = Base64.getDecoder().decode(p[3]);
            byte[] atual = derivar(senha, sal, iteracoes, esperado.length * 8);
            return MessageDigest.isEqual(esperado, atual);
        } catch (IllegalArgumentException e) { return false; }
    }

    private byte[] derivar(String senha, byte[] sal, int iteracoes, int bits) {
        try {
            return SecretKeyFactory.getInstance(ALGORITMO)
                    .generateSecret(new PBEKeySpec(senha.toCharArray(), sal, iteracoes, bits)).getEncoded();
        } catch (GeneralSecurityException e) { throw new IllegalStateException("Falha ao processar a senha.", e); }
    }
}
