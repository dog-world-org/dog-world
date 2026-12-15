package org.dogworld.knowledge;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The FAQs (legal help and the topics on the questions page). Each answer names its sources and says when it was last compared with them. Until a lawyer
 * has signed an answer off, reviewedBy stays empty and the page says so.
 */
@Service
@Transactional(readOnly = true)
class FaqService {

    record Source(String url, String title, String date) {
    }

    record Faq(String slug, String topic, String question, List<String> answer, LocalDate lastReviewed,
            String reviewedBy, LocalDate reviewedAt, boolean vetReviewPending, List<Source> sources) {
    }

    private final ArticleRepository articles;

    FaqService(ArticleRepository articles) {
        this.articles = articles;
    }

    List<Faq> legal() {
        return faqs(Article.Kind.LEGAL_FAQ);
    }

    List<Faq> general() {
        return faqs(Article.Kind.FAQ);
    }

    private List<Faq> faqs(Article.Kind kind) {
        return articles.findByKindAndStatusOrderByPosition(kind, Article.Status.PUBLISHED).stream()
                .map(FaqService::faq)
                .toList();
    }

    private static Faq faq(Article article) {
        Object reviewer = article.getReviewer().get("name");
        boolean reviewed = reviewer != null && !reviewer.toString().isBlank() && article.getReviewedAt() != null;
        return new Faq(article.getSlug(), article.getTopic(), article.getTitle(), List.of(article.getBody().split("\n\\s*\n")),
                article.getLastReviewed(), reviewed ? reviewer.toString() : null,
                reviewed ? article.getReviewedAt() : null, article.isNeedsVet() && !reviewed,
                article.getSources().stream().map(FaqService::source).filter(s -> s.url() != null).toList());
    }

    /** Only http and https links, and addresses inside Dog World, are passed on: anything else could run a script. */
    private static Source source(Map<String, String> source) {
        String url = source.get("url");
        boolean ok = url != null && (url.startsWith("https://") || url.startsWith("http://")
                || (url.startsWith("/") && !url.startsWith("//")));
        return new Source(ok ? url : null, source.get("title"), source.get("date"));
    }
}
