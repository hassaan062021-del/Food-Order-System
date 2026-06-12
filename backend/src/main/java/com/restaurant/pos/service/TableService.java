package com.restaurant.pos.service;

import com.restaurant.pos.dto.TableDTO;
import com.restaurant.pos.model.Branch;
import com.restaurant.pos.model.Order;
import com.restaurant.pos.model.RestaurantTable;
import com.restaurant.pos.model.enums.OrderStatus;
import com.restaurant.pos.model.enums.TableStatus;
import com.restaurant.pos.repository.BranchRepository;
import com.restaurant.pos.repository.OrderRepository;
import com.restaurant.pos.repository.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TableService {

    private final RestaurantTableRepository tableRepository;
    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;

    public List<TableDTO> getAllTables() {
        return tableRepository.findAllByOrderByTableNumberAsc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<TableDTO> getTablesByBranch(Long branchId) {
        return tableRepository.findByBranchIdOrderByTableNumberAsc(branchId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public TableDTO getTableById(Long id) {
        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Table not found"));
        return toDTO(table);
    }

    @Transactional
    public TableDTO updateTableStatus(Long id, String status) {
        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Table not found"));
        table.setStatus(TableStatus.valueOf(status.toUpperCase()));
        table = tableRepository.save(table);
        return toDTO(table);
    }

    @Transactional
    public List<TableDTO> mergeTables(List<Long> tableIds) {
        if (tableIds.size() < 2) {
            throw new RuntimeException("Need at least 2 tables to merge");
        }

        Long primaryId = tableIds.get(0);
        RestaurantTable primary = tableRepository.findById(primaryId)
                .orElseThrow(() -> new RuntimeException("Primary table not found"));

        int totalCapacity = primary.getCapacity();
        Long branchId = primary.getBranch() != null ? primary.getBranch().getId() : null;

        for (int i = 1; i < tableIds.size(); i++) {
            Long currentTableId = tableIds.get(i);
            RestaurantTable table = tableRepository.findById(currentTableId)
                    .orElseThrow(() -> new RuntimeException("Table not found: " + currentTableId));
            table.setMergedWithId(primaryId);
            table.setStatus(TableStatus.OCCUPIED);
            totalCapacity += table.getCapacity();
            tableRepository.save(table);
        }

        primary.setCapacity(totalCapacity);
        primary.setStatus(TableStatus.OCCUPIED);
        tableRepository.save(primary);

        return branchId != null ? getTablesByBranch(branchId) : getAllTables();
    }

    @Transactional
    public List<TableDTO> splitTable(Long tableId) {
        RestaurantTable primary = tableRepository.findById(tableId)
                .orElseThrow(() -> new RuntimeException("Table not found"));
        
        Long branchId = primary.getBranch() != null ? primary.getBranch().getId() : null;
        List<RestaurantTable> mergedTables = tableRepository.findByMergedWithId(tableId);

        for (RestaurantTable table : mergedTables) {
            table.setMergedWithId(null);
            table.setStatus(TableStatus.AVAILABLE);
            table.setCapacity(4);
            tableRepository.save(table);
        }

        primary.setCapacity(4);
        primary.setStatus(TableStatus.AVAILABLE);
        tableRepository.save(primary);

        return branchId != null ? getTablesByBranch(branchId) : getAllTables();
    }

    @Transactional
    public TableDTO createTable(TableDTO dto) {
        Long branchId = dto.getBranchId() != null ? dto.getBranchId() : 1L;
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new RuntimeException("Branch not found ID: " + branchId));

        int number = dto.getTableNumber() != null ? dto.getTableNumber() : 0;
        if (number <= 0) {
            number = tableRepository.findByBranchIdOrderByTableNumberAsc(branchId).stream()
                    .mapToInt(RestaurantTable::getTableNumber)
                    .max()
                    .orElse(0) + 1;
        }

        if (tableRepository.findByTableNumberAndBranchId(number, branchId).isPresent()) {
            throw new RuntimeException("Table number " + number + " already exists in branch " + branch.getName());
        }

        RestaurantTable table = RestaurantTable.builder()
                .tableNumber(number)
                .capacity(dto.getCapacity() != null ? dto.getCapacity() : 4)
                .status(dto.getStatus() != null ? TableStatus.valueOf(dto.getStatus().toUpperCase()) : TableStatus.AVAILABLE)
                .zone(dto.getZone() != null ? dto.getZone() : "Main")
                .branch(branch)
                .build();

        table = tableRepository.save(table);
        return toDTO(table);
    }

    @Transactional
    public void deleteTable(Long id) {
        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Table not found"));
        
        List<Order> active = orderRepository.findByTableId(id);
        boolean hasActive = active.stream()
                .anyMatch(o -> o.getStatus() != OrderStatus.COMPLETED && o.getStatus() != OrderStatus.CANCELLED);
        if (hasActive) {
            throw new RuntimeException("Cannot delete table: there are active orders on this table.");
        }
        
        tableRepository.delete(table);
    }

    private TableDTO toDTO(RestaurantTable table) {
        Long currentOrderId = null;
        List<Order> tableOrders = orderRepository.findByTableId(table.getId());
        for (Order order : tableOrders) {
            if (order.getStatus() != OrderStatus.COMPLETED && order.getStatus() != OrderStatus.CANCELLED) {
                currentOrderId = order.getId();
                break;
            }
        }

        return TableDTO.builder()
                .id(table.getId())
                .tableNumber(table.getTableNumber())
                .capacity(table.getCapacity())
                .status(table.getStatus().name())
                .mergedWithId(table.getMergedWithId())
                .zone(table.getZone())
                .currentOrderId(currentOrderId)
                .branchId(table.getBranch() != null ? table.getBranch().getId() : null)
                .build();
    }
}
