package org.dogworld.shared;

import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Public pictures, such as breed photos. A picture never changes under its id, so browsers keep it a year. */
@RestController
class MediaController {

    private final Media media;

    MediaController(Media media) {
        this.media = media;
    }

    @GetMapping("/api/v1/media/public/{id}")
    ResponseEntity<byte[]> picture(@PathVariable long id) {
        Media.Stored photo = media.readPublic(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.mime()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(photo.bytes());
    }
}
