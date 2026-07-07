package org.example.gateway.steps;

import org.example.gateway.model.DocumentPackage;

/**
 * Извлекает текстовое содержимое документа (счёта-акта) для последующего парсинга.
 *
 * <p>В demo-режиме используется {@link DemoDocumentTextExtractor} (встроенный обезличенный
 * образец), вне demo-режима — {@link PlainPdfTextExtractor} (текст из PDF).
 */
public interface DocumentTextExtractor {

    /**
     * @param pkg пакет (используется {@link DocumentPackage#getSourcePath()})
     * @return извлечённый текст документа; пустая строка, если извлечь не удалось
     */
    String extractText(DocumentPackage pkg) throws Exception;
}
