package org.example.gateway.model;

/**
 * Состояния прохождения документа через конвейер шлюза.
 *
 * <p>Нормальный путь: {@link #FETCHED} → {@link #SIGNED} → {@link #ENRICHED} → {@link #SENT}.
 * При сбое шага запись переводится в соответствующий {@code *_ERROR} статус.
 */
public enum PackageStatus {
    /** Файл забран с почтового ящика и зафиксирован в БД. */
    FETCHED,
    /** Документ подписан ЭЦП. */
    SIGNED,
    /** Пакет обогащён данными из биллинга. */
    ENRICHED,
    /** Пакет успешно отправлен по API на workflow.by. */
    SENT,

    /** Ошибка на шаге подписания ЭЦП. */
    SIGN_ERROR,
    /** Ошибка на шаге обогащения биллингом. */
    ENRICH_ERROR,
    /** Ошибка на шаге отправки по API. */
    SEND_ERROR;

    /** @return true, если статус является ошибочным. */
    public boolean isError() {
        return this == SIGN_ERROR || this == ENRICH_ERROR || this == SEND_ERROR;
    }
}
