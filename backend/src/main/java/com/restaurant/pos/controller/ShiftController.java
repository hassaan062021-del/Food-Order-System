package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.model.Shift;
import com.restaurant.pos.model.User;
import com.restaurant.pos.repository.UserRepository;
import com.restaurant.pos.service.ShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftService shiftService;
    private final UserRepository userRepository;

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getActiveShift(Authentication auth) {
        if (auth == null) {
            return ResponseEntity.ok(ApiResponse.error("Not authenticated"));
        }

        Optional<User> userOpt = userRepository.findByUsername(auth.getName());
        if (!userOpt.isPresent()) {
            return ResponseEntity.ok(ApiResponse.error("User not found"));
        }

        User user = userOpt.get();
        Optional<Shift> activeOpt = shiftService.getActiveShiftForUser(user.getId());

        if (activeOpt.isPresent()) {
            Shift active = activeOpt.get();
            BigDecimal expected = shiftService.calculateExpectedCash(active.getId());
            
            Map<String, Object> data = new HashMap<>();
            data.put("shiftId", active.getId());
            data.put("openingBalance", active.getOpeningBalance());
            data.put("expectedCash", expected);
            data.put("status", active.getStatus());
            data.put("startTime", active.getStartTime());
            data.put("username", user.getUsername());
            data.put("branchName", user.getBranch() != null ? user.getBranch().getName() : "Global");

            return ResponseEntity.ok(ApiResponse.success(data));
        } else {
            return ResponseEntity.ok(ApiResponse.success("No active shift open", null));
        }
    }

    @PostMapping("/open")
    public ResponseEntity<ApiResponse<Map<String, Object>>> openShift(
            Authentication auth,
            @RequestBody Map<String, Object> payload) {
        if (auth == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Not authenticated"));
        }

        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        BigDecimal balance = new BigDecimal(payload.getOrDefault("openingBalance", 0).toString());
        Shift opened = shiftService.openShift(user, balance);

        Map<String, Object> data = new HashMap<>();
        data.put("shiftId", opened.getId());
        data.put("openingBalance", opened.getOpeningBalance());
        data.put("status", opened.getStatus());

        return ResponseEntity.ok(ApiResponse.success("Shift opened successfully", data));
    }

    @PostMapping("/close")
    public ResponseEntity<ApiResponse<Map<String, Object>>> closeShift(
            Authentication auth,
            @RequestBody Map<String, Object> payload) {
        if (auth == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Not authenticated"));
        }

        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Optional<Shift> activeOpt = shiftService.getActiveShiftForUser(user.getId());
        if (!activeOpt.isPresent()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("No active shift found to close"));
        }

        BigDecimal actual = new BigDecimal(payload.getOrDefault("actualCash", 0).toString());
        Shift closed = shiftService.closeShift(activeOpt.get().getId(), actual);

        Map<String, Object> data = new HashMap<>();
        data.put("shiftId", closed.getId());
        data.put("openingBalance", closed.getOpeningBalance());
        data.put("expectedCash", closed.getExpectedCash());
        data.put("actualCash", closed.getActualCash());
        data.put("discrepancy", closed.getActualCash().subtract(closed.getExpectedCash()));
        data.put("status", closed.getStatus());

        return ResponseEntity.ok(ApiResponse.success("Shift closed successfully", data));
    }
}
