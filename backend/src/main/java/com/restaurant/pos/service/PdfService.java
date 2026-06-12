package com.restaurant.pos.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.restaurant.pos.dto.InvoiceDTO;
import com.restaurant.pos.dto.OrderItemDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PdfService {

    @Value("${app.restaurant-name}")
    private String restaurantName;

    @Value("${app.currency}")
    private String currency;

    private static final DeviceRgb PRIMARY_COLOR = new DeviceRgb(232, 126, 4);
    private static final DeviceRgb DARK_COLOR = new DeviceRgb(30, 30, 30);

    public byte[] generateInvoicePdf(InvoiceDTO invoice) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
            Document doc = new Document(pdfDoc);

            // Header
            doc.add(new Paragraph(restaurantName)
                    .setFontSize(24).setBold().setFontColor(PRIMARY_COLOR)
                    .setTextAlignment(TextAlignment.CENTER));
            doc.add(new Paragraph("INVOICE")
                    .setFontSize(18).setTextAlignment(TextAlignment.CENTER).setFontColor(DARK_COLOR));
            doc.add(new Paragraph("Invoice #: INV-" + String.format("%06d", invoice.getId()))
                    .setTextAlignment(TextAlignment.RIGHT));
            doc.add(new Paragraph("Order #: ORD-" + String.format("%06d", invoice.getOrderId()))
                    .setTextAlignment(TextAlignment.RIGHT));
            doc.add(new Paragraph("Date: " + (invoice.getGeneratedAt() != null
                    ? invoice.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    : LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))))
                    .setTextAlignment(TextAlignment.RIGHT));
            if (invoice.getOrder() != null && invoice.getOrder().getCustomerName() != null) {
                doc.add(new Paragraph("Customer: " + invoice.getOrder().getCustomerName())
                        .setFontSize(11).setBold().setTextAlignment(TextAlignment.LEFT));
            }
            doc.add(new Paragraph("\n"));

            // Items table
            Table table = new Table(UnitValue.createPercentArray(new float[]{5, 40, 10, 20, 25}))
                    .useAllAvailableWidth();
            table.addHeaderCell(headerCell("#"));
            table.addHeaderCell(headerCell("Item"));
            table.addHeaderCell(headerCell("Qty"));
            table.addHeaderCell(headerCell("Price"));
            table.addHeaderCell(headerCell("Subtotal"));

            if (invoice.getOrder() != null && invoice.getOrder().getItems() != null) {
                int i = 1;
                for (OrderItemDTO item : invoice.getOrder().getItems()) {
                    table.addCell(cell(String.valueOf(i++)));
                    table.addCell(cell(item.getMenuItemName()));
                    table.addCell(cell(String.valueOf(item.getQuantity())));
                    table.addCell(cell(currency + item.getUnitPrice()));
                    table.addCell(cell(currency + item.getSubtotal()));
                }
            }
            doc.add(table);
            doc.add(new Paragraph("\n"));

            // Totals
            Table totals = new Table(UnitValue.createPercentArray(new float[]{70, 30})).useAllAvailableWidth();
            totals.addCell(rightCell("Subtotal:"));
            totals.addCell(rightCell(currency + invoice.getSubtotal()));
            if (invoice.getDiscount() != null && invoice.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
                totals.addCell(rightCell("Discount:"));
                totals.addCell(rightCell("-" + currency + invoice.getDiscount()));
            }
            totals.addCell(rightCell("Tax (" + invoice.getTaxRate() + "%):"));
            totals.addCell(rightCell(currency + invoice.getTaxAmount()));
            totals.addCell(new Cell().add(new Paragraph("TOTAL:").setBold()).setTextAlignment(TextAlignment.RIGHT).setBorder(null).setFontSize(14));
            totals.addCell(new Cell().add(new Paragraph(currency + invoice.getTotal()).setBold()).setTextAlignment(TextAlignment.RIGHT).setBorder(null).setFontSize(14).setFontColor(PRIMARY_COLOR));
            doc.add(totals);

            doc.add(new Paragraph("\n\nThank you for dining with us!")
                    .setTextAlignment(TextAlignment.CENTER).setFontColor(new DeviceRgb(128, 128, 128)));

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating invoice PDF", e);
        }
    }

    public byte[] generateDailySalesReport(Map<String, Object> data) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
            Document doc = new Document(pdfDoc);

            addHeader(doc, "Daily Sales Report");
            doc.add(new Paragraph("Date: " + data.get("date")).setFontSize(12));
            doc.add(new Paragraph("Total Orders: " + data.get("totalOrders")).setFontSize(12));
            Object revenue = data.get("totalRevenue");
            doc.add(new Paragraph("Total Revenue: " + currency + (revenue != null ? revenue : "0.00"))
                    .setFontSize(14).setBold().setFontColor(PRIMARY_COLOR));

            @SuppressWarnings("unchecked")
            List<Object[]> breakdown = (List<Object[]>) data.get("paymentBreakdown");
            if (breakdown != null && !breakdown.isEmpty()) {
                doc.add(new Paragraph("\nPayment Breakdown").setBold().setFontSize(14));
                Table table = new Table(UnitValue.createPercentArray(new float[]{40, 30, 30})).useAllAvailableWidth();
                table.addHeaderCell(headerCell("Method"));
                table.addHeaderCell(headerCell("Count"));
                table.addHeaderCell(headerCell("Amount"));
                for (Object[] row : breakdown) {
                    table.addCell(cell(String.valueOf(row[0])));
                    table.addCell(cell(String.valueOf(row[1])));
                    table.addCell(cell(currency + row[2]));
                }
                doc.add(table);
            }

            addFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating daily sales report PDF", e);
        }
    }

    public byte[] generateMonthlyRevenueReport(Map<String, Object> data) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
            Document doc = new Document(pdfDoc);

            addHeader(doc, "Monthly Revenue Report");
            doc.add(new Paragraph("Period: " + data.get("year") + "-" + String.format("%02d", (Integer) data.get("month"))).setFontSize(12));
            doc.add(new Paragraph("Total Orders: " + data.get("totalOrders")).setFontSize(12));
            Object rev = data.get("totalRevenue");
            doc.add(new Paragraph("Total Revenue: " + currency + (rev != null ? rev : "0.00"))
                    .setFontSize(14).setBold().setFontColor(PRIMARY_COLOR));

            doc.add(new Paragraph("\nDaily Breakdown").setBold().setFontSize(14));
            Table table = new Table(UnitValue.createPercentArray(new float[]{40, 30, 30})).useAllAvailableWidth();
            table.addHeaderCell(headerCell("Date"));
            table.addHeaderCell(headerCell("Orders"));
            table.addHeaderCell(headerCell("Revenue"));

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> daily = (List<Map<String, Object>>) data.get("dailyBreakdown");
            if (daily != null) {
                for (Map<String, Object> day : daily) {
                    table.addCell(cell(String.valueOf(day.get("date"))));
                    table.addCell(cell(String.valueOf(day.get("orders"))));
                    Object dayRev = day.get("revenue");
                    table.addCell(cell(currency + (dayRev != null ? dayRev : "0.00")));
                }
            }
            doc.add(table);

            addFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating monthly revenue report PDF", e);
        }
    }

    public byte[] generateTopItemsReport(List<Map<String, Object>> items) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
            Document doc = new Document(pdfDoc);

            addHeader(doc, "Most Sold Items Report");
            Table table = new Table(UnitValue.createPercentArray(new float[]{10, 45, 20, 25})).useAllAvailableWidth();
            table.addHeaderCell(headerCell("Rank"));
            table.addHeaderCell(headerCell("Item"));
            table.addHeaderCell(headerCell("Qty Sold"));
            table.addHeaderCell(headerCell("Revenue"));

            int rank = 1;
            for (Map<String, Object> item : items) {
                table.addCell(cell(String.valueOf(rank++)));
                table.addCell(cell(String.valueOf(item.get("name"))));
                table.addCell(cell(String.valueOf(item.get("quantity"))));
                table.addCell(cell(currency + item.get("revenue")));
            }
            doc.add(table);

            addFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating top items report PDF", e);
        }
    }

    public byte[] generateTableOccupancyReport(Map<String, Object> data) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
            Document doc = new Document(pdfDoc);

            addHeader(doc, "Table Occupancy Report");
            Table table = new Table(UnitValue.createPercentArray(new float[]{50, 50})).useAllAvailableWidth();
            table.addCell(cell("Total Tables")); table.addCell(cell(String.valueOf(data.get("totalTables"))));
            table.addCell(cell("Available")); table.addCell(cell(String.valueOf(data.get("available"))));
            table.addCell(cell("Occupied")); table.addCell(cell(String.valueOf(data.get("occupied"))));
            table.addCell(cell("Reserved")); table.addCell(cell(String.valueOf(data.get("reserved"))));
            table.addCell(cell("Maintenance")); table.addCell(cell(String.valueOf(data.get("maintenance"))));
            table.addCell(new Cell().add(new Paragraph("Occupancy Rate").setBold()).setBorder(null));
            table.addCell(new Cell().add(new Paragraph(String.format("%.1f%%", data.get("occupancyRate"))).setBold().setFontColor(PRIMARY_COLOR)).setBorder(null));
            doc.add(table);

            addFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating table occupancy report PDF", e);
        }
    }

    public byte[] generateStaffPerformanceReport(List<Map<String, Object>> staff) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
            Document doc = new Document(pdfDoc);

            addHeader(doc, "Staff Performance Report");
            Table table = new Table(UnitValue.createPercentArray(new float[]{40, 30, 30})).useAllAvailableWidth();
            table.addHeaderCell(headerCell("Staff Member"));
            table.addHeaderCell(headerCell("Role"));
            table.addHeaderCell(headerCell("Orders Handled"));

            for (Map<String, Object> s : staff) {
                table.addCell(cell(String.valueOf(s.get("name"))));
                table.addCell(cell(String.valueOf(s.get("role"))));
                table.addCell(cell(String.valueOf(s.get("ordersHandled"))));
            }
            doc.add(table);

            addFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating staff performance report PDF", e);
        }
    }

    // --- Helper methods ---

    private void addHeader(Document doc, String title) {
        doc.add(new Paragraph(restaurantName).setFontSize(20).setBold().setFontColor(PRIMARY_COLOR).setTextAlignment(TextAlignment.CENTER));
        doc.add(new Paragraph(title).setFontSize(16).setTextAlignment(TextAlignment.CENTER).setFontColor(DARK_COLOR));
        doc.add(new Paragraph("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .setFontSize(10).setTextAlignment(TextAlignment.RIGHT).setFontColor(new DeviceRgb(128, 128, 128)));
        doc.add(new Paragraph("\n"));
    }

    private void addFooter(Document doc) {
        doc.add(new Paragraph("\n\n" + restaurantName + " — Confidential Report")
                .setTextAlignment(TextAlignment.CENTER).setFontSize(9).setFontColor(new DeviceRgb(160, 160, 160)));
    }

    private Cell headerCell(String text) {
        return new Cell().add(new Paragraph(text).setBold().setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(DARK_COLOR).setTextAlignment(TextAlignment.CENTER).setPadding(5);
    }

    private Cell cell(String text) {
        return new Cell().add(new Paragraph(text != null ? text : "")).setPadding(4).setBorder(null);
    }

    private Cell rightCell(String text) {
        return new Cell().add(new Paragraph(text)).setTextAlignment(TextAlignment.RIGHT).setBorder(null);
    }
}
