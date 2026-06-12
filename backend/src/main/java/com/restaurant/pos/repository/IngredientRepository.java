package com.restaurant.pos.repository;

import com.restaurant.pos.model.Ingredient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IngredientRepository extends JpaRepository<Ingredient, Long> {
    List<Ingredient> findByBranchId(Long branchId);

    Optional<Ingredient> findByNameAndBranchId(String name, Long branchId);

    @Query("SELECT i FROM Ingredient i WHERE i.branch.id = :branchId AND i.stockQuantity <= i.minStockLevel")
    List<Ingredient> findLowStockByBranch(Long branchId);
}
