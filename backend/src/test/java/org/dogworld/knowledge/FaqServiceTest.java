package org.dogworld.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FaqServiceTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-15");

    private final ArticleRepository articles = mock();
    private final FaqService service = new FaqService(articles);

    @Test
    void aBodyIsSplitIntoParagraphsAtBlankLines() {
        returns(article("First paragraph.\n\nSecond paragraph.\n  \nThird."));

        assertThat(service.legal().getFirst().answer()).containsExactly("First paragraph.", "Second paragraph.", "Third.");
    }

    @Test
    void untilALawyerSignsItOffNobodyIsNamedAsReviewer() {
        returns(article("Answer."));

        assertThat(service.legal().getFirst().reviewedBy()).isNull();
        assertThat(service.legal().getFirst().reviewedAt()).isNull();
        assertThat(service.legal().getFirst().lastReviewed()).isEqualTo(DAY);
    }

    @Test
    void aReviewerWithoutADateDoesNotCountAsReviewed() {
        Article article = article("Answer.");
        ReflectionTestUtils.setField(article, "reviewer", Map.of("name", "A. Lawyer"));
        returns(article);

        assertThat(service.legal().getFirst().reviewedBy()).isNull();
    }

    @Test
    void aSignedOffAnswerNamesTheLawyerAndTheDate() {
        Article article = article("Answer.");
        ReflectionTestUtils.setField(article, "reviewer", Map.of("name", "A. Lawyer"));
        ReflectionTestUtils.setField(article, "reviewedAt", DAY);
        returns(article);

        assertThat(service.legal().getFirst().reviewedBy()).isEqualTo("A. Lawyer");
        assertThat(service.legal().getFirst().reviewedAt()).isEqualTo(DAY);
    }

    @Test
    void onlyWebAddressesAreKeptAsSources() {
        Article article = article("Answer.");
        ReflectionTestUtils.setField(article, "sources", List.of(
                Map.of("url", "https://example.org/a", "title", "A", "date", "2026-01-01"),
                Map.of("url", "javascript:alert(1)", "title", "Bad", "date", "2026-01-01"),
                Map.of("title", "No link")));
        returns(article);

        assertThat(service.legal().getFirst().sources()).extracting("url").containsExactly("https://example.org/a");
    }

    @Test
    void aMedicalAnswerSaysVetReviewIsPendingUntilAReviewerIsRecorded() {
        Article pending = article("Answer.");
        ReflectionTestUtils.setField(pending, "needsVet", true);
        Article signed = article("Answer.");
        ReflectionTestUtils.setField(signed, "needsVet", true);
        ReflectionTestUtils.setField(signed, "reviewer", Map.of("name", "Dr Vet"));
        ReflectionTestUtils.setField(signed, "reviewedAt", DAY);
        Article other = article("Answer.");
        returns(pending, signed, other);

        assertThat(service.legal()).extracting(FaqService.Faq::vetReviewPending).containsExactly(true, false, false);
    }

    @Test
    void generalFaqsAreReadByKindFaqAndKeepTheirTopic() {
        Article article = new Article(Article.Kind.FAQ, "slug", "Question?", "Answer.", DAY);
        ReflectionTestUtils.setField(article, "topic", "FEEDING");
        when(articles.findByKindAndStatusOrderByPosition(Article.Kind.FAQ, Article.Status.PUBLISHED))
                .thenReturn(List.of(article));

        assertThat(service.general()).singleElement().extracting(FaqService.Faq::topic).isEqualTo("FEEDING");
    }

    @Test
    void anAddressInsideDogWorldIsKeptButAProtocolRelativeOneIsNot() {
        Article article = article("Answer.");
        ReflectionTestUtils.setField(article, "sources", List.of(
                Map.of("url", "/emergency", "title", "Emergency"),
                Map.of("url", "//evil.example/x", "title", "Bad")));
        returns(article);

        assertThat(service.legal().getFirst().sources()).extracting("url").containsExactly("/emergency");
    }

    private void returns(Article... found) {
        when(articles.findByKindAndStatusOrderByPosition(Article.Kind.LEGAL_FAQ, Article.Status.PUBLISHED))
                .thenReturn(List.of(found));
    }

    private static Article article(String body) {
        return new Article(Article.Kind.LEGAL_FAQ, "slug", "Question?", body, DAY);
    }
}
