package org.dogworld.shop;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.dogworld.shared.PageOf;
import org.dogworld.shared.Revisions;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Shop links in the admin panel. */
@Service
@Transactional
public class ShopAdmin {

    public record Row(long id, String title, String category, String partner, String status, Instant updatedAt) {
    }

    public record LinkForm(
            @NotBlank @Size(max = 200) String title,
            @NotNull ShopLink.Category category,
            @NotBlank @Size(max = 80) String partner,
            @NotBlank @Size(max = 500) @Pattern(regexp = "https://\\S+") String url,
            Long imageMediaId,
            @Size(max = 60) String priceText,
            @Size(max = 500) String why,
            @Pattern(regexp = "#[0-9a-fA-F]{6}") String tone,
            @PositiveOrZero int position,
            LocalDate lastCheckedAt) {
    }

    public record Saved(long id, String status, LinkForm form) {
    }

    private final ShopLinkRepository links;
    private final Revisions revisions;
    private final ContentCache cache;
    private final Clock clock;

    ShopAdmin(ShopLinkRepository links, Revisions revisions, ContentCache cache, Clock clock) {
        this.links = links;
        this.revisions = revisions;
        this.cache = cache;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageOf<Row> list(String query, int page, int size) {
        return PageOf.of(links.findByTitleContainingIgnoreCase(query == null ? "" : query.strip(),
                PageOf.request(page, size, Sort.by("category", "position", "title"))), l -> new Row(l.getId(),
                l.getTitle(), l.getCategory().name(), l.getPartner(), l.getStatus().name(), l.getUpdatedAt()));
    }

    @Transactional(readOnly = true)
    public Saved get(long id) {
        return saved(find(id));
    }

    public Saved save(Long id, LinkForm form, long by) {
        ShopLink link = id == null ? new ShopLink(form.title(), form.category(), form.partner(), form.url()) : find(id);
        link.apply(form, by);
        return store(link, by);
    }

    public Saved changeStatus(long id, ShopLink.Status status, long by) {
        ShopLink link = find(id);
        link.changeStatus(status, by);
        return store(link, by);
    }

    public void delete(long id, long by) {
        find(id).markDeleted(by, clock.instant());
        cache.clear();
    }

    private Saved store(ShopLink link, long by) {
        ShopLink stored = links.saveAndFlush(link);
        Saved result = saved(stored);
        revisions.record(Revisions.Target.SHOP_LINK, stored.getId(), result, by);
        cache.clear();
        return result;
    }

    private ShopLink find(long id) {
        return links.findById(id).orElseThrow(() -> ApiProblem.notFound("shop.unknown", "There is no such shop link."));
    }

    private static Saved saved(ShopLink l) {
        return new Saved(l.getId(), l.getStatus().name(), new LinkForm(l.getTitle(), l.getCategory(), l.getPartner(),
                l.getUrl(), l.getImageMediaId(), l.getPriceText(), l.getWhy(), l.getTone(), l.getPosition(),
                l.getLastCheckedAt()));
    }
}
