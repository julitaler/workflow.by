package org.example.gateway.steps;

import jakarta.mail.BodyPart;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;

import org.example.gateway.config.AppConfig;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Реальная реализация {@link MailSource} через IMAP (jakarta.mail).
 *
 * <p>Скачивает PDF-вложения из входящих писем в {@code downloadDir} и помечает письма
 * флагом {@link Flags.Flag#DELETED} (пометка на удаление, как требует задание).
 * Используется вне demo-режима.
 */
public class ImapMailSource implements MailSource {

    private final AppConfig config;
    private final Path downloadDir;

    public ImapMailSource(AppConfig config) {
        this.config = config;
        this.downloadDir = Paths.get(config.downloadDir());
    }

    @Override
    public List<FetchedFile> fetchNewFiles() throws Exception {
        List<FetchedFile> fetched = new ArrayList<>();
        Files.createDirectories(downloadDir);

        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", config.imapHost());
        props.put("mail.imaps.port", String.valueOf(config.imapPort()));
        props.put("mail.imaps.ssl.enable", "true");

        Session session = Session.getInstance(props);
        Store store = session.getStore("imaps");
        store.connect(config.imapHost(), config.imapUser(), config.imapPassword());
        Folder folder = store.getFolder(config.imapFolder());
        try {
            folder.open(Folder.READ_WRITE);
            for (Message message : folder.getMessages()) {
                fetchAttachments(message, fetched);
                // Пометка письма на удаление (expunge при закрытии).
                message.setFlag(Flags.Flag.DELETED, true);
            }
        } finally {
            folder.close(true); // expunge = true — удалить помеченные письма
            store.close();
        }
        return fetched;
    }

    private void fetchAttachments(Message message, List<FetchedFile> fetched) throws Exception {
        Object content = message.getContent();
        if (!(content instanceof Multipart multipart)) {
            return;
        }
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            String fileName = part.getFileName();
            if (Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition()) && fileName != null
                    && fileName.toLowerCase().endsWith(".pdf")) {
                Path dest = downloadDir.resolve(fileName);
                try (InputStream in = part.getInputStream()) {
                    Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
                }
                fetched.add(new FetchedFile(fileName, dest.toString()));
            }
        }
    }
}
