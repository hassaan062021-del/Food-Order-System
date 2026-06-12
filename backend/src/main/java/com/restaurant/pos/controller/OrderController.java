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
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderDTO>> createOrder(@RequestBody OrderDTO dto, Authentication auth) {
        String username = auth != null ? auth.getName() : null;
        OrderDTO order = orderService.createOrder(dto, username);
        return ResponseEntity.ok(ApiResponse.success("Order placed successfully", order));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderDTO>> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(id)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getAllOrders(Authentication auth) {
        if (auth != null) {
            UserDTO user = userService.getUserByUsername(auth.getName());
            if (user.getBranchId() != null) {
                return ResponseEntity.ok(ApiResponse.success(orderService.getAllOrdersByBranch(user.getBranchId())));
            }
        }
        return ResponseEntity.ok(ApiResponse.success(orderService.getAllOrders()));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getActiveOrders(Authentication auth) {
        if (auth != null) {
            UserDTO user = userService.getUserByUsername(auth.getName());
            if (user.getBranchId() != null) {
                return ResponseEntity.ok(ApiResponse.success(orderService.getActiveOrdersByBranch(user.getBranchId())));
            }
        }
        return ResponseEntity.ok(ApiResponse.success(orderService.getActiveOrders()));
      }

    @GetMapping("/my-orders")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getMyOrders(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getCustomerOrders(auth.getName())));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<OrderDTO>> updateStatus(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(orderService.updateOrderStatus(id, body.get("status"))));
    }
}
