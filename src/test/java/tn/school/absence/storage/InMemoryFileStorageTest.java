package tn.school.absence.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class InMemoryFileStorageTest {

    @Test
    void putGetDelete() throws IOException {
        var storage = new InMemoryFileStorage();
        byte[] data = {1, 2, 3};

        storage.put("justifications/1/abc", new ByteArrayInputStream(data), data.length, "application/pdf");
        assertArrayEquals(data, storage.get("justifications/1/abc").readAllBytes());

        storage.delete("justifications/1/abc");
        assertFalse(storage.contains("justifications/1/abc"));
        assertThrows(StorageException.class, () -> storage.get("justifications/1/abc"));
    }
}
