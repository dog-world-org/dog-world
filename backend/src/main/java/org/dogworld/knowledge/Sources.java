package org.dogworld.knowledge;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Sources and vet sign-off, the same way for every kind of content. */
final class Sources {

    /** One source as pages show it. */
    record Source(String url, String title, String date) {
    }

    /** Who signed the content off. Null on a page means "vet review pending". */
    record Reviewer(String name, String registrationNo, LocalDate reviewedAt) {
    }

    private Sources() {
    }

    /** Only http and https links, and addresses inside Dog World, are kept: anything else could run a script. */
    static boolean safeUrl(String url) {
        return url != null && (url.startsWith("https://") || url.startsWith("http://")
                || (url.startsWith("/") && !url.startsWith("//")));
    }

    static List<Source> shown(List<Map<String, String>> sources) {
        return sources == null ? List.of() : sources.stream()
                .filter(s -> safeUrl(s.get("url")))
                .map(s -> new Source(s.get("url"), s.get("title"), s.get("date")))
                .toList();
    }

    /** What an admin saves: unsafe links are dropped, blank titles get the address. */
    static List<Map<String, String>> clean(List<Map<String, String>> sources) {
        return sources == null ? List.of() : sources.stream()
                .filter(s -> safeUrl(s.get("url")))
                .map(s -> Map.of("url", s.get("url"),
                        "title", blankTo(s.get("title"), s.get("url")),
                        "date", blankTo(s.get("date"), "")))
                .toList();
    }

    /** A reviewer counts only with a name and a date. */
    static Reviewer reviewer(Map<String, Object> reviewer, LocalDate reviewedAt) {
        Object name = reviewer == null ? null : reviewer.get("name");
        if (name == null || name.toString().isBlank() || reviewedAt == null) {
            return null;
        }
        Object number = reviewer.get("registration_no");
        return new Reviewer(name.toString(), number == null ? null : number.toString(), reviewedAt);
    }

    private static String blankTo(String value, String instead) {
        return value == null || value.isBlank() ? instead : value;
    }
}
