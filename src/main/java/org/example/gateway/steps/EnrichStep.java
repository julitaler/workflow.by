package org.example.gateway.steps;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import org.example.gateway.model.DocumentPackage;
import org.example.gateway.model.DocumentWrapperBuilder;
import org.example.gateway.model.ExtractedInvoice;
import org.example.gateway.model.InvoiceParser;
import org.example.gateway.model.PackageStatus;
import org.example.gateway.pipeline.PipelineStep;

import java.util.Map;
import java.util.logging.Logger;

/**
 * Шаг 3 (часть 1) — обогащение пакета и формирование JSON-обёртки для отправки.
 *
 * <p>Ключевая задача практики: собрать «обёртку» отправляемого документа, наполнив её как
 * данными из биллинга, так и информацией, извлечённой из самого документа. Для этого шаг:
 * <ol>
 *   <li>извлекает текст документа ({@link DocumentTextExtractor});</li>
 *   <li>парсит из него счёт-акт ({@link InvoiceParser}) — в т.ч. строки по ставке НДС и ОКЭД;</li>
 *   <li>собирает JSON-обёртку ({@link DocumentWrapperBuilder}) и сохраняет её в {@code payload}
 *       как тело будущего запроса к API (видно на дашборде и после отправки).</li>
 * </ol>
 */
public class EnrichStep implements PipelineStep {

    private static final Logger LOG = Logger.getLogger(EnrichStep.class.getName());
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final BillingSource billingSource;
    private final DocumentTextExtractor textExtractor;

    public EnrichStep(BillingSource billingSource, DocumentTextExtractor textExtractor) {
        this.billingSource = billingSource;
        this.textExtractor = textExtractor;
    }

    @Override
    public void process(DocumentPackage pkg) throws Exception {
        String text = textExtractor.extractText(pkg);
        ExtractedInvoice invoice = InvoiceParser.parse(text);
        if (invoice.getLines().isEmpty()) {
            LOG.warning(() -> "Не извлечено ни одной строки НДС/ОКЭД из " + pkg.getFileName());
        }

        Map<String, Object> billing = billingSource.lookup(pkg);
        Map<String, Object> wrapper = DocumentWrapperBuilder.build(pkg, invoice, billing);

        // Тело будущего запроса к API; сохраняем отдельно от ответа сервера (apiResponse).
        pkg.setPayload(GSON.toJson(wrapper));
        pkg.setStatus(PackageStatus.ENRICHED);
    }

    @Override
    public String name() {
        return "Обогащение биллингом";
    }

    @Override
    public PackageStatus errorStatus() {
        return PackageStatus.ENRICH_ERROR;
    }
}
