package org.dogworld.directory;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PlaceRepository extends JpaRepository<Place, Long> {

    /** Published places of these types in the city, and those that serve everywhere (no city). */
    @Query("""
            select p from Place p
            where p.status = org.dogworld.directory.Place.Status.PUBLISHED
              and p.type in :types
              and (p.city is null or lower(p.city) = lower(:city))
            order by p.name""")
    List<Place> findPublished(Collection<Place.Type> types, String city, Limit limit);

    @Query("""
            select p from Place p
            where p.status = org.dogworld.directory.Place.Status.PUBLISHED
              and p.slug = :slug""")
    Optional<Place> findPublishedBySlug(String slug);

    /** For the admin list: every status, any type in the list, name or area containing the words. */
    @Query("""
            select p from Place p
            where p.type in :types
              and (lower(p.name) like lower(concat('%', :query, '%'))
                   or lower(coalesce(p.area, '')) like lower(concat('%', :query, '%')))
              and (:unchecked = false or p.verified = false)""")
    Page<Place> findForAdmin(Collection<Place.Type> types, String query, boolean unchecked, Pageable page);

    long countByVerifiedFalseAndStatus(Place.Status status);
}
