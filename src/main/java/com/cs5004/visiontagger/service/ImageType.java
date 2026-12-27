package com.cs5004.visiontagger.service;

import java.util.Arrays;
import java.util.Optional;

/**
 * Identifies an image by its first bytes. The client's filename and Content-Type are not trusted.
 * Only JPEG and PNG are listed because Rekognition accepts nothing else.
 */
final class ImageType {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private ImageType() {}

    static Optional<String> mimeType(byte[] content) {
        if (startsWith(content, JPEG)) {
            return Optional.of("image/jpeg");
        }
        if (startsWith(content, PNG)) {
            return Optional.of("image/png");
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] content, byte[] signature) {
        return content.length >= signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }
}
