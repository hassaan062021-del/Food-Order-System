package com.restaurant.pos.repository;

import com.restaurant.pos.model.RestaurantTable;
import com.restaurant.pos.model.enums.TableStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {
    List<RestaurantTable> findByStatus(TableStatus status);
    List<RestaurantTable> findByStatusAndBranchId(TableStatus status, Long branchId);
    Optional<RestaurantTable> findByTableNumber(Integer tableNumber);
    Optional<RestaurantTable> findByTableNumberAndBranchId(Integer tableNumber, Long branchId);
    List<RestaurantTable> findByMergedWithId(Long mergedWithId);
    List<RestaurantTable> findAllByOrderByTableNumberAsc();
    List<RestaurantTable> findByBranchIdOrderByTableNumberAsc(Long branchId);
}
