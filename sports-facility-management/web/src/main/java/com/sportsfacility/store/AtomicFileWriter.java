package com.sportsfacility.store;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/** Writes a temporary file, forces it to disk and renames it over the target. */
public class AtomicFileWriter implements FileWriter {
    /**
     * Replaces the content of a file atomically.
     *
     * @param target the file to replace
     * @param content the new content
     * @throws IOException if writing fails or the directory does not support atomic renames
     */
    @Override
    public void write(Path target, byte[] content) throws IOException {
        Path dir = target.toAbsolutePath().getParent();
        // The temporary file lives in the target directory so that the rename stays on one file system.
        Path temp = Files.createTempFile(dir, "." + target.getFileName(), ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(content);
                // A single write call may be partial; loop until everything is written, then flush to the device.
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            }
            try {
                // Readers see either the old or the new file, never a partial one. There is no non-atomic
                // fallback.
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                throw new IOException("The data directory does not support atomic renames: " + dir, e);
            }
            // Sync the directory too, so that the rename itself is durable.
            forceDirectory(dir);
        } finally {
            // Removes the leftover after a failure; after a successful rename there is nothing to delete.
            Files.deleteIfExists(temp);
        }
    }

    /**
     * Tries to flush a directory entry to disk, ignoring failures.
     *
     * @param dir the directory
     */
    private static void forceDirectory(Path dir) {
        try (FileChannel channel = FileChannel.open(dir, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (IOException ignored) {
            // Some file systems cannot sync a directory; the rename itself has already happened.
        }
    }
}
