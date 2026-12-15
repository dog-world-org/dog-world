package org.dogworld.knowledge;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface ArticleRepository extends JpaRepository<Article, Long> {

    List<Article> findByKindAndStatusOrderByPosition(Article.Kind kind, Article.Status status);
}
