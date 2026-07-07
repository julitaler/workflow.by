package org.example.gateway.steps;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo-реализация {@link MailSource}: имитирует почтовый ящик локальным каталогом.
 *
 * <p>Забирает файлы из {@code demoInboxDir}, копирует их в {@code downloadDir} и удаляет
 * оригинал из inbox — так воспроизводится IMAP-логика «скачать и пометить на удаление».
 */
public class DemoMailSource implements MailSource {

    private final Path inboxDir;
    private final Path downloadDir;

    public DemoMailSource(String inboxDir, String downloadDir) {
        this.inboxDir = Paths.get(inboxDir);
        this.downloadDir = Paths.get(downloadDir);
    }

    @Override
    public List<FetchedFile> fetchNewFiles() throws IOException {
        List<FetchedFile> fetched = new ArrayList<>();
        if (!Files.isDirectory(inboxDir)) {
            return fetched;
        }
        Files.createDirectories(downloadDir);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(inboxDir, "*.pdf")) {
            for (Path src : stream) {
                String fileName = src.getFileName().toString();
                Path dest = downloadDir.resolve(fileName);
                Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
                // Имитация пометки письма на удаление: убираем файл из inbox.
                Files.delete(src);
                fetched.add(new FetchedFile(fileName, dest.toString()));
            }
        }
        return fetched;
    }
}
