package org.dogworld.knowledge;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The legal FAQ. Each answer names its sources and says when it was last compared with them. Until a lawyer
 * has signed an answer off, reviewedBy stays empty and the page says so.
 */
@Service
@Transactional(readOnly = true)
class LegalFaqService {

    record Source(String url, String title, String date) {
    }

    record Faq(String slug, String question, List<String> answer, LocalDate lastReviewed, String reviewedBy,
            LocalDate reviewedAt, List<Source> sources) {
    }

    private final ArticleRepository articles;

    LegalFaqService(ArticleRepository articles) {
        this.articles = articles;
    }

    List<Faq> faq() {
        return articles.findByKindAndStatusOrderByPosition(Article.Kind.LEGAL_FAQ, Article.Status.PUBLISHED).stream()
                .map(LegalFaqService::faq)
                .toList();
    }

    private static Faq faq(Article article) {
        Object reviewer = article.getReviewer().get("name");
        boolean reviewed = reviewer != null && !reviewer.toString().isBlank() && article.getReviewedAt() != null;
        return new Faq(article.getSlug(), article.getTitle(), List.of(article.getBody().split("\n\\s*\n")),
                article.getLastReviewed(), reviewed ? reviewer.toString() : null,
                reviewed ? article.getReviewedAt() : null,
                article.getSources().stream().map(LegalFaqService::source).filter(s -> s.url() != null).toList());
    }

    /** Only http and https links are passed on: anything else could run a script when clicked. */
    private static Source source(Map<String, String> source) {
        String url = source.get("url");
        boolean web = url != null && (url.startsWith("https://") || url.startsWith("http://"));
        return new Source(web ? url : null, source.get("title"), source.get("date"));
    }
}
