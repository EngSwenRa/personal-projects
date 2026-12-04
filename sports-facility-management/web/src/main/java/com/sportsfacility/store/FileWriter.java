package com.sportsfacility.store;

import java.io.IOException;
import java.nio.file.Path;

/** Replaces the content of a file in one step. */
@FunctionalInterface
public interface FileWriter {
    void write(Path target, byte[] content) throws IOException;
}
