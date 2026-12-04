package com.sportsfacility.store;

import java.io.IOException;
import java.nio.file.Path;

/** Replaces the content of a file in one step. */
@FunctionalInterface
public interface FileWriter {
    /**
     * Writes new content to a file.
     *
     * @param target the file to replace
     * @param content the new content
     * @throws IOException if the file cannot be written
     */
    void write(Path target, byte[] content) throws IOException;
}
