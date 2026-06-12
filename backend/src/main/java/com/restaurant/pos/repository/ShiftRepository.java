package com.restaurant.pos.repository;

import com.restaurant.pos.model.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShiftRepository extends JpaRepository<Shift, Long> {
    Optional<Shift> findByUserIdAndBranchIdAndStatus(Long userId, Long branchId, String status);
    Optional<Shift> findByUserIdAndStatus(Long userId, String status);
    List<Shift> findByBranchId(Long branchId);
}
