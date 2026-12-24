package org.dogworld.knowledge;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ArticleRepository extends JpaRepository<Article, Long> {

    List<Article> findByKindAndStatusOrderByPosition(Article.Kind kind, Article.Status status);

    List<Article> findByKindAndStatusInOrderByPositionAscTitleAsc(Article.Kind kind, Collection<Article.Status> statuses);

    Optional<Article> findByKindAndSlugAndLocaleAndStatusIn(Article.Kind kind, String slug, String locale,
            Collection<Article.Status> statuses);

    Optional<Article> findByKindAndSlugAndLocale(Article.Kind kind, String slug, String locale);

    long countByKindAndReviewedAtIsNull(Article.Kind kind);

    Page<Article> findByKindInAndTitleContainingIgnoreCase(Collection<Article.Kind> kinds, String title, Pageable page);
}
