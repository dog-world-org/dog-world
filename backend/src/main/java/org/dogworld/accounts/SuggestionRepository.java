package org.dogworld.accounts;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface SuggestionRepository extends JpaRepository<Suggestion, Long> {

    List<Suggestion> findByUserIdOrderByCreatedAtDesc(long userId);

    Page<Suggestion> findByStatus(Suggestion.Status status, Pageable page);

    long countByStatus(Suggestion.Status status);
}
