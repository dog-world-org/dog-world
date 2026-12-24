package org.dogworld.shop;

import java.time.LocalDate;
import java.util.List;

import org.dogworld.shared.ContentCache;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Published shop links, grouped on the page by category. Every link opens the partner's own store. */
@Service
@Transactional(readOnly = true)
class ShopService {

    record Link(long id, String title, String category, String partner, String url, String priceText, String why,
            String tone, Long imageMediaId, LocalDate lastChecked) {
    }

    private final ShopLinkRepository links;
    private final ContentCache cache;

    ShopService(ShopLinkRepository links, ContentCache cache) {
        this.links = links;
        this.cache = cache;
    }

    List<Link> published() {
        return cache.get("shop-links", () -> links.findByStatusOrderByCategoryAscPositionAscTitleAsc(ShopLink.Status.PUBLISHED)
                .stream()
                // The table only accepts https links; checked again so a hand-edited row cannot add a script link.
                .filter(l -> l.getUrl().startsWith("https://"))
                .map(l -> new Link(l.getId(), l.getTitle(), l.getCategory().name(), l.getPartner(), l.getUrl(),
                        l.getPriceText(), l.getWhy(), l.getTone(), l.getImageMediaId(), l.getLastCheckedAt()))
                .toList());
    }
}
