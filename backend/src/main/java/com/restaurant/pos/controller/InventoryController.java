package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.dto.IngredientDTO;
import com.restaurant.pos.dto.RecipeItemDTO;
import com.restaurant.pos.dto.UserDTO;
import com.restaurant.pos.service.InventoryService;
import com.restaurant.pos.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final UserService userService;

    private Long getBranchIdForUser(Authentication auth, Long requestedBranchId) {
        if (requestedBranchId != null) {
            return requestedBranchId;
        }
        if (auth != null) {
            UserDTO user = userService.getUserByUsername(auth.getName());
            if (user.getBranchId() != null) {
                return user.getBranchId();
            }
        }
        return 1L; // default branch fallback
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<IngredientDTO>>> getInventory(
            Authentication auth,
            @RequestParam(required = false) Long branchId) {
        Long bid = getBranchIdForUser(auth, branchId);
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getIngredients(bid)));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse<List<IngredientDTO>>> getLowStock(
            Authentication auth,
            @RequestParam(required = false) Long branchId) {
        Long bid = getBranchIdForUser(auth, branchId);
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getLowStockIngredients(bid)));
    }

    @PostMapping("/restock")
    public ResponseEntity<ApiResponse<IngredientDTO>> restock(
            @RequestBody Map<String, Object> payload) {
        try {
            Long ingredientId = Long.valueOf(payload.get("ingredientId").toString());
            BigDecimal quantity = new BigDecimal(payload.get("quantity").toString());
            IngredientDTO updated = inventoryService.restock(ingredientId, quantity);
            return ResponseEntity.ok(ApiResponse.success("Restocked successfully", updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/recipe/{itemId}")
    public ResponseEntity<ApiResponse<List<RecipeItemDTO>>> getRecipe(@PathVariable Long itemId) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getRecipe(itemId)));
    }

    @PostMapping("/recipe/{itemId}")
    public ResponseEntity<ApiResponse<Void>> saveRecipe(
            @PathVariable Long itemId,
            @RequestBody List<RecipeItemDTO> recipes) {
        try {
            inventoryService.saveRecipe(itemId, recipes);
            return ResponseEntity.ok(ApiResponse.success("Recipe updated successfully", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
