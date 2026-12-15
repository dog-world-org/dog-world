package org.dogworld.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class LegalFaqServiceTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-15");

    private final ArticleRepository articles = mock();
    private final LegalFaqService service = new LegalFaqService(articles);

    @Test
    void aBodyIsSplitIntoParagraphsAtBlankLines() {
        returns(article("First paragraph.\n\nSecond paragraph.\n  \nThird."));

        assertThat(service.faq().getFirst().answer()).containsExactly("First paragraph.", "Second paragraph.", "Third.");
    }

    @Test
    void untilALawyerSignsItOffNobodyIsNamedAsReviewer() {
        returns(article("Answer."));

        assertThat(service.faq().getFirst().reviewedBy()).isNull();
        assertThat(service.faq().getFirst().reviewedAt()).isNull();
        assertThat(service.faq().getFirst().lastReviewed()).isEqualTo(DAY);
    }

    @Test
    void aReviewerWithoutADateDoesNotCountAsReviewed() {
        Article article = article("Answer.");
        ReflectionTestUtils.setField(article, "reviewer", Map.of("name", "A. Lawyer"));
        returns(article);

        assertThat(service.faq().getFirst().reviewedBy()).isNull();
    }

    @Test
    void aSignedOffAnswerNamesTheLawyerAndTheDate() {
        Article article = article("Answer.");
        ReflectionTestUtils.setField(article, "reviewer", Map.of("name", "A. Lawyer"));
        ReflectionTestUtils.setField(article, "reviewedAt", DAY);
        returns(article);

        assertThat(service.faq().getFirst().reviewedBy()).isEqualTo("A. Lawyer");
        assertThat(service.faq().getFirst().reviewedAt()).isEqualTo(DAY);
    }

    @Test
    void onlyWebAddressesAreKeptAsSources() {
        Article article = article("Answer.");
        ReflectionTestUtils.setField(article, "sources", List.of(
                Map.of("url", "https://example.org/a", "title", "A", "date", "2026-01-01"),
                Map.of("url", "javascript:alert(1)", "title", "Bad", "date", "2026-01-01"),
                Map.of("title", "No link")));
        returns(article);

        assertThat(service.faq().getFirst().sources()).extracting("url").containsExactly("https://example.org/a");
    }

    private void returns(Article... found) {
        when(articles.findByKindAndStatusOrderByPosition(Article.Kind.LEGAL_FAQ, Article.Status.PUBLISHED))
                .thenReturn(List.of(found));
    }

    private static Article article(String body) {
        return new Article(Article.Kind.LEGAL_FAQ, "slug", "Question?", body, DAY);
    }
}
