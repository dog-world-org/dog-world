package org.dogworld.shop;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ShopLinkRepository extends JpaRepository<ShopLink, Long> {

    List<ShopLink> findByStatusOrderByCategoryAscPositionAscTitleAsc(ShopLink.Status status);

    Page<ShopLink> findByTitleContainingIgnoreCase(String title, Pageable page);
}
