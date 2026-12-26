package com.cs5004.visiontagger.service;

/** Turns a client-supplied filename into one that is safe to use inside a storage key. */
final class Filenames {

    private static final int MAX_LENGTH = 100;

    private Filenames() {}

    static String safe(String original) {
        if (original == null) {
            return "upload";
        }
        String name = original.substring(Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\')) + 1);
        name = name.replaceAll("[^\\p{L}\\p{M}\\p{N}._-]", "_");
        if (name.length() > MAX_LENGTH) {
            name = name.substring(name.length() - MAX_LENGTH);
        }
        return name.isEmpty() || name.equals(".") || name.equals("..") ? "upload" : name;
    }
}
