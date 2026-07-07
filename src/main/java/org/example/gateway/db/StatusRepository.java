package org.example.gateway.db;

import org.example.gateway.model.DocumentPackage;
import org.example.gateway.model.PackageStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Доступ к таблице {@code packages}: фиксация статусов на каждом шаге конвейера и выборка
 * для дашборда.
 */
public class StatusRepository {

    private final Database database;

    public StatusRepository(Database database) {
        this.database = database;
    }

    /**
     * Вставляет новую запись (шаг «файл забран»). Проставляет id и временные метки.
     *
     * @return тот же объект с заполненным {@code id}
     */
    public DocumentPackage insert(DocumentPackage pkg) {
        Instant now = Instant.now();
        pkg.setFetchedAt(now);
        pkg.setUpdatedAt(now);
        String sql = """
                INSERT INTO packages
                    (file_name, account, period, status, source_path, fetched_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, pkg.getFileName());
            ps.setString(2, pkg.getAccount());
            ps.setString(3, pkg.getPeriod());
            ps.setString(4, pkg.getStatus().name());
            ps.setString(5, pkg.getSourcePath());
            ps.setTimestamp(6, Timestamp.from(now));
            ps.setTimestamp(7, Timestamp.from(now));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    pkg.setId(keys.getLong(1));
                }
            }
            return pkg;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось вставить запись пакета", e);
        }
    }

    /** Обновляет статус и связанные поля пакета после выполнения шага. */
    public void update(DocumentPackage pkg) {
        pkg.setUpdatedAt(Instant.now());
        String sql = """
                UPDATE packages SET
                    status = ?, signed_path = ?, payload = ?, api_response = ?, error = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, pkg.getStatus().name());
            ps.setString(2, pkg.getSignedPath());
            ps.setString(3, pkg.getPayload());
            ps.setString(4, pkg.getApiResponse());
            ps.setString(5, pkg.getError());
            ps.setTimestamp(6, Timestamp.from(pkg.getUpdatedAt()));
            ps.setLong(7, pkg.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось обновить запись пакета", e);
        }
    }

    /** @return все пакеты, новейшие сверху (для дашборда). */
    public List<DocumentPackage> findAll() {
        String sql = "SELECT * FROM packages ORDER BY id DESC";
        List<DocumentPackage> result = new ArrayList<>();
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось выбрать пакеты", e);
        }
    }

    /** @return true, если пакет с таким именем файла уже есть (защита от повторной загрузки). */
    public boolean existsByFileName(String fileName) {
        String sql = "SELECT 1 FROM packages WHERE file_name = ? LIMIT 1";
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fileName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось проверить наличие пакета", e);
        }
    }

    private DocumentPackage map(ResultSet rs) throws SQLException {
        DocumentPackage p = new DocumentPackage();
        p.setId(rs.getLong("id"));
        p.setFileName(rs.getString("file_name"));
        p.setAccount(rs.getString("account"));
        p.setPeriod(rs.getString("period"));
        p.setStatus(PackageStatus.valueOf(rs.getString("status")));
        p.setSourcePath(rs.getString("source_path"));
        p.setSignedPath(rs.getString("signed_path"));
        p.setPayload(rs.getString("payload"));
        p.setApiResponse(rs.getString("api_response"));
        p.setError(rs.getString("error"));
        Timestamp fetched = rs.getTimestamp("fetched_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        if (fetched != null) {
            p.setFetchedAt(fetched.toInstant());
        }
        if (updated != null) {
            p.setUpdatedAt(updated.toInstant());
        }
        return p;
    }
}
