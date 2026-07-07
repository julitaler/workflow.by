package org.example.gateway.model;

import java.time.Instant;

/**
 * Документ (пакет), проходящий через шлюз интеграции с workflow.by.
 *
 * <p>Соответствует одной записи таблицы {@code packages} в H2. Обрабатываемый файл —
 * биллинговый PDF оператора МТС с именем вида
 * {@code MTS_<лицевой счёт>_<период ГГГГММ>_<идентификатор>.pdf}.
 */
public class DocumentPackage {

    private long id;
    private String fileName;
    /** Лицевой счёт, извлечённый из имени файла. */
    private String account;
    /** Период (ГГГГММ), извлечённый из имени файла. */
    private String period;
    private PackageStatus status;
    /** Путь к скачанному исходному файлу. */
    private String sourcePath;
    /** Путь к файлу подписи ЭЦП. */
    private String signedPath;
    /** Сформированная JSON-обёртка отправляемого пакета (тело запроса к API). */
    private String payload;
    /** Ответ API workflow.by на отправку пакета. */
    private String apiResponse;
    /** Текст последней ошибки (если была). */
    private String error;
    private Instant fetchedAt;
    private Instant updatedAt;

    public DocumentPackage() {
    }

    public DocumentPackage(String fileName, String account, String period) {
        this.fileName = fileName;
        this.account = account;
        this.period = period;
        this.status = PackageStatus.FETCHED;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public PackageStatus getStatus() {
        return status;
    }

    public void setStatus(PackageStatus status) {
        this.status = status;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }

    public String getSignedPath() {
        return signedPath;
    }

    public void setSignedPath(String signedPath) {
        this.signedPath = signedPath;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public String getApiResponse() {
        return apiResponse;
    }

    public void setApiResponse(String apiResponse) {
        this.apiResponse = apiResponse;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }

    public void setFetchedAt(Instant fetchedAt) {
        this.fetchedAt = fetchedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "DocumentPackage{id=" + id + ", fileName='" + fileName + "', status=" + status + "}";
    }
}
