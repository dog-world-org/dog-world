package org.dogworld.shared;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Pictures in the folder named by dogworld.media-dir, spread over sub-folders by the first two letters of
 * their random key (ab/abcdef....jpg) so no folder grows too large. Only keys we made are accepted, so a
 * key can never point outside the folder.
 */
@Component
class LocalDiskStorage implements MediaStorage {

    private static final Pattern KEY = Pattern.compile("[a-f0-9]{32}\\.jpg");

    private final Path root;

    LocalDiskStorage(@Value("${dogworld.media-dir:media}") String folder) {
        this.root = Path.of(folder).toAbsolutePath().normalize();
    }

    @Override
    public void save(String key, byte[] bytes) throws IOException {
        Path file = path(key);
        Files.createDirectories(file.getParent());
        // Write to a temporary file first, so a half-written picture is never served.
        Path partial = file.resolveSibling(key + ".part");
        Files.write(partial, bytes);
        Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    @Override
    public byte[] read(String key) throws IOException {
        return Files.readAllBytes(path(key));
    }

    @Override
    public void delete(String key) throws IOException {
        Files.deleteIfExists(path(key));
    }

    Path path(String key) {
        if (!KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Not a picture key we made");
        }
        return root.resolve(key.substring(0, 2)).resolve(key);
    }
}
