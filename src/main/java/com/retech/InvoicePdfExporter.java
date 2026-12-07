package com.retech;

import com.retech.Model.Invoice;
import com.retech.Model.Payment;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class InvoicePdfExporter {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final NumberFormat CURRENCY_FORMAT =
            NumberFormat.getNumberInstance(Locale.US);

    public void exportInvoice(
            Invoice invoice,
            Payment payment,
            File outputFile
    ) throws DocumentException, IOException {

        if (invoice == null) {
            throw new IllegalArgumentException(
                    "Invoice information is required.");
        }

        if (outputFile == null) {
            throw new IllegalArgumentException(
                    "Please select a PDF destination.");
        }

        Document document = new Document();

        try {
            PdfWriter.getInstance(
                    document,
                    new FileOutputStream(outputFile)
            );

            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    20
            );

            Font headingFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    13
            );

            Font normalFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    11
            );

            Paragraph title = new Paragraph(
                    "ReTech - Repair & Service Center",
                    titleFont
            );

            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "INVOICE",
                    headingFont
            );

            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(20);
            document.add(subtitle);

            document.add(new Paragraph(
                    "Invoice Code: " + safeText(invoice.getInvoiceCode()),
                    normalFont
            ));

            document.add(new Paragraph(
                    "Invoice ID: " + invoice.getInvoiceId(),
                    normalFont
            ));

            document.add(new Paragraph(
                    "Repair ID: " + invoice.getRepairId(),
                    normalFont
            ));

            String invoiceDate = invoice.getInvoiceDate() == null
                    ? "N/A"
                    : invoice.getInvoiceDate().format(DATE_FORMAT);

            document.add(new Paragraph(
                    "Invoice Date: " + invoiceDate,
                    normalFont
            ));

            document.add(new Paragraph(" "));

            PdfPTable invoiceTable = new PdfPTable(2);
            invoiceTable.setWidthPercentage(100);
            invoiceTable.setWidths(new float[]{3, 2});

            addHeaderCell(invoiceTable, "Description");
            addHeaderCell(invoiceTable, "Amount (LKR)");

            addDataCell(invoiceTable, "Parts Total");
            addDataCell(invoiceTable,
                    formatAmount(invoice.getPartsTotal()));

            addDataCell(invoiceTable, "Service Charge");
            addDataCell(invoiceTable,
                    formatAmount(invoice.getServiceCharge()));

            addDataCell(invoiceTable, "Grand Total");
            addDataCell(invoiceTable,
                    formatAmount(invoice.getGrandTotal()));

            document.add(invoiceTable);

            document.add(new Paragraph(" "));
            document.add(new Paragraph(
                    "Payment Information",
                    headingFont
            ));

            if (payment == null) {

                document.add(new Paragraph(
                        "Payment has not been recorded.",
                        normalFont
                ));

            } else {

                document.add(new Paragraph(
                        "Payment ID: " + payment.getPaymentId(),
                        normalFont
                ));

                document.add(new Paragraph(
                        "Payment Method: "
                                + safeText(payment.getPaymentMethod()),
                        normalFont
                ));

                document.add(new Paragraph(
                        "Amount Paid: LKR "
                                + formatAmount(payment.getAmountPaid()),
                        normalFont
                ));

                document.add(new Paragraph(
                        "Change: LKR "
                                + formatAmount(payment.getChangeAmount()),
                        normalFont
                ));

                String paymentDate = payment.getPaymentDate() == null
                        ? "N/A"
                        : payment.getPaymentDate().format(DATE_FORMAT);

                document.add(new Paragraph(
                        "Payment Date: " + paymentDate,
                        normalFont
                ));
            }

            document.add(new Paragraph(" "));
            Paragraph footer = new Paragraph(
                    "Thank you for choosing ReTech!",
                    normalFont
            );

            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private void addHeaderCell(
            PdfPTable table,
            String value
    ) {
        PdfPCell cell = new PdfPCell(new Phrase(value));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(8);
        table.addCell(cell);
    }

    private void addDataCell(
            PdfPTable table,
            String value
    ) {
        PdfPCell cell = new PdfPCell(new Phrase(value));
        cell.setPadding(8);
        table.addCell(cell);
    }

    private String formatAmount(BigDecimal amount) {
        CURRENCY_FORMAT.setMinimumFractionDigits(2);
        CURRENCY_FORMAT.setMaximumFractionDigits(2);

        return CURRENCY_FORMAT.format(
                amount == null ? BigDecimal.ZERO : amount
        );
    }

    private String safeText(String value) {
        return value == null || value.isBlank()
                ? "N/A"
                : value;
    }
}