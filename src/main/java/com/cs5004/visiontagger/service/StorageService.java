package com.cs5004.visiontagger.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    /** Store the file and return a key/path that can later be passed to load() and presignUrl(). */
    String store(MultipartFile file, String userId);

    /** Remove the file stored under the given key. */
    void delete(String key);

    /** Return the raw bytes for the given key (used by Ollama for base64 encoding). */
    byte[] load(String key);

    /** Return a URL the frontend can use to display the image. */
    String presignUrl(String key);
}
