package org.dogworld.search;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One PostgreSQL full-text query over article, food_item, breed and place, using their search_vector columns
 * and GIN indexes (V2). Each word matches as a prefix, so "vom" finds "vomiting". The same visibility rules as
 * the pages apply: published only, listings need a check or a source, and no person (lawyer or individual) is
 * ever found through search.
 */
@Service
@Transactional(readOnly = true)
class SearchService {

    record Result(String type, String slug, String title, String snippet, String url) {
    }

    private static final int MOST = 30;

    // Every part reads only rows the public pages show. The tsquery is built from letters and digits only.
    private static final String SQL = """
            select * from (
              select 'FIRST_AID' as type, slug, title, summary as snippet, ts_rank(search_vector, q) * 1.5 as rank
                from article, to_tsquery('english', :query) q
               where kind = 'FIRST_AID' and deleted_at is null and status in (:statuses) and search_vector @@ q
              union all
              select kind, slug, title,
                     coalesce(nullif(summary, ''),
                              left(regexp_replace(body_md, '\\[([^]]*)\\]\\([^)]*\\)|[#*_>`]', '\\1', 'g'), 200)),
                     ts_rank(search_vector, q)
                from article, to_tsquery('english', :query) q
               where kind in ('LAW_GUIDE', 'FAQ', 'LEGAL_FAQ') and deleted_at is null and status = 'PUBLISHED'
                 and search_vector @@ q
              union all
              select 'FOOD', slug, name, verdict || ': ' || left(why, 160), ts_rank(search_vector, q) * 1.2
                from food_item, to_tsquery('english', :query) q
               where deleted_at is null and status in (:statuses) and search_vector @@ q
              union all
              select 'BREED', slug, name, tagline, ts_rank(search_vector, q)
                from breed, to_tsquery('english', :query) q
               where deleted_at is null and status in (:statuses) and search_vector @@ q
              union all
              select type, slug, name, coalesce(area, city, ''), ts_rank(search_vector, q) * 0.9
                from place, to_tsquery('english', :query) q
               where deleted_at is null and status = 'PUBLISHED' and search_vector @@ q
                 and type not in ('LAWYER') and coalesce(details ->> 'individual', 'false') <> 'true'
                 and (verified or details ->> 'source_url' like 'http%')
                 and (type <> 'FEEDING_SPOT' or details ->> 'approving_body' is not null)
            ) found
            order by rank desc, title
            limit :most""";

    private final JdbcClient database;
    private final List<String> statuses;

    SearchService(JdbcClient database, @Value("${dogworld.content.preview-in-review:false}") boolean previewInReview) {
        this.database = database;
        this.statuses = previewInReview ? List.of("PUBLISHED", "IN_REVIEW") : List.of("PUBLISHED");
    }

    List<Result> search(String words) {
        String query = tsQuery(words);
        if (query.isEmpty()) {
            return List.of();
        }
        return database.sql(SQL)
                .param("query", query)
                .param("statuses", statuses)
                .param("most", MOST)
                .query((row, n) -> {
                    String type = row.getString("type");
                    String slug = row.getString("slug");
                    String title = row.getString("title");
                    return new Result(type, slug, title, row.getString("snippet"), url(type, slug, title));
                })
                .list();
    }

    /** "Rat poison!" becomes "rat:* & poison:*". Up to six words, letters and digits only (any script). */
    static String tsQuery(String words) {
        if (words == null) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (String word : words.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (!word.isEmpty() && parts.size() < 6) {
                parts.add(word + ":*");
            }
        }
        return String.join(" & ", parts);
    }

    /** Where the result opens in the web app. */
    static String url(String type, String slug, String title) {
        return switch (type) {
            case "FIRST_AID" -> "/first-aid/" + slug;
            case "LAW_GUIDE" -> "/street-dogs#" + slug;
            case "FAQ" -> "/faq#" + slug;
            case "LEGAL_FAQ", "LEGAL_AID" -> "/legal-help#" + slug;
            case "FOOD" -> "/is-it-safe?q=" + java.net.URLEncoder.encode(title, java.nio.charset.StandardCharsets.UTF_8);
            case "BREED" -> "/breeds/" + slug;
            case "HOME_VET" -> "/home-vet#" + slug;
            case "GROOMER" -> "/grooming#" + slug;
            case "NGO" -> "/support#" + slug;
            case "FEEDING_SPOT" -> "/street-dogs/feeding-spots#" + slug;
            default -> "/directory/" + slug;
        };
    }
}
