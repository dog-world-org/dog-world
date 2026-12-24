package org.dogworld.knowledge;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface BreedRepository extends JpaRepository<Breed, Long> {

    List<Breed> findByStatusInOrderByPositionAscNameAsc(Collection<Article.Status> statuses);

    Optional<Breed> findBySlugAndStatusIn(String slug, Collection<Article.Status> statuses);

    Optional<Breed> findBySlug(String slug);

    Page<Breed> findByNameContainingIgnoreCase(String name, Pageable page);
}
