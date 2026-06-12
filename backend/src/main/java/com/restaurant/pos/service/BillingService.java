package com.restaurant.pos.service;

import com.restaurant.pos.dto.InvoiceDTO;
import com.restaurant.pos.dto.PaymentDTO;
import com.restaurant.pos.model.Invoice;
import com.restaurant.pos.model.Order;
import com.restaurant.pos.model.Payment;
import com.restaurant.pos.model.enums.OrderStatus;
import com.restaurant.pos.model.enums.PaymentMethod;
import com.restaurant.pos.model.enums.PaymentStatus;
import com.restaurant.pos.repository.InvoiceRepository;
import com.restaurant.pos.repository.OrderRepository;
import com.restaurant.pos.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderService orderService;
    private final SseService sseService;

    @Value("${app.tax-rate}")
    private double taxRate;

    @Transactional
    public InvoiceDTO generateInvoice(Long orderId, BigDecimal discount, String paymentMethod) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Return existing invoice if already generated
        if (invoiceRepository.findByOrderId(orderId).isPresent()) {
            return toDTO(invoiceRepository.findByOrderId(orderId).get());
        }

        // Determine payment method (fall back to order preference if not provided)
        String finalMethod = paymentMethod != null ? paymentMethod.toUpperCase() : 
                             (order.getPaymentMethod() != null ? order.getPaymentMethod().toUpperCase() : "CASH");

        double methodTaxRate = ("CARD".equals(finalMethod)) ? 5.0 : 16.0;

        BigDecimal subtotal = order.getTotalAmount();
        BigDecimal discountAmount = discount != null ? discount : BigDecimal.ZERO;
        BigDecimal afterDiscount = subtotal.subtract(discountAmount);
        BigDecimal taxAmount = afterDiscount.multiply(BigDecimal.valueOf(methodTaxRate / 100))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = afterDiscount.add(taxAmount);

        Invoice invoice = Invoice.builder()
                .order(order)
                .subtotal(subtotal)
                .taxAmount(taxAmount)
                .discount(discountAmount)
                .total(total)
                .taxRate(BigDecimal.valueOf(methodTaxRate))
                .build();

        invoice = invoiceRepository.save(invoice);
        return toDTO(invoice);
    }

    @Transactional
    public InvoiceDTO processPayment(Long invoiceId, String paymentMethod, BigDecimal payAmount) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        String finalMethod = paymentMethod.toUpperCase();
        double methodTaxRate = ("CARD".equals(finalMethod)) ? 5.0 : 16.0;

        // Update invoice totals on the first payment only, to lock it
        java.util.List<Payment> existingPayments = paymentRepository.findAllByOrderId(invoice.getOrder().getId());
        if (existingPayments.isEmpty()) {
            BigDecimal subtotal = invoice.getSubtotal();
            BigDecimal discountAmount = invoice.getDiscount();
            BigDecimal afterDiscount = subtotal.subtract(discountAmount);
            BigDecimal taxAmount = afterDiscount.multiply(BigDecimal.valueOf(methodTaxRate / 100))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal total = afterDiscount.add(taxAmount);

            invoice.setTaxRate(BigDecimal.valueOf(methodTaxRate));
            invoice.setTaxAmount(taxAmount);
            invoice.setTotal(total);
            invoice = invoiceRepository.save(invoice);
        }

        BigDecimal invoiceTotal = invoice.getTotal();
        BigDecimal totalPaidSoFar = existingPayments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = invoiceTotal.subtract(totalPaidSoFar);
        BigDecimal actualPayAmount = payAmount != null ? payAmount : remaining;

        if (actualPayAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }

        Payment payment = Payment.builder()
                .order(invoice.getOrder())
                .amount(actualPayAmount)
                .method(PaymentMethod.valueOf(finalMethod))
                .status(PaymentStatus.COMPLETED)
                .transactionRef("TXN-" + System.currentTimeMillis())
                .build();

        paymentRepository.save(payment);

        BigDecimal newTotalPaid = totalPaidSoFar.add(actualPayAmount);

        // Mark order as completed if fully paid
        if (newTotalPaid.compareTo(invoiceTotal) >= 0) {
            invoice.getOrder().setStatus(OrderStatus.COMPLETED);
            invoice.getOrder().setPaymentMethod(finalMethod);
            orderRepository.save(invoice.getOrder());
        }

        invoice = invoiceRepository.save(invoice);
        
        // Broadcast updates
        sseService.broadcast("ORDER_UPDATED", invoice.getOrder().getId());
        
        return toDTO(invoice);
    }

    public InvoiceDTO getInvoiceByOrderId(Long orderId) {
        return invoiceRepository.findByOrderId(orderId)
                .map(this::toDTO)
                .orElse(null);
    }

    public InvoiceDTO getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
        return toDTO(invoice);
    }

    private InvoiceDTO toDTO(Invoice invoice) {
        List<Payment> payments = paymentRepository.findAllByOrderId(invoice.getOrder().getId());
        List<PaymentDTO> paymentDTOs = payments.stream()
                .map(p -> PaymentDTO.builder()
                        .id(p.getId())
                        .amount(p.getAmount())
                        .method(p.getMethod().name())
                        .status(p.getStatus().name())
                        .transactionRef(p.getTransactionRef())
                        .paidAt(p.getPaidAt())
                        .build())
                .collect(Collectors.toList());

        return InvoiceDTO.builder()
                .id(invoice.getId())
                .orderId(invoice.getOrder().getId())
                .subtotal(invoice.getSubtotal())
                .taxAmount(invoice.getTaxAmount())
                .discount(invoice.getDiscount())
                .total(invoice.getTotal())
                .taxRate(invoice.getTaxRate())
                .pdfPath(invoice.getPdfPath())
                .generatedAt(invoice.getGeneratedAt())
                .order(orderService.toDTO(invoice.getOrder()))
                .payments(paymentDTOs)
                .build();
    }
}
