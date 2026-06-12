package com.restaurant.pos.service;

import com.restaurant.pos.dto.IngredientDTO;
import com.restaurant.pos.dto.RecipeItemDTO;
import com.restaurant.pos.model.*;
import com.restaurant.pos.repository.IngredientRepository;
import com.restaurant.pos.repository.MenuItemRepository;
import com.restaurant.pos.repository.RecipeItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final IngredientRepository ingredientRepository;
    private final RecipeItemRepository recipeItemRepository;
    private final MenuItemRepository menuItemRepository;

    public List<IngredientDTO> getIngredients(Long branchId) {
        return ingredientRepository.findByBranchId(branchId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<IngredientDTO> getLowStockIngredients(Long branchId) {
        return ingredientRepository.findLowStockByBranch(branchId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public IngredientDTO restock(Long ingredientId, BigDecimal quantity) {
        Ingredient ingredient = ingredientRepository.findById(ingredientId)
                .orElseThrow(() -> new IllegalArgumentException("Ingredient not found"));
        ingredient.setStockQuantity(ingredient.getStockQuantity().add(quantity));
        return toDTO(ingredientRepository.save(ingredient));
    }

    @Transactional
    public void deductStockForOrder(Order order) {
        if (order.getBranch() == null) {
            log.warn("Order #{} has no branch assigned. Skipping stock deduction.", order.getId());
            return;
        }

        Long branchId = order.getBranch().getId();
        log.info("Deducting inventory stock for Order #{} at Branch ID {}", order.getId(), branchId);

        for (OrderItem item : order.getItems()) {
            MenuItem menuItem = item.getMenuItem();
            List<RecipeItem> recipes = recipeItemRepository.findByMenuItemId(menuItem.getId());

            for (RecipeItem recipe : recipes) {
                Ingredient recipeIngredient = recipe.getIngredient();
                BigDecimal quantityToDeduct = recipe.getQuantityRequired().multiply(new BigDecimal(item.getQuantity()));

                // Look up matching ingredient in the order's branch by name
                Optional<Ingredient> branchIngredientOpt = ingredientRepository.findByNameAndBranchId(
                        recipeIngredient.getName(), branchId);

                if (branchIngredientOpt.isPresent()) {
                    Ingredient branchIngredient = branchIngredientOpt.get();
                    BigDecimal newStock = branchIngredient.getStockQuantity().subtract(quantityToDeduct);
                    
                    if (newStock.compareTo(BigDecimal.ZERO) < 0) {
                        log.warn("Insufficient stock for '{}' at branch {}. Available: {}, Required: {}. Deducting to negative.", 
                                branchIngredient.getName(), branchId, branchIngredient.getStockQuantity(), quantityToDeduct);
                    }
                    
                    branchIngredient.setStockQuantity(newStock);
                    ingredientRepository.save(branchIngredient);
                    log.debug("Deducted {} {} of '{}' at branch {}", quantityToDeduct, branchIngredient.getUnit(), branchIngredient.getName(), branchId);
                } else {
                    log.error("Ingredient '{}' not found at branch ID {}. Skipping deduction.", recipeIngredient.getName(), branchId);
                }
            }
        }
    }

    public List<RecipeItemDTO> getRecipe(Long menuItemId) {
        return recipeItemRepository.findByMenuItemId(menuItemId).stream()
                .map(r -> RecipeItemDTO.builder()
                        .ingredientId(r.getIngredient().getId())
                        .ingredientName(r.getIngredient().getName())
                        .quantityRequired(r.getQuantityRequired())
                        .unit(r.getIngredient().getUnit())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public void saveRecipe(Long menuItemId, List<RecipeItemDTO> recipeDTOs) {
        MenuItem menuItem = menuItemRepository.findById(menuItemId)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));

        recipeItemRepository.deleteByMenuItemId(menuItemId);

        List<RecipeItem> recipeItems = new ArrayList<>();
        for (RecipeItemDTO dto : recipeDTOs) {
            Ingredient ingredient = ingredientRepository.findById(dto.getIngredientId())
                    .orElseThrow(() -> new IllegalArgumentException("Ingredient not found ID: " + dto.getIngredientId()));

            recipeItems.add(RecipeItem.builder()
                    .menuItem(menuItem)
                    .ingredient(ingredient)
                    .quantityRequired(dto.getQuantityRequired())
                    .build());
        }

        recipeItemRepository.saveAll(recipeItems);
    }

    private IngredientDTO toDTO(Ingredient ingredient) {
        return IngredientDTO.builder()
                .id(ingredient.getId())
                .name(ingredient.getName())
                .stockQuantity(ingredient.getStockQuantity())
                .unit(ingredient.getUnit())
                .minStockLevel(ingredient.getMinStockLevel())
                .branchId(ingredient.getBranch().getId())
                .build();
    }
}
