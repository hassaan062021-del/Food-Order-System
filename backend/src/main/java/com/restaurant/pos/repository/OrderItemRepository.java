package com.restaurant.pos.repository;

import com.restaurant.pos.model.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderId(Long orderId);

    @Query("SELECT oi.menuItem.name, SUM(oi.quantity) as totalQty, SUM(oi.subtotal) as totalRevenue " +
           "FROM OrderItem oi WHERE oi.order.createdAt BETWEEN :start AND :end " +
           "GROUP BY oi.menuItem.id, oi.menuItem.name ORDER BY totalQty DESC")
    List<Object[]> findTopSellingItems(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT oi.menuItem.name, SUM(oi.quantity) as totalQty, SUM(oi.subtotal) as totalRevenue " +
           "FROM OrderItem oi WHERE oi.order.branch.id = :branchId AND oi.order.createdAt BETWEEN :start AND :end " +
           "GROUP BY oi.menuItem.id, oi.menuItem.name ORDER BY totalQty DESC")
    List<Object[]> findTopSellingItemsByBranch(@Param("branchId") Long branchId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
