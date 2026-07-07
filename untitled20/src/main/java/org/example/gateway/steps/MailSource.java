package org.example.gateway.steps;

import java.util.List;

/**
 * Источник входящих файлов (шаг 1 — «забрать файлы с электронного ящика»).
 *
 * <p>Реализации: {@link ImapMailSource} (реальный IMAP с пометкой на удаление) и
 * {@link DemoMailSource} (файлы из локального каталога для demo-режима).
 */
public interface MailSource {

    /**
     * Забирает новые файлы, скачивает их локально и (для IMAP) помечает письма на удаление.
     *
     * @return список забранных файлов
     * @throws Exception при ошибке доступа к ящику
     */
    List<FetchedFile> fetchNewFiles() throws Exception;
}
