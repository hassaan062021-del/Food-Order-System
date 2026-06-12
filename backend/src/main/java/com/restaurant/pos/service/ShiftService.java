package com.restaurant.pos.service;

import com.restaurant.pos.model.Order;
import com.restaurant.pos.model.Shift;
import com.restaurant.pos.model.User;
import com.restaurant.pos.model.enums.OrderStatus;
import com.restaurant.pos.repository.OrderRepository;
import com.restaurant.pos.repository.ShiftRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final OrderRepository orderRepository;

    public Optional<Shift> getActiveShiftForUser(Long userId) {
        return shiftRepository.findByUserIdAndStatus(userId, "OPEN");
    }

    @Transactional
    public Shift openShift(User user, BigDecimal openingBalance) {
        Optional<Shift> existing = getActiveShiftForUser(user.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        Shift shift = Shift.builder()
                .user(user)
                .branch(user.getBranch())
                .startTime(LocalDateTime.now())
                .openingBalance(openingBalance)
                .status("OPEN")
                .build();

        log.info("Opening shift for user {} at branch {} with balance Rs. {}", user.getUsername(), user.getBranch().getName(), openingBalance);
        return shiftRepository.save(shift);
    }

    public BigDecimal calculateExpectedCash(Long shiftId) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new IllegalArgumentException("Shift not found ID: " + shiftId));

        List<Order> orders = orderRepository.findByShiftId(shiftId);
        BigDecimal cashSales = BigDecimal.ZERO;

        for (Order order : orders) {
            // Include both COMPLETED and SERVED orders for active tracking if paid in cash
            if ((order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.SERVED) 
                && "CASH".equalsIgnoreCase(order.getPaymentMethod())) {
                cashSales = cashSales.add(order.getTotalAmount());
            }
        }

        return shift.getOpeningBalance().add(cashSales);
    }

    @Transactional
    public Shift closeShift(Long shiftId, BigDecimal actualCash) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new IllegalArgumentException("Shift not found ID: " + shiftId));

        BigDecimal expected = calculateExpectedCash(shiftId);
        shift.setExpectedCash(expected);
        shift.setActualCash(actualCash);
        shift.setEndTime(LocalDateTime.now());
        shift.setStatus("CLOSED");

        log.info("Closing shift ID {} for user {}. Expected cash: Rs. {}, Actual cash: Rs. {}", 
                shiftId, shift.getUser().getUsername(), expected, actualCash);
        return shiftRepository.save(shift);
    }
}
