package org.example.gateway.steps;

import org.example.gateway.model.DocumentPackage;
import org.example.gateway.model.PackageStatus;
import org.example.gateway.pipeline.PipelineStep;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Шаг 2 — подписание документа ЭЦП.
 *
 * <p>Вне demo-режима вызывает установленную на сервере утилиту ЭЦП через {@link ProcessBuilder}
 * (шаблон команды из настройки {@code sign.command}, где {@code {in}} и {@code {out}} —
 * плейсхолдеры путей). В demo-режиме создаёт файл {@code <исходный>.sig} с отметкой о подписи.
 */
public class SignStep implements PipelineStep {

    private final boolean demoMode;
    private final String signCommandTemplate;

    public SignStep(boolean demoMode, String signCommandTemplate) {
        this.demoMode = demoMode;
        this.signCommandTemplate = signCommandTemplate;
    }

    @Override
    public void process(DocumentPackage pkg) throws Exception {
        Path source = Paths.get(pkg.getSourcePath());
        Path signed = Paths.get(pkg.getSourcePath() + ".sig");

        if (demoMode || signCommandTemplate == null || signCommandTemplate.isBlank()) {
            Files.writeString(signed, "DEMO-ЭЦП для " + pkg.getFileName());
        } else {
            runSignUtility(source, signed);
        }

        pkg.setSignedPath(signed.toString());
        pkg.setStatus(PackageStatus.SIGNED);
    }

    private void runSignUtility(Path source, Path signed) throws Exception {
        String cmd = signCommandTemplate
                .replace("{in}", source.toString())
                .replace("{out}", signed.toString());
        ProcessBuilder pb = new ProcessBuilder(cmd.split("\\s+"));
        pb.redirectErrorStream(true);
        Process process = pb.start();
        boolean finished = process.waitFor(60, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("Утилита ЭЦП не завершилась за отведённое время");
        }
        if (process.exitValue() != 0) {
            throw new IllegalStateException("Утилита ЭЦП вернула код " + process.exitValue());
        }
    }

    @Override
    public String name() {
        return "Подписание ЭЦП";
    }

    @Override
    public PackageStatus errorStatus() {
        return PackageStatus.SIGN_ERROR;
    }
}
