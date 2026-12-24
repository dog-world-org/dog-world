package org.dogworld.shared;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Keeps public content lists (first aid, foods, breeds, directory ...) in memory, because nearly every visit
 * reads them and they change rarely. Every admin save calls {@link #clear()}, so edits show at once; the time
 * limit (setting dogworld.content.cache) only matters for changes made straight in the database.
 */
@Component
public class ContentCache {

    private record Entry(Object value, Instant expires) {
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Duration keepFor;
    private final Clock clock;

    public ContentCache(@Value("${dogworld.content.cache:10m}") Duration keepFor, Clock clock) {
        this.keepFor = keepFor;
        this.clock = clock;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key, Supplier<T> load) {
        Instant now = clock.instant();
        Entry entry = entries.get(key);
        if (entry == null || entry.expires().isBefore(now)) {
            entry = new Entry(load.get(), now.plus(keepFor));
            entries.put(key, entry);
        }
        return (T) entry.value();
    }

    public void clear() {
        entries.clear();
    }
}
