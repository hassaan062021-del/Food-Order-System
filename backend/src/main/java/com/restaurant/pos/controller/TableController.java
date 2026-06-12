package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.dto.TableDTO;
import com.restaurant.pos.dto.UserDTO;
import com.restaurant.pos.service.TableService;
import com.restaurant.pos.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tables")
@RequiredArgsConstructor
public class TableController {

    private final TableService tableService;
    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<TableDTO>>> getAllTables(Authentication auth) {
        if (auth != null) {
            UserDTO user = userService.getUserByUsername(auth.getName());
            if (user.getBranchId() != null) {
                return ResponseEntity.ok(ApiResponse.success(tableService.getTablesByBranch(user.getBranchId())));
            }
        }
        return ResponseEntity.ok(ApiResponse.success(tableService.getAllTables()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TableDTO>> getTable(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(tableService.getTableById(id)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<TableDTO>> updateStatus(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(tableService.updateTableStatus(id, body.get("status"))));
    }

    @PostMapping("/merge")
    public ResponseEntity<ApiResponse<List<TableDTO>>> mergeTables(@RequestBody Map<String, List<Long>> body) {
        return ResponseEntity.ok(ApiResponse.success(tableService.mergeTables(body.get("tableIds"))));
    }

    @PostMapping("/{id}/split")
    public ResponseEntity<ApiResponse<List<TableDTO>>> splitTable(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(tableService.splitTable(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TableDTO>> createTable(@RequestBody TableDTO dto) {
        return ResponseEntity.ok(ApiResponse.success("Table created successfully", tableService.createTable(dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTable(@PathVariable Long id) {
        tableService.deleteTable(id);
        return ResponseEntity.ok(ApiResponse.success("Table deleted successfully", null));
    }
}
