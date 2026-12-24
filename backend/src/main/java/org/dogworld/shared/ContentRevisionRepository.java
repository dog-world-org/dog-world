package org.dogworld.shared;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ContentRevisionRepository extends JpaRepository<ContentRevision, Long> {

    @Query("select coalesce(max(r.version), 0) from ContentRevision r where r.targetType = :type and r.targetId = :id")
    int lastVersion(String type, long id);

    List<ContentRevision> findByTargetTypeAndTargetIdOrderByVersionDesc(String type, long id, Limit limit);
}
