package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.dto.InvoiceDTO;
import com.restaurant.pos.service.BillingService;
import com.restaurant.pos.service.PdfService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;
    private final PdfService pdfService;

    @PostMapping("/invoice/{orderId}")
    public ResponseEntity<ApiResponse<InvoiceDTO>> generateInvoice(
            @PathVariable Long orderId,
            @RequestBody(required = false) Map<String, Object> body) {
        BigDecimal discount = BigDecimal.ZERO;
        String paymentMethod = null;
        if (body != null) {
            if (body.containsKey("discount")) {
                discount = new BigDecimal(body.get("discount").toString());
            }
            if (body.containsKey("paymentMethod")) {
                paymentMethod = body.get("paymentMethod").toString();
            }
        }
        return ResponseEntity.ok(ApiResponse.success(billingService.generateInvoice(orderId, discount, paymentMethod)));
    }

    @GetMapping("/invoice/{id}")
    public ResponseEntity<ApiResponse<InvoiceDTO>> getInvoice(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(billingService.getInvoiceById(id)));
    }

    @GetMapping("/invoice/order/{orderId}")
    public ResponseEntity<ApiResponse<InvoiceDTO>> getInvoiceByOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(billingService.getInvoiceByOrderId(orderId)));
    }

    @PostMapping("/pay/{invoiceId}")
    public ResponseEntity<ApiResponse<InvoiceDTO>> processPayment(
            @PathVariable Long invoiceId,
            @RequestBody Map<String, Object> body) {
        String method = body.get("method").toString();
        BigDecimal amount = null;
        if (body.containsKey("amount") && body.get("amount") != null) {
            amount = new BigDecimal(body.get("amount").toString());
        }
        return ResponseEntity.ok(ApiResponse.success(billingService.processPayment(invoiceId, method, amount)));
    }

    @GetMapping("/invoice/{id}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {
        InvoiceDTO invoice = billingService.getInvoiceById(id);
        byte[] pdf = pdfService.generateInvoicePdf(invoice);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
