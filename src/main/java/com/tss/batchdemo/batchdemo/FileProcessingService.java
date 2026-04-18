package com.tss.batchdemo.batchdemo;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.io.*;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.util.List;
import org.springframework.jdbc.core.*;
import java.io.*;
import java.util.ArrayList;

@Service
public class FileProcessingService {

    private final JdbcTemplate jdbcTemplate;

    public FileProcessingService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Async("fileExecutor")
    public void processCsvAsynchronously(Path filePath) {
        String sql = "INSERT INTO transactions (tx_id, amount, sender_acc) VALUES (?, ?, ?)";
        List<String[]> batchBuffer = new ArrayList<>();
        int batchSize = 1000; // Larger batches are okay with JdbcTemplate

        try (BufferedReader br = new BufferedReader(new FileReader(filePath.toFile()))) {
            String line;
            br.readLine(); // Skip Header

            while ((line = br.readLine()) != null) {
                // Split the line into a raw string array
                String[] values = line.split(",");
                batchBuffer.add(values);

                if (batchBuffer.size() >= batchSize) {
                    performBatchInsert(sql, batchBuffer);
                    batchBuffer.clear();
                }
            }

            if (!batchBuffer.isEmpty()) {
                performBatchInsert(sql, batchBuffer);
            }

        } catch (IOException e) {
            System.err.println("Database ingestion failed: " + e.getMessage());
        }
    }

    private void performBatchInsert(String sql, List<String[]> data) {
        jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws java.sql.SQLException {
                String[] row = data.get(i);
                ps.setString(1, row[0]);                            // tx_id
                ps.setDouble(2, Double.parseDouble(row[1]));        // amount
                ps.setString(3, row[2]);                            // sender_acc
            }

            @Override
            public int getBatchSize() {
                return data.size();
            }
        });
    }
}
