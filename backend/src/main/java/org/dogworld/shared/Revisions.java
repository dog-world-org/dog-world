package org.dogworld.shared;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Keeps a copy of a content row after every admin save (the content_revision table), so an OWNER can see who
 * changed what and copy an old version back. Until the Phase 2 audit log this is the only record of edits.
 */
@Service
public class Revisions {

    public enum Target {
        PLACE, ARTICLE, FOOD, BREED, SHOP_LINK, SITE_SETTING
    }

    public record Revision(int version, Long editorId, Instant savedAt, Map<String, Object> snapshot) {
    }

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };

    private final ContentRevisionRepository revisions;
    private final JsonMapper json = JsonMapper.builder().findAndAddModules().build();

    Revisions(ContentRevisionRepository revisions) {
        this.revisions = revisions;
    }

    /** Call inside the transaction that saved the row. Returns the new version number. */
    @Transactional
    public int record(Target target, long id, Object row, Long editorId) {
        int version = revisions.lastVersion(target.name(), id) + 1;
        Map<String, Object> snapshot = json.convertValue(row, MAP);
        revisions.save(new ContentRevision(target.name(), id, version, snapshot, editorId));
        return version;
    }

    @Transactional(readOnly = true)
    public List<Revision> latest(Target target, long id) {
        return revisions.findByTargetTypeAndTargetIdOrderByVersionDesc(target.name(), id, Limit.of(50)).stream()
                .map(r -> new Revision(r.getVersion(), r.getEditorId(), r.getCreatedAt(), r.getSnapshot()))
                .toList();
    }
}
