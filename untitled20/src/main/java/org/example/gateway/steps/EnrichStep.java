package org.example.gateway.steps;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import org.example.gateway.model.DocumentPackage;
import org.example.gateway.model.PackageStatus;
import org.example.gateway.pipeline.PipelineStep;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Шаг 3 (часть 1) — обогащение пакета данными из биллинга.
 *
 * <p>Собирает итоговый JSON-пакет: метаданные документа + подпись ЭЦП + данные биллинга,
 * и сохраняет его в {@code apiResponse} как «тело запроса» для последующей отправки
 * шагом {@link ApiSendStep} (для наглядности на дашборде до фактической отправки).
 */
public class EnrichStep implements PipelineStep {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final BillingSource billingSource;

    public EnrichStep(BillingSource billingSource) {
        this.billingSource = billingSource;
    }

    @Override
    public void process(DocumentPackage pkg) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fileName", pkg.getFileName());
        payload.put("account", pkg.getAccount());
        payload.put("period", pkg.getPeriod());
        payload.put("signedFile", pkg.getSignedPath());
        payload.put("billing", billingSource.lookup(pkg));

        // Тело будущего запроса к API; ApiSendStep перезапишет apiResponse ответом сервера.
        pkg.setApiResponse(GSON.toJson(payload));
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
