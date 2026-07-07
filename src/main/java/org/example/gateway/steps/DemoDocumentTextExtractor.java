package org.example.gateway.steps;

import org.example.gateway.model.DocumentPackage;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Demo-реализация {@link DocumentTextExtractor}: возвращает встроенный обезличенный образец
 * счёта-акта ({@code samples/sample-invoice.txt} из classpath).
 *
 * <p>Так парсинг документа можно продемонстрировать без реального PDF: образец соответствует
 * приложенному к заданию счёту-акту и содержит две строки начислений с разными ставками НДС
 * и кодами ОКЭД.
 */
public class DemoDocumentTextExtractor implements DocumentTextExtractor {

    private static final String SAMPLE_RESOURCE = "samples/sample-invoice.txt";

    @Override
    public String extractText(DocumentPackage pkg) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(SAMPLE_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Не найден образец счёта-акта: " + SAMPLE_RESOURCE);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
