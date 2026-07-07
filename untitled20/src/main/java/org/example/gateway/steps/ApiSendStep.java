package org.example.gateway.steps;

import org.example.gateway.model.DocumentPackage;
import org.example.gateway.model.PackageStatus;
import org.example.gateway.pipeline.PipelineStep;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Шаг 3 (часть 2) — отправка обогащённого пакета по API на workflow.by.
 *
 * <p>Тело запроса берётся из {@code apiResponse} (JSON, сформированный {@link EnrichStep}).
 * Вне demo-режима выполняется реальный POST через {@link HttpClient} с заголовком авторизации;
 * в demo-режиме отправка имитируется (ответ «200 OK»). В обоих случаях в {@code apiResponse}
 * записывается ответ сервера.
 */
public class ApiSendStep implements PipelineStep {

    private final boolean demoMode;
    private final String apiUrl;
    private final String apiToken;
    private final HttpClient httpClient;

    public ApiSendStep(boolean demoMode, String apiUrl, String apiToken) {
        this.demoMode = demoMode;
        this.apiUrl = apiUrl;
        this.apiToken = apiToken;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public void process(DocumentPackage pkg) throws Exception {
        String requestBody = pkg.getApiResponse() != null ? pkg.getApiResponse() : "{}";

        if (demoMode) {
            pkg.setApiResponse("DEMO: 200 OK, пакет принят workflow.by (" + pkg.getFileName() + ")");
            pkg.setStatus(PackageStatus.SENT);
            return;
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody));
        if (apiToken != null && !apiToken.isBlank()) {
            builder.header("Authorization", "Bearer " + apiToken);
        }

        HttpResponse<String> response =
                httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        pkg.setApiResponse("HTTP " + response.statusCode() + ": " + response.body());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("API workflow.by вернул код " + response.statusCode());
        }
        pkg.setStatus(PackageStatus.SENT);
    }

    @Override
    public String name() {
        return "Отправка по API";
    }

    @Override
    public PackageStatus errorStatus() {
        return PackageStatus.SEND_ERROR;
    }
}
