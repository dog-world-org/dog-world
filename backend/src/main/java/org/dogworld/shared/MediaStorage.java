package org.dogworld.shared;

import java.io.IOException;

/** Where picture files are kept. Today the server's own disk (LocalDiskStorage); unit tests use a mock. */
public interface MediaStorage {

    void save(String key, byte[] bytes) throws IOException;

    byte[] read(String key) throws IOException;

    void delete(String key) throws IOException;
}
