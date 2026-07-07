package org.example.gateway.steps;

import org.example.gateway.model.DocumentPackage;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

/**
 * Извлечение текста из PDF без внешних зависимостей.
 *
 * <p>Разбирает содержимое {@code stream ... endstream}: пытается распаковать поток как
 * {@code FlateDecode} (zlib), а затем достаёт литеральные строки из операторов показа текста
 * {@code Tj}/{@code TJ} (строки в круглых скобках, escape-последовательности PDF).
 *
 * <p>Реализация рассчитана на простые «текстовые» PDF счетов-актов. Для сложных документов
 * (шрифты со своей кодировкой, сжатые объектные потоки) корректнее подключить полноценную
 * библиотеку (Apache PDFBox); здесь намеренно обходимся стандартной библиотекой JDK, как и
 * остальной шлюз. При неудаче возвращается пустая строка — конвейер обработает это как
 * отсутствие извлечённых данных.
 */
public class PlainPdfTextExtractor implements DocumentTextExtractor {

    private static final Pattern STREAM =
            Pattern.compile("stream\\r?\\n(.*?)\\r?\\nendstream", Pattern.DOTALL);
    /** Литерал текста в скобках перед оператором Tj/TJ или внутри массива TJ. */
    private static final Pattern TEXT_LITERAL = Pattern.compile("\\((?:[^()\\\\]|\\\\.)*\\)");

    @Override
    public String extractText(DocumentPackage pkg) throws Exception {
        if (pkg.getSourcePath() == null) {
            return "";
        }
        Path path = Paths.get(pkg.getSourcePath());
        if (!Files.isRegularFile(path)) {
            return "";
        }
        byte[] bytes = Files.readAllBytes(path);
        String latin1 = new String(bytes, StandardCharsets.ISO_8859_1);

        StringBuilder text = new StringBuilder();
        Matcher streams = STREAM.matcher(latin1);
        while (streams.find()) {
            byte[] raw = streams.group(1).getBytes(StandardCharsets.ISO_8859_1);
            String content = inflateOrRaw(raw);
            appendLiterals(content, text);
        }
        return text.toString().trim();
    }

    /** Пытается распаковать zlib-поток; если это не сжатые данные — возвращает как есть. */
    private static String inflateOrRaw(byte[] raw) {
        try {
            Inflater inflater = new Inflater();
            inflater.setInput(raw);
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(64, raw.length * 3));
            byte[] buf = new byte[4096];
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0) {
                    break;
                }
                out.write(buf, 0, n);
            }
            inflater.end();
            if (out.size() > 0) {
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
            // Не FlateDecode — используем поток как есть.
        }
        return new String(raw, StandardCharsets.UTF_8);
    }

    /** Достаёт литералы текста из операторов Tj/TJ и склеивает их с пробелами. */
    private static void appendLiterals(String content, StringBuilder out) {
        Matcher m = TEXT_LITERAL.matcher(content);
        while (m.find()) {
            String literal = m.group();
            out.append(unescape(literal.substring(1, literal.length() - 1))).append(' ');
        }
    }

    /** Раскрывает PDF-escape-последовательности внутри строкового литерала. */
    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case '(', ')', '\\' -> sb.append(next);
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
