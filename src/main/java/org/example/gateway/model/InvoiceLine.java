package org.example.gateway.model;

import java.math.BigDecimal;

/**
 * Одна извлекаемая строка счёта-акта — начисление по конкретной ставке НДС и коду ОКЭД.
 *
 * <p>В счёте-акте такие строки выглядят как:
 * {@code «по ставке НДС 20% код ОКЭД 63119  33,33  6,67  40,00»}. Документ может содержать
 * несколько подобных строк (по числу разных пар «ставка НДС / ОКЭД»), и все они попадают
 * в JSON-обёртку отправляемого пакета.
 *
 * @param vatRate     ставка НДС в процентах (например, {@code 20} или {@code 25})
 * @param oked        код экономической деятельности (ОКЭД), например {@code 63119} или {@code 61200_25}
 * @param amountNoVat стоимость услуг без налога, бел. руб.
 * @param vatAmount   сумма НДС, бел. руб.
 * @param totalAmount всего с налогом, бел. руб.
 */
public record InvoiceLine(
        int vatRate,
        String oked,
        BigDecimal amountNoVat,
        BigDecimal vatAmount,
        BigDecimal totalAmount) {
}
