package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.dto.OrderDTO;
import com.restaurant.pos.dto.UserDTO;
import com.restaurant.pos.service.OrderService;
import com.restaurant.pos.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kitchen")
@RequiredArgsConstructor
public class KitchenController {

    private final OrderService orderService;
    private final UserService userService;

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getKitchenOrders(Authentication auth) {
        if (auth != null) {
            UserDTO user = userService.getUserByUsername(auth.getName());
            if (user.getBranchId() != null) {
                return ResponseEntity.ok(ApiResponse.success(orderService.getKitchenOrdersByBranch(user.getBranchId())));
            }
        }
        return ResponseEntity.ok(ApiResponse.success(orderService.getKitchenOrders()));
    }

    @PutMapping("/items/{itemId}/prepared")
    public ResponseEntity<ApiResponse<Void>> markItemPrepared(@PathVariable Long itemId) {
        orderService.markItemPrepared(itemId);
        return ResponseEntity.ok(ApiResponse.success("Item marked as prepared", null));
    }

    @PutMapping("/orders/{id}/status")
    public ResponseEntity<ApiResponse<OrderDTO>> updateOrderStatus(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(orderService.updateOrderStatus(id, body.get("status"))));
    }
}
