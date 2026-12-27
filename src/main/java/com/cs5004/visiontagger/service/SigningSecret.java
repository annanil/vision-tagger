package com.cs5004.visiontagger.service;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/** Checks the secret that signs login tokens and file links. */
final class SigningSecret {

    /** Placeholders that were published in this repository, so anyone can know them. */
    private static final Set<String> PUBLISHED = Set.of(
            "change-me-in-production-must-be-at-least-32-characters-long",
            "change-this-in-production-minimum-32-chars!!");

    private SigningSecret() {
    }

    /** Returns the secret, or stops the application from starting if it is not private. */
    static String requirePrivate(String secret) {
        if (secret == null || secret.isBlank()
                || secret.getBytes(StandardCharsets.UTF_8).length < 32
                || PUBLISHED.contains(secret)) {
            throw new IllegalStateException("Set JWT_SECRET to a private random value of at least "
                    + "32 characters, for example the output of: openssl rand -hex 32");
        }
        return secret;
    }
}
