package com.cs5004.visiontagger.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Signs short-lived links to locally stored files, the local-disk counterpart of an S3
 * presigned URL. A browser's {@code <img>} request carries no Authorization header, so the
 * link itself has to prove that the server handed it out.
 */
@Component
public class FileUrlSigner {

    private static final String ALGORITHM = "HmacSHA256";
    private static final Duration LIFETIME = Duration.ofMinutes(15);

    private final SecretKeySpec key;

    public FileUrlSigner(@Value("${jwt.secret}") String secret) {
        // Prefix keeps this key distinct from the one that signs login tokens.
        this.key = new SecretKeySpec(("file-url:" + secret).getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    public long newExpiry() {
        return Instant.now().plus(LIFETIME).getEpochSecond();
    }

    public String sign(String fileKey, long expires) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal((expires + ":" + fileKey).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot sign file URL", e);
        }
    }

    public boolean isValid(String fileKey, long expires, String signature) {
        return signature != null
                && Instant.now().getEpochSecond() <= expires
                && MessageDigest.isEqual(
                        sign(fileKey, expires).getBytes(StandardCharsets.UTF_8),
                        signature.getBytes(StandardCharsets.UTF_8));
    }
}
