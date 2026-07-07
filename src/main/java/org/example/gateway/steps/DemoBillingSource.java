package org.example.gateway.steps;

import org.example.gateway.model.DocumentPackage;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Demo-реализация {@link BillingSource}: формирует правдоподобные биллинговые поля на основе
 * лицевого счёта и периода из имени файла.
 */
public class DemoBillingSource implements BillingSource {

    @Override
    public Map<String, Object> lookup(DocumentPackage pkg) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("provider", "МТС");
        data.put("account", pkg.getAccount() != null ? pkg.getAccount() : "unknown");
        data.put("period", pkg.getPeriod() != null ? pkg.getPeriod() : "unknown");
        // Фиктивные суммы биллинга (в реальной системе — из биллинговой БД).
        data.put("amount", 1234.56);
        data.put("currency", "BYN");
        data.put("services", new String[]{"Мобильная связь", "Интернет"});
        return data;
    }
}
