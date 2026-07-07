package org.example.gateway.steps;

/**
 * Файл, забранный с почтового ящика: исходное имя и путь, куда он скачан локально.
 */
public record FetchedFile(String fileName, String localPath) {
}
