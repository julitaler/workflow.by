package org.example.gateway.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Извлекает из текста счёта-акта данные для JSON-обёртки отправляемого пакета.
 *
 * <p>Главная задача практики — вытащить строки начислений по ставке НДС и коду ОКЭД. В документе
 * они выглядят как:
 * <pre>
 *   по  ставке  НДС 20% код ОКЭД 63119  33,33 20%  6,67  40,00
 *   по  ставке  НДС 25% код ОКЭД 61200_25  52,43 25%  13,11  65,54
 * </pre>
 * Строк может быть несколько (по числу разных пар «ставка / ОКЭД») — извлекаются все.
 * Дополнительно парсятся поля «шапки» (номер, дата, период, клиент, УНП, договор, итоги).
 *
 * <p>Парсер устойчив к отсутствию отдельных полей: чего нет в тексте — остаётся {@code null}.
 */
public final class InvoiceParser {

    /**
     * Строка «по ставке НДС X% код ОКЭД Y  <без налога>  X%  <НДС>  <всего>».
     * Число может содержать пробелы-разделители тысяч; разделитель дробной части — запятая.
     */
    private static final Pattern LINE = Pattern.compile(
            "по\\s+ставке\\s+НДС\\s+(\\d+)\\s*%\\s+код\\s+ОКЭД\\s+(\\S+?)\\s+"
                    + "(\\d[\\d ]*,\\d+)\\s+\\d+\\s*%\\s+(\\d[\\d ]*,\\d+)\\s+(\\d[\\d ]*,\\d+)");

    private static final Pattern NUMBER = Pattern.compile("№\\s*(\\S+)\\s+от\\s+(\\d{2}\\.\\d{2}\\.\\d{4})");
    private static final Pattern PERIOD = Pattern.compile(
            "расчетный период:\\s*(\\d{2}\\.\\d{2}\\.\\d{4})\\s*-\\s*(\\d{2}\\.\\d{2}\\.\\d{4})");
    private static final Pattern CLIENT = Pattern.compile("Клиент:\\s*(.+?),\\s*(\\d{6,})");
    private static final Pattern CONTRACT =
            Pattern.compile("Договор\\s+№:\\s*(\\S+)\\s+от\\s+(\\d{2}\\.\\d{2}\\.\\d{4})");
    private static final Pattern TOTAL = Pattern.compile(
            "Итого начислено с учетом округления:\\s*(\\d[\\d ]*,\\d+)\\s+(\\d[\\d ]*,\\d+)\\s+(\\d[\\d ]*,\\d+)");

    private InvoiceParser() {
    }

    /**
     * Разбирает текст документа в {@link ExtractedInvoice}.
     *
     * @param text текст счёта-акта (из PDF или demo-источника)
     * @return извлечённые данные; строки начислений — в {@link ExtractedInvoice#getLines()}
     */
    public static ExtractedInvoice parse(String text) {
        ExtractedInvoice invoice = new ExtractedInvoice();
        if (text == null || text.isBlank()) {
            return invoice;
        }

        Matcher m = NUMBER.matcher(text);
        if (m.find()) {
            invoice.setInvoiceNumber(m.group(1));
            invoice.setInvoiceDate(m.group(2));
        }
        m = PERIOD.matcher(text);
        if (m.find()) {
            invoice.setPeriodFrom(m.group(1));
            invoice.setPeriodTo(m.group(2));
        }
        m = CLIENT.matcher(text);
        if (m.find()) {
            invoice.setClientName(m.group(1).trim());
            invoice.setAccount(m.group(2));
        }
        m = CONTRACT.matcher(text);
        if (m.find()) {
            invoice.setContractNumber(m.group(1));
            invoice.setContractDate(m.group(2));
        }
        m = TOTAL.matcher(text);
        if (m.find()) {
            invoice.setTotalNoVat(money(m.group(1)));
            invoice.setTotalVat(money(m.group(2)));
            invoice.setTotalWithVat(money(m.group(3)));
        }
        // УНП клиента — первый УНП после блока реквизитов клиента (после «АЛЬФА-БАНК» и т.п.).
        Matcher unp = Pattern.compile("УНП\\s+(\\d+)").matcher(text);
        String lastUnp = null;
        while (unp.find()) {
            lastUnp = unp.group(1); // УНП клиента идёт в его банковских реквизитах, после УНП оператора
        }
        invoice.setClientUnp(lastUnp);

        extractLines(text).forEach(invoice::addLine);
        return invoice;
    }

    /**
     * Извлекает строки «по ставке НДС … код ОКЭД …», объединяя дубликаты по паре
     * «ставка / ОКЭД». Документ содержит и точный блок (4 знака), и округлённый (2 знака) —
     * оставляем последнее вхождение, т.е. округлённые суммы.
     */
    private static Iterable<InvoiceLine> extractLines(String text) {
        Map<String, InvoiceLine> byKey = new LinkedHashMap<>();
        Matcher m = LINE.matcher(text);
        while (m.find()) {
            int rate = Integer.parseInt(m.group(1));
            String oked = m.group(2);
            InvoiceLine line = new InvoiceLine(
                    rate, oked, money(m.group(3)), money(m.group(4)), money(m.group(5)));
            byKey.put(rate + "|" + oked, line); // перезапись → остаётся округлённое значение
        }
        return byKey.values();
    }

    /** Преобразует денежную строку («52 432,43» / «52,43») в {@link BigDecimal}. */
    private static BigDecimal money(String raw) {
        String normalized = raw.replace(" ", "").replace(',', '.');
        return new BigDecimal(normalized);
    }
}
