package org.dogworld.shared;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Uploaded pictures, for any module. A picture is private: whoever stores its id (a Health Card dog)
 * decides who may see it, and reads it through here.
 */
@Service
@Transactional
public class Media {

    /** A stored picture's bytes and type, ready to send. */
    public record Stored(byte[] bytes, String mime) {
    }

    private static final Logger log = LoggerFactory.getLogger(Media.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MediaFileRepository files;
    private final MediaStorage storage;
    private final Clock clock;
    private final int maxBytes;
    private final int longestSide;

    Media(MediaFileRepository files, MediaStorage storage, Clock clock,
            @Value("${dogworld.media.max-bytes:5242880}") int maxBytes,
            @Value("${dogworld.media.longest-side:1600}") int longestSide) {
        this.files = files;
        this.storage = storage;
        this.clock = clock;
        this.maxBytes = maxBytes;
        this.longestSide = longestSide;
    }

    /** Checks, shrinks and keeps a private photo (a Health Card dog). Returns its id. */
    public long storePhoto(byte[] upload, long uploaderId) {
        return store(upload, uploaderId, false);
    }

    /** The same for a photo anyone may see, such as a breed photo an admin adds. */
    public long storePublicPhoto(byte[] upload, long uploaderId) {
        return store(upload, uploaderId, true);
    }

    private long store(byte[] upload, long uploaderId, boolean visibleToAll) {
        if (upload.length == 0) {
            throw ApiProblem.badRequest("photo.empty", "Please choose a photo.");
        }
        if (upload.length > maxBytes) {
            throw ApiProblem.badRequest("photo.too_big",
                    "This photo is too large. Please choose one under " + maxBytes / (1024 * 1024) + " MB.");
        }
        Pictures.Picture picture;
        try {
            picture = Pictures.shrink(upload, longestSide);
        } catch (IllegalArgumentException | IOException e) {
            throw ApiProblem.badRequest("photo.unreadable", "This file is not a photo we can use. "
                    + "Please choose a JPEG or PNG picture.");
        }
        String key = HexFormat.of().formatHex(randomBytes()) + ".jpg";
        try {
            storage.save(key, picture.jpeg());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save a photo", e);
        }
        MediaFile saved = files.save(new MediaFile(key, "image/jpeg", picture.jpeg().length, picture.width(),
                picture.height(), uploaderId, visibleToAll));
        // If the rest of the change fails, do not leave a file nobody points to.
        afterRollback(() -> removeFile(key));
        return saved.getId();
    }

    @Transactional(readOnly = true)
    public Stored read(long id) {
        MediaFile file = files.findById(id)
                .orElseThrow(() -> ApiProblem.notFound("photo.unknown", "There is no such photo."));
        try {
            return new Stored(storage.read(file.getStorageKey()), file.getMime());
        } catch (IOException e) {
            throw ApiProblem.notFound("photo.unknown", "There is no such photo.");
        }
    }

    /** A public photo for anyone; a private one answers "not found", as if it did not exist. */
    @Transactional(readOnly = true)
    public Stored readPublic(long id) {
        boolean visible = files.findById(id).map(MediaFile::isPublic).orElse(false);
        if (!visible) {
            throw ApiProblem.notFound("photo.unknown", "There is no such photo.");
        }
        return read(id);
    }

    /**
     * The picture is no longer used: its row is marked deleted, and once that is saved the file itself is
     * removed, because a photo of someone's dog and home should not stay on the server.
     */
    public void forget(Long id, long by) {
        if (id == null) {
            return;
        }
        files.findById(id).ifPresent(file -> {
            file.markDeleted(by, clock.instant());
            String key = file.getStorageKey();
            afterCommit(() -> removeFile(key));
        });
    }

    private void removeFile(String key) {
        try {
            storage.delete(key);
        } catch (IOException e) {
            log.warn("Could not remove picture file {}: {}", key, e.getMessage());
        }
    }

    private static byte[] randomBytes() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    private static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private static void afterRollback(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        action.run();
                    }
                }
            });
        }
    }
}
