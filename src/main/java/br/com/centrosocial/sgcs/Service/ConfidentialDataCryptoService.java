package br.com.centrosocial.sgcs.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class ConfidentialDataCryptoService {
    private static final String ENVELOPE_VERSION = "v1";
    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final String CONTEXT_PREFIX = "sgcs:atendimento-restrito:v1:";
    private static final byte[] HMAC_DERIVATION_LABEL =
            "sgcs:atendimento-restrito:idempotencia:v1".getBytes(StandardCharsets.UTF_8);

    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec hmacKey;
    private final SecureRandom secureRandom;

    @Autowired
    public ConfidentialDataCryptoService(
            @Value("${app.confidential-data-key-v1}") String encodedKey) {
        this(encodedKey, new SecureRandom());
    }

    ConfidentialDataCryptoService(String encodedKey, SecureRandom secureRandom) {
        byte[] rawKey = decodeAndValidateKey(encodedKey);
        this.encryptionKey = new SecretKeySpec(rawKey, "AES");
        this.hmacKey = new SecretKeySpec(deriveHmacKey(rawKey), "HmacSHA256");
        this.secureRandom = secureRandom;
    }

    public String criptografar(String contextoCriptografico,
                               String campo,
                               long versao,
                               String textoPuro) {
        if (textoPuro == null) {
            return null;
        }

        byte[] iv = new byte[IV_LENGTH_BYTES];
        secureRandom.nextBytes(iv);

        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            cipher.updateAAD(aad(contextoCriptografico, campo, versao));
            byte[] encrypted = cipher.doFinal(textoPuro.getBytes(StandardCharsets.UTF_8));
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            return ENVELOPE_VERSION + "." + encoder.encodeToString(iv) + "." + encoder.encodeToString(encrypted);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Não foi possível proteger o conteúdo confidencial.", exception);
        }
    }

    public String descriptografar(String contextoCriptografico,
                                  String campo,
                                  long versao,
                                  String envelope) {
        if (envelope == null) {
            return null;
        }

        String[] parts = envelope.split("\\.", -1);
        if (parts.length != 3 || !ENVELOPE_VERSION.equals(parts[0])) {
            throw new IllegalStateException("Envelope de conteúdo confidencial inválido.");
        }

        try {
            Base64.Decoder decoder = Base64.getUrlDecoder();
            byte[] iv = decoder.decode(parts[1]);
            byte[] encrypted = decoder.decode(parts[2]);
            if (iv.length != IV_LENGTH_BYTES) {
                throw new IllegalStateException("Envelope de conteúdo confidencial inválido.");
            }

            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            cipher.updateAAD(aad(contextoCriptografico, campo, versao));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new IllegalStateException("Não foi possível acessar o conteúdo confidencial.", exception);
        }
    }

    public String resumoIdempotencia(String conteudoCanonico) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hmacKey);
            return toHex(mac.doFinal(conteudoCanonico.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Não foi possível validar a idempotência da operação.", exception);
        }
    }

    public boolean resumosIguais(String primeiro, String segundo) {
        if (primeiro == null || segundo == null) {
            return false;
        }
        return MessageDigest.isEqual(
                primeiro.getBytes(StandardCharsets.US_ASCII),
                segundo.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] decodeAndValidateKey(String encodedKey) {
        if (encodedKey == null || encodedKey.isBlank()) {
            throw new IllegalStateException(
                    "CONFIDENTIAL_DATA_KEY_V1 é obrigatória para proteger atendimentos confidenciais.");
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(encodedKey.trim());
            if (decoded.length != 32) {
                throw new IllegalStateException(
                        "CONFIDENTIAL_DATA_KEY_V1 deve conter exatamente 32 bytes codificados em Base64.");
            }
            return decoded;
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "CONFIDENTIAL_DATA_KEY_V1 deve ser uma chave Base64 válida de 32 bytes.", exception);
        }
    }

    private static byte[] deriveHmacKey(byte[] rawKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(HMAC_DERIVATION_LABEL);
            return digest.digest(rawKey);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Não foi possível inicializar a proteção de idempotência.", exception);
        }
    }

    private static byte[] aad(String contextoCriptografico, String campo, long versao) {
        if (contextoCriptografico == null || contextoCriptografico.isBlank()
                || campo == null || campo.isBlank() || versao < 0) {
            throw new IllegalArgumentException("Contexto criptográfico inválido.");
        }
        return (CONTEXT_PREFIX + contextoCriptografico + ":" + campo + ":" + versao)
                .getBytes(StandardCharsets.UTF_8);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            result.append(String.format("%02x", value));
        }
        return result.toString();
    }
}
