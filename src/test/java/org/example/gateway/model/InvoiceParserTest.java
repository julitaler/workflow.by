package org.example.gateway.model;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class InvoiceParserTest {

    private static String sampleText() throws Exception {
        try (InputStream in = InvoiceParserTest.class.getClassLoader()
                .getResourceAsStream("samples/sample-invoice.txt")) {
            assertNotNull(in, "образец счёта-акта должен быть в ресурсах");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void extractsTwoLinesWithDifferentVatAndOked() throws Exception {
        ExtractedInvoice invoice = InvoiceParser.parse(sampleText());

        List<InvoiceLine> lines = invoice.getLines();
        assertEquals(2, lines.size(), "должны извлекаться ровно две строки (разный НДС и ОКЭД)");

        InvoiceLine first = lines.get(0);
        assertEquals(20, first.vatRate());
        assertEquals("63119", first.oked());
        assertEquals(new BigDecimal("33.33"), first.amountNoVat());
        assertEquals(new BigDecimal("6.67"), first.vatAmount());
        assertEquals(new BigDecimal("40.00"), first.totalAmount());

        InvoiceLine second = lines.get(1);
        assertEquals(25, second.vatRate());
        assertEquals("61200_25", second.oked());
        assertEquals(new BigDecimal("52.43"), second.amountNoVat());
        assertEquals(new BigDecimal("13.11"), second.vatAmount());
        assertEquals(new BigDecimal("65.54"), second.totalAmount());
    }

    @Test
    void extractsHeaderFields() throws Exception {
        ExtractedInvoice invoice = InvoiceParser.parse(sampleText());

        assertEquals("9280503800", invoice.getInvoiceNumber());
        assertEquals("31.03.2026", invoice.getInvoiceDate());
        assertEquals("01.03.2026", invoice.getPeriodFrom());
        assertEquals("31.03.2026", invoice.getPeriodTo());
        assertEquals("207321470798", invoice.getAccount());
        assertEquals("107321797853", invoice.getContractNumber());
        assertEquals(new BigDecimal("105.54"), invoice.getTotalWithVat());
    }

    @Test
    void handlesEmptyTextGracefully() {
        ExtractedInvoice invoice = InvoiceParser.parse("");
        assertEquals(0, invoice.getLines().size());
    }
}
