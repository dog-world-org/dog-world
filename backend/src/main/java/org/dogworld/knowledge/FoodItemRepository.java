package org.dogworld.knowledge;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface FoodItemRepository extends JpaRepository<FoodItem, Long> {

    List<FoodItem> findByStatusInOrderByName(Collection<Article.Status> statuses);

    Optional<FoodItem> findBySlug(String slug);

    Page<FoodItem> findByNameContainingIgnoreCase(String name, Pageable page);
}
