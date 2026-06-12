package com.restaurant.pos.repository;

import com.restaurant.pos.model.RecipeItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecipeItemRepository extends JpaRepository<RecipeItem, Long> {
    List<RecipeItem> findByMenuItemId(Long menuItemId);
    void deleteByMenuItemId(Long menuItemId);
}
