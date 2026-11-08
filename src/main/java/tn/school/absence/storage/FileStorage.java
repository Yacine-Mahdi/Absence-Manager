package tn.school.absence.storage;

import java.io.InputStream;

/**
 * Port for storing files. Services depend on this interface, never on S3 classes,
 * so tests use InMemoryFileStorage and scenario tests never need RustFS running.
 */
public interface FileStorage {

    /** Stores the content under the key (overwrites). `size` is the exact number of bytes. */
    void put(String key, InputStream content, long size, String contentType);

    /** Opens the stored content. The caller must close the stream. */
    InputStream get(String key);

    /** Deletes the object. Deleting a missing key is not an error. */
    void delete(String key);
}
