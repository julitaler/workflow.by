package org.example.gateway;

import org.example.gateway.config.AppConfig;
import org.example.gateway.db.Database;
import org.example.gateway.db.StatusRepository;
import org.example.gateway.model.DocumentPackage;
import org.example.gateway.model.FileNameParser;
import org.example.gateway.pipeline.Pipeline;
import org.example.gateway.pipeline.PipelineStep;
import org.example.gateway.steps.ApiSendStep;
import org.example.gateway.steps.BillingSource;
import org.example.gateway.steps.DemoBillingSource;
import org.example.gateway.steps.DemoDocumentTextExtractor;
import org.example.gateway.steps.DemoMailSource;
import org.example.gateway.steps.DocumentTextExtractor;
import org.example.gateway.steps.EnrichStep;
import org.example.gateway.steps.FetchedFile;
import org.example.gateway.steps.ImapMailSource;
import org.example.gateway.steps.MailSource;
import org.example.gateway.steps.PlainPdfTextExtractor;
import org.example.gateway.steps.SignStep;
import org.example.gateway.web.DashboardServer;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Точка входа шлюза интеграции с порталом документооборота workflow.by.
 *
 * <p>Инициализирует БД, запускает дашборд статусов и планировщик, который периодически:
 * <ol>
 *   <li>забирает новые файлы с ящика (шаг 1) и фиксирует их в БД;</li>
 *   <li>прогоняет каждый новый пакет через конвейер: подпись ЭЦП (шаг 2),
 *       обогащение биллингом и отправка по API (шаг 3).</li>
 * </ol>
 */
public class GatewayApp {

    private static final Logger LOG = Logger.getLogger(GatewayApp.class.getName());

    public static void main(String[] args) throws Exception {
        AppConfig config = new AppConfig();
        LOG.info("Запуск шлюза workflow.by (demo.mode=" + config.isDemoMode() + ")");

        Database database = new Database(config.dbUrl(), config.dbUser(), config.dbPassword());
        database.init();
        StatusRepository repository = new StatusRepository(database);

        // Источники и шаги конвейера (demo- или реальные реализации).
        MailSource mailSource = config.isDemoMode()
                ? new DemoMailSource(config.demoInboxDir(), config.downloadDir())
                : new ImapMailSource(config);
        BillingSource billingSource = new DemoBillingSource();
        DocumentTextExtractor textExtractor = config.isDemoMode()
                ? new DemoDocumentTextExtractor()
                : new PlainPdfTextExtractor();

        List<PipelineStep> steps = List.of(
                new SignStep(config.isDemoMode(), config.signCommand()),
                new EnrichStep(billingSource, textExtractor),
                new ApiSendStep(config.isDemoMode(), config.apiUrl(), config.apiToken()));
        Pipeline pipeline = new Pipeline(steps, repository);

        // Дашборд.
        DashboardServer dashboard = new DashboardServer(config.dashboardPort(), repository);
        dashboard.start();
        LOG.info("Дашборд доступен на http://localhost:" + config.dashboardPort() + "/");

        // Планировщик опроса ящика.
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "gateway-poller");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(
                () -> poll(mailSource, repository, pipeline),
                0, config.pollIntervalSeconds(), TimeUnit.SECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOG.info("Остановка шлюза...");
            scheduler.shutdownNow();
            dashboard.stop();
        }));

        // Держим главный поток живым.
        Thread.currentThread().join();
    }

    /** Один цикл опроса: забрать файлы и прогнать новые пакеты через конвейер. */
    private static void poll(MailSource mailSource, StatusRepository repository, Pipeline pipeline) {
        try {
            List<FetchedFile> files = mailSource.fetchNewFiles();
            for (FetchedFile file : files) {
                if (repository.existsByFileName(file.fileName())) {
                    continue; // защита от повторной обработки
                }
                DocumentPackage pkg = FileNameParser.parse(file.fileName());
                pkg.setSourcePath(file.localPath());
                repository.insert(pkg); // статус FETCHED зафиксирован
                LOG.info("Забран файл: " + file.fileName());
                pipeline.run(pkg);
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Ошибка цикла опроса", e);
        }
    }
}
