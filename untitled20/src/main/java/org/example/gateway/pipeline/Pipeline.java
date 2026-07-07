package org.example.gateway.pipeline;

import org.example.gateway.db.StatusRepository;
import org.example.gateway.model.DocumentPackage;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Оркестратор конвейера: последовательно выполняет шаги над пакетом и фиксирует статус
 * (или ошибку) в {@link StatusRepository} после каждого шага.
 *
 * <p>При сбое шага пакет переводится в его {@code errorStatus} и дальнейшие шаги не
 * выполняются — документ остаётся в ошибочном состоянии и виден на дашборде.
 */
public class Pipeline {

    private static final Logger LOG = Logger.getLogger(Pipeline.class.getName());

    private final List<PipelineStep> steps;
    private final StatusRepository repository;

    public Pipeline(List<PipelineStep> steps, StatusRepository repository) {
        this.steps = steps;
        this.repository = repository;
    }

    /**
     * Прогоняет уже сохранённый пакет через все шаги конвейера.
     *
     * @param pkg пакет со статусом FETCHED (уже в БД)
     */
    public void run(DocumentPackage pkg) {
        for (PipelineStep step : steps) {
            try {
                step.process(pkg);
                repository.update(pkg);
                LOG.info(() -> "Шаг '" + step.name() + "' завершён для " + pkg.getFileName()
                        + " → " + pkg.getStatus());
            } catch (Exception e) {
                pkg.setStatus(step.errorStatus());
                pkg.setError(e.getMessage());
                repository.update(pkg);
                LOG.log(Level.WARNING,
                        "Шаг '" + step.name() + "' завершился ошибкой для " + pkg.getFileName(), e);
                return;
            }
        }
    }
}
