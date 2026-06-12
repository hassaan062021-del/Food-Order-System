package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.dto.MenuItemDTO;
import com.restaurant.pos.model.Category;
import com.restaurant.pos.service.MenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/menu")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<MenuItemDTO>>> getAllItems(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "true") boolean availableOnly) {

        List<MenuItemDTO> items;
        if (search != null && !search.isEmpty()) {
            items = menuService.searchItems(search);
        } else if (categoryId != null) {
            items = menuService.getItemsByCategory(categoryId);
        } else {
            items = availableOnly ? menuService.getAllAvailableItems() : menuService.getAllItems();
        }
        return ResponseEntity.ok(ApiResponse.success(items));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MenuItemDTO>> getItem(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(menuService.getItemById(id)));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<Category>>> getCategories() {
        return ResponseEntity.ok(ApiResponse.success(menuService.getAllCategories()));
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<Category>> createCategory(@RequestBody Category category) {
        return ResponseEntity.ok(ApiResponse.success("Category created", menuService.createCategory(category)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MenuItemDTO>> createItem(@RequestBody MenuItemDTO dto) {
        return ResponseEntity.ok(ApiResponse.success("Item created", menuService.createItem(dto)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MenuItemDTO>> updateItem(@PathVariable Long id, @RequestBody MenuItemDTO dto) {
        return ResponseEntity.ok(ApiResponse.success("Item updated", menuService.updateItem(id, dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteItem(@PathVariable Long id) {
        menuService.deleteItem(id);
        return ResponseEntity.ok(ApiResponse.success("Item deleted", null));
    }

    @PutMapping("/{id}/toggle")
    public ResponseEntity<ApiResponse<MenuItemDTO>> toggleAvailability(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(menuService.toggleAvailability(id)));
    }
}
