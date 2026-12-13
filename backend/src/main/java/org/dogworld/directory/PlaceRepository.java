package org.dogworld.directory;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Limit;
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
}
