package tn.school.absence.storage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Test double: use it in scenario and service tests so they never need RustFS. */
public class InMemoryFileStorage implements FileStorage {

    private final Map<String, byte[]> files = new HashMap<>();

    @Override
    public void put(String key, InputStream content, long size, String contentType) {
        try {
            files.put(key, content.readAllBytes());
        } catch (IOException e) {
            throw new StorageException("read failed", e);
        }
    }

    @Override
    public InputStream get(String key) {
        byte[] data = files.get(key);
        if (data == null) throw new StorageException("not found: " + key, null);
        return new ByteArrayInputStream(data);
    }

    @Override
    public void delete(String key) {
        files.remove(key);
    }

    public boolean contains(String key) {
        return files.containsKey(key);
    }

    public int count() {
        return files.size();
    }
}
