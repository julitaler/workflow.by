package org.example.gateway.steps;

import org.example.gateway.model.DocumentPackage;

import java.util.Map;

/**
 * Источник данных биллинга для обогащения пакета (шаг 3).
 *
 * <p>Реализация {@link DemoBillingSource} возвращает фиктивные данные; в реальной системе
 * здесь был бы запрос к биллинговой БД/сервису по лицевому счёту и периоду.
 */
public interface BillingSource {

    /**
     * @param pkg пакет (используются {@code account} и {@code period})
     * @return поля биллинга для включения в отправляемый пакет
     */
    Map<String, Object> lookup(DocumentPackage pkg);
}
