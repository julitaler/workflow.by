package org.example.gateway.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Собирает JSON-обёртку отправляемого на workflow.by пакета.
 *
 * <p>Согласно заданию, обёртка наполняется как метаданными пакета/биллинга, так и данными,
 * извлечёнными из самого документа ({@link ExtractedInvoice}) — в частности строками начислений
 * по ставке НДС и коду ОКЭД. Возвращается {@link Map} с предсказуемым порядком ключей, который
 * сериализуется в JSON вызывающим кодом (Gson).
 */
public final class DocumentWrapperBuilder {

    private DocumentWrapperBuilder() {
    }

    /**
     * @param pkg     обрабатываемый пакет (имя файла, счёт, период, путь к подписи)
     * @param invoice данные, извлечённые из документа (может быть {@code null})
     * @param billing поля из биллинга (может быть {@code null})
     * @return карту-обёртку для сериализации в JSON
     */
    public static Map<String, Object> build(
            DocumentPackage pkg, ExtractedInvoice invoice, Map<String, Object> billing) {

        Map<String, Object> wrapper = new LinkedHashMap<>();

        Map<String, Object> document = new LinkedHashMap<>();
        document.put("fileName", pkg.getFileName());
        document.put("account", pkg.getAccount());
        document.put("period", pkg.getPeriod());
        document.put("signedFile", pkg.getSignedPath());
        wrapper.put("document", document);

        if (invoice != null) {
            wrapper.put("invoice", invoiceMap(invoice));
        }
        if (billing != null) {
            wrapper.put("billing", billing);
        }
        return wrapper;
    }

    private static Map<String, Object> invoiceMap(ExtractedInvoice invoice) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("number", invoice.getInvoiceNumber());
        map.put("date", invoice.getInvoiceDate());
        map.put("periodFrom", invoice.getPeriodFrom());
        map.put("periodTo", invoice.getPeriodTo());
        map.put("clientName", invoice.getClientName());
        map.put("clientUnp", invoice.getClientUnp());
        map.put("account", invoice.getAccount());
        map.put("contractNumber", invoice.getContractNumber());
        map.put("contractDate", invoice.getContractDate());
        map.put("totalNoVat", invoice.getTotalNoVat());
        map.put("totalVat", invoice.getTotalVat());
        map.put("totalWithVat", invoice.getTotalWithVat());

        List<Map<String, Object>> lines = new ArrayList<>();
        for (InvoiceLine line : invoice.getLines()) {
            Map<String, Object> l = new LinkedHashMap<>();
            l.put("vatRate", line.vatRate());
            l.put("oked", line.oked());
            l.put("amountNoVat", line.amountNoVat());
            l.put("vatAmount", line.vatAmount());
            l.put("totalAmount", line.totalAmount());
            lines.add(l);
        }
        map.put("lines", lines);
        return map;
    }
}
