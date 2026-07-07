package org.example.gateway.model;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Разбор имени файла биллингового документа МТС.
 *
 * <p>Ожидаемый шаблон: {@code MTS_<лицевой счёт>_<период ГГГГММ>_<идентификатор>.pdf},
 * например {@code MTS_207321470798_202603_9280503800.pdf} (период {@code 202603} = март 2026).
 *
 * <p>Если имя не соответствует шаблону, парсер не падает, а возвращает {@link DocumentPackage}
 * с пустыми полями {@code account}/{@code period} — такой документ всё равно пройдёт конвейер
 * и будет виден на дашборде.
 */
public final class FileNameParser {

    private static final Pattern MTS_PATTERN =
            Pattern.compile("^MTS_(\\d+)_(\\d{6})_(\\d+)\\.pdf$", Pattern.CASE_INSENSITIVE);

    private FileNameParser() {
    }

    /**
     * Создаёт {@link DocumentPackage} из имени файла, извлекая лицевой счёт и период.
     *
     * @param fileName имя файла (без пути)
     * @return запись со статусом {@link PackageStatus#FETCHED}
     */
    public static DocumentPackage parse(String fileName) {
        Matcher m = MTS_PATTERN.matcher(fileName);
        if (m.matches()) {
            return new DocumentPackage(fileName, m.group(1), m.group(2));
        }
        // Имя вне шаблона — оставляем метаданные пустыми, но документ принимаем.
        return new DocumentPackage(fileName, null, null);
    }
}
