package org.dogworld.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.dogworld.RealDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

/** The article entity on a real PostgreSQL: jsonb, ordering and soft delete. Rolled back. */
@Transactional
class ArticleQueriesIntegrationTest extends RealDatabase {

    @Autowired
    ArticleRepository articles;

    @Autowired
    EntityManager database;

    @Test
    void onlyPublishedFaqAnswersOfTheKindAreFoundInPageOrder() {
        save(Article.Kind.GENERAL, "other-kind", Article.Status.PUBLISHED, 0);
        save(Article.Kind.LEGAL_FAQ, "second", Article.Status.PUBLISHED, 902);
        save(Article.Kind.LEGAL_FAQ, "first", Article.Status.PUBLISHED, 901);
        save(Article.Kind.LEGAL_FAQ, "draft", Article.Status.DRAFT, 900);
        database.clear();

        List<String> slugs = articles.findByKindAndStatusOrderByPosition(Article.Kind.LEGAL_FAQ, Article.Status.PUBLISHED)
                .stream().map(Article::getSlug).filter(slug -> !slug.contains("-") || slug.equals("other-kind")).toList();

        assertThat(slugs).contains("first", "second").doesNotContain("draft", "other-kind");
        assertThat(slugs.indexOf("first")).isLessThan(slugs.indexOf("second"));
    }

    @Test
    void sourcesAndReviewerSurviveASaveAndRead() {
        Article article = new Article(Article.Kind.LEGAL_FAQ, "json", "Question?", "Answer.", LocalDate.parse("2026-12-15"));
        ReflectionTestUtils.setField(article, "sources", List.of(Map.of("url", "https://example.org", "title", "T", "date", "2026-12-15")));
        ReflectionTestUtils.setField(article, "reviewer", Map.of("name", "A. Lawyer"));
        articles.saveAndFlush(article);
        database.clear();

        Article read = articles.findById((Long) ReflectionTestUtils.getField(article, "id")).orElseThrow();

        assertThat(read.getSources()).containsExactly(Map.of("url", "https://example.org", "title", "T", "date", "2026-12-15"));
        assertThat(read.getReviewer()).containsEntry("name", "A. Lawyer");
    }

    @Test
    void aDeletedAnswerIsKeptButNotShownAndItsShortNameBecomesFree() {
        Article article = save(Article.Kind.LEGAL_FAQ, "gone", Article.Status.PUBLISHED, 950);

        articles.delete(article);
        articles.flush();
        database.clear();

        assertThat(articles.findByKindAndStatusOrderByPosition(Article.Kind.LEGAL_FAQ, Article.Status.PUBLISHED))
                .extracting(Article::getSlug).doesNotContain("gone");
        assertThat(database.createNativeQuery("select count(*) from article where slug = 'gone' and deleted_at is not null")
                .getSingleResult()).isEqualTo(1L);
        save(Article.Kind.LEGAL_FAQ, "gone", Article.Status.PUBLISHED, 950);
    }

    @Test
    void firstAidCannotBePublishedWithoutAVetReviewer() {
        database.createNativeQuery("""
                insert into article (kind, slug, title, body_md, status, last_reviewed)
                values ('FIRST_AID', 'no-vet', 'T', 'B', 'DRAFT', now())""").executeUpdate();

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> database
                .createNativeQuery("update article set status = 'PUBLISHED' where slug = 'no-vet'").executeUpdate())
                .hasMessageContaining("article_check");
    }

    private Article save(Article.Kind kind, String slug, Article.Status status, int position) {
        Article article = new Article(kind, slug, slug, "Body.", LocalDate.parse("2026-12-15"));
        ReflectionTestUtils.setField(article, "status", status);
        ReflectionTestUtils.setField(article, "position", position);
        return articles.saveAndFlush(article);
    }
}
