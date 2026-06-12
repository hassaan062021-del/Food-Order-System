package com.restaurant.pos.service;

import com.restaurant.pos.dto.OrderDTO;
import com.restaurant.pos.dto.OrderItemDTO;
import com.restaurant.pos.model.*;
import com.restaurant.pos.model.enums.OrderStatus;
import com.restaurant.pos.model.enums.OrderType;
import com.restaurant.pos.model.enums.TableStatus;
import com.restaurant.pos.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final MenuItemRepository menuItemRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantTableRepository tableRepository;
    private final UserRepository userRepository;
    private final ShiftService shiftService;
    private final InventoryService inventoryService;
    private final SseService sseService;

    @Transactional
    public OrderDTO createOrder(OrderDTO dto, String username) {
        Order order = Order.builder()
                .status(OrderStatus.PENDING)
                .orderType(OrderType.valueOf(dto.getOrderType() != null ? dto.getOrderType() : "DINE_IN"))
                .specialInstructions(dto.getSpecialInstructions())
                .customerName(dto.getCustomerName())
                .paymentMethod(dto.getPaymentMethod() != null ? dto.getPaymentMethod().toUpperCase() : "CASH")
                .build();

        // Link customer or staff
        if (username != null) {
            final Order finalOrder = order;
            customerRepository.findByUserUsername(username)
                    .ifPresentOrElse(
                        cust -> {
                            finalOrder.setCustomer(cust);
                            if (cust.getUser().getBranch() != null) {
                                finalOrder.setBranch(cust.getUser().getBranch());
                            }
                        },
                        () -> userRepository.findByUsername(username).ifPresent(user -> {
                            finalOrder.setStaff(user);
                            if (user.getBranch() != null) {
                                finalOrder.setBranch(user.getBranch());
                                
                                // Bind active shift for cashiers, waiters, and managers
                                shiftService.getActiveShiftForUser(user.getId()).ifPresentOrElse(
                                    finalOrder::setShift,
                                    () -> {
                                        // Auto-open shift with Rs. 0 balance if none is open (self-healing fallback)
                                        Shift defaultShift = shiftService.openShift(user, BigDecimal.ZERO);
                                        finalOrder.setShift(defaultShift);
                                    }
                                );
                            }
                        })
                    );
        }

        // Link table
        if (dto.getTableId() != null) {
            RestaurantTable table = tableRepository.findById(dto.getTableId())
                    .orElseThrow(() -> new RuntimeException("Table not found"));
            order.setTable(table);
            table.setStatus(TableStatus.OCCUPIED);
            tableRepository.save(table);
            if (order.getBranch() == null && table.getBranch() != null) {
                order.setBranch(table.getBranch());
            }
        }

        // Link staff override if specified in DTO
        if (dto.getStaffId() != null) {
            User staff = userRepository.findById(dto.getStaffId())
                    .orElseThrow(() -> new RuntimeException("Staff not found"));
            order.setStaff(staff);
            if (order.getBranch() == null && staff.getBranch() != null) {
                order.setBranch(staff.getBranch());
            }
        }

        order = orderRepository.save(order);

        // Build order items
        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (OrderItemDTO itemDto : dto.getItems()) {
            MenuItem menuItem = menuItemRepository.findById(itemDto.getMenuItemId())
                    .orElseThrow(() -> new RuntimeException("Menu item not found: " + itemDto.getMenuItemId()));

            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(itemDto.getQuantity()));

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .menuItem(menuItem)
                    .quantity(itemDto.getQuantity())
                    .unitPrice(menuItem.getPrice())
                    .subtotal(subtotal)
                    .specialNote(itemDto.getSpecialNote())
                    .prepared(false)
                    .build();

            orderItems.add(orderItem);
            total = total.add(subtotal);
        }

        orderItemRepository.saveAll(orderItems);
        order.setItems(orderItems);
        order.setTotalAmount(total);
        order = orderRepository.save(order);

        // Auto-deduct stock for Walk-in orders created as CONFIRMED directly
        if (order.getStatus() == OrderStatus.CONFIRMED || order.getStatus() == OrderStatus.COMPLETED) {
            inventoryService.deductStockForOrder(order);
        }

        sseService.broadcast("ORDER_CREATED", order.getId());

        return toDTO(order);
    }

    public OrderDTO getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        return toDTO(order);
    }

    public List<OrderDTO> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<OrderDTO> getAllOrdersByBranch(Long branchId) {
        return orderRepository.findByBranchIdOrderByCreatedAtDesc(branchId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<OrderDTO> getActiveOrders() {
        List<OrderStatus> activeStatuses = Arrays.asList(
                OrderStatus.PENDING, OrderStatus.CONFIRMED,
                OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.SERVED
        );
        return orderRepository.findActiveOrders(activeStatuses).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<OrderDTO> getActiveOrdersByBranch(Long branchId) {
        List<OrderStatus> activeStatuses = Arrays.asList(
                OrderStatus.PENDING, OrderStatus.CONFIRMED,
                OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.SERVED
        );
        return orderRepository.findActiveOrders(activeStatuses).stream()
                .filter(o -> o.getBranch() != null && o.getBranch().getId().equals(branchId))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<OrderDTO> getKitchenOrders() {
        List<OrderStatus> kitchenStatuses = Arrays.asList(
                OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY
        );
        return orderRepository.findActiveOrders(kitchenStatuses).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<OrderDTO> getKitchenOrdersByBranch(Long branchId) {
        List<OrderStatus> kitchenStatuses = Arrays.asList(
                OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY
        );
        return orderRepository.findActiveOrders(kitchenStatuses).stream()
                .filter(o -> o.getBranch() != null && o.getBranch().getId().equals(branchId))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<OrderDTO> getCustomerOrders(String username) {
        return customerRepository.findByUserUsername(username)
                .map(customer -> orderRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream()
                        .map(this::toDTO)
                        .collect(Collectors.toList()))
                .orElseGet(() -> {
                    return userRepository.findByUsername(username)
                            .map(user -> orderRepository.findByStaffIdOrderByCreatedAtDesc(user.getId()).stream()
                                    .map(this::toDTO)
                                    .collect(Collectors.toList()))
                            .orElse(new java.util.ArrayList<>());
                });
    }

    @Transactional
    public OrderDTO updateOrderStatus(Long id, String status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        OrderStatus oldStatus = order.getStatus();
        OrderStatus newStatus = OrderStatus.valueOf(status.toUpperCase());
        order.setStatus(newStatus);

        // Deduct inventory when transitioning to CONFIRMED or COMPLETED
        if ((newStatus == OrderStatus.CONFIRMED || newStatus == OrderStatus.COMPLETED) 
            && oldStatus != OrderStatus.CONFIRMED && oldStatus != OrderStatus.COMPLETED) {
            inventoryService.deductStockForOrder(order);
        }

        // Free table on completion
        if (newStatus == OrderStatus.COMPLETED && order.getTable() != null) {
            RestaurantTable table = order.getTable();
            List<Order> tableOrders = orderRepository.findByTableId(table.getId());
            boolean hasOtherActive = tableOrders.stream()
                    .anyMatch(o -> !o.getId().equals(id)
                            && o.getStatus() != OrderStatus.COMPLETED
                            && o.getStatus() != OrderStatus.CANCELLED);
            if (!hasOtherActive) {
                table.setStatus(TableStatus.AVAILABLE);
                tableRepository.save(table);
            }
        }

        order = orderRepository.save(order);
        sseService.broadcast("ORDER_UPDATED", order.getId());
        return toDTO(order);
    }

    @Transactional
    public void markItemPrepared(Long itemId) {
        OrderItem item = orderItemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Order item not found"));
        item.setPrepared(true);
        orderItemRepository.save(item);

        // Auto-advance to READY if all items prepared
        Order order = item.getOrder();
        List<OrderItem> allItems = orderItemRepository.findByOrderId(order.getId());
        boolean allPrepared = allItems.stream().allMatch(OrderItem::isPrepared);
        if (allPrepared) {
            order.setStatus(OrderStatus.READY);
            orderRepository.save(order);
        }
        sseService.broadcast("ORDER_UPDATED", order.getId());
    }

    public OrderDTO toDTO(Order order) {
        List<OrderItemDTO> itemDTOs = order.getItems() != null
                ? order.getItems().stream().map(this::toItemDTO).collect(Collectors.toList())
                : new ArrayList<>();

        return OrderDTO.builder()
                .id(order.getId())
                .customerId(order.getCustomer() != null ? order.getCustomer().getId() : null)
                .customerName(order.getCustomerName() != null ? order.getCustomerName() : (order.getCustomer() != null ? order.getCustomer().getUser().getFullName() : "Walk-in"))
                .tableId(order.getTable() != null ? order.getTable().getId() : null)
                .tableNumber(order.getTable() != null ? order.getTable().getTableNumber() : null)
                .staffId(order.getStaff() != null ? order.getStaff().getId() : null)
                .staffName(order.getStaff() != null ? order.getStaff().getFullName() : null)
                .status(order.getStatus().name())
                .orderType(order.getOrderType().name())
                .totalAmount(order.getTotalAmount())
                .specialInstructions(order.getSpecialInstructions())
                .paymentMethod(order.getPaymentMethod())
                .items(itemDTOs)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private OrderItemDTO toItemDTO(OrderItem item) {
        return OrderItemDTO.builder()
                .id(item.getId())
                .menuItemId(item.getMenuItem().getId())
                .menuItemName(item.getMenuItem().getName())
                .menuItemImage(item.getMenuItem().getImageUrl())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .specialNote(item.getSpecialNote())
                .prepared(item.isPrepared())
                .station(item.getMenuItem().getStation())
                .build();
    }
}
