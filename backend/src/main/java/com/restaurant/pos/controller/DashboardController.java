package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.dto.DashboardStatsDTO;
import com.restaurant.pos.dto.UserDTO;
import com.restaurant.pos.service.DashboardService;
import com.restaurant.pos.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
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
        return null; // global fallback
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsDTO>> getStats(
            Authentication auth,
            @RequestParam(required = false) Long branchId) {
        Long bid = getBranchIdForUser(auth, branchId);
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getDashboardStats(bid)));
    }

    @GetMapping("/top-selling")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getTopSellingItems(
            Authentication auth,
            @RequestParam(required = false) Long branchId,
            @RequestParam(defaultValue = "today") String period) {
        Long bid = getBranchIdForUser(auth, branchId);
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getTopSellingItems(bid, period)));
    }
}
