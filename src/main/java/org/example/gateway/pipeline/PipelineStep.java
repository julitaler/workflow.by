package org.example.gateway.pipeline;

import org.example.gateway.model.DocumentPackage;
import org.example.gateway.model.PackageStatus;

/**
 * Один шаг конвейера обработки документа.
 */
public interface PipelineStep {

    /**
     * Выполняет шаг над пакетом, изменяя его поля и устанавливая новый статус.
     *
     * @param pkg обрабатываемый пакет
     * @throws Exception при сбое шага (оркестратор переведёт пакет в статус ошибки)
     */
    void process(DocumentPackage pkg) throws Exception;

    /** @return краткое имя шага (для логов и дашборда). */
    String name();

    /** @return статус, в который переводится пакет при ошибке данного шага. */
    PackageStatus errorStatus();
}
