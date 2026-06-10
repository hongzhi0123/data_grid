package com.example.infinispan;

import com.example.infinispan.repository.CompanyRepository;
import com.example.model.CompanyRecord;
import com.example.model.backup.BackupManager;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

@Component
public class InfinispanBackupRestorer {

    private static final Logger log = LoggerFactory.getLogger(InfinispanBackupRestorer.class);

    private final CompanyRepository repository;
    private final Path backupPath;

    public InfinispanBackupRestorer(CompanyRepository repository,
                                    @Value("${backup.file.path}") Path backupPath) {
        this.repository = repository;
        this.backupPath = backupPath;
    }

    @PostConstruct
    public void restoreFromBackup() {
        if (repository.size() > 0) {
            log.info("Cache already contains {} records, skipping backup restore", repository.size());
            return;
        }
        if (!backupPath.toFile().exists()) {
            log.info("No backup file found at {}", backupPath);
            return;
        }
        log.info("Restoring {} records from backup {}", repository.size(), backupPath);
        List<CompanyRecord> records = BackupManager.load(backupPath);
        int restored = 0;
        for (CompanyRecord record : records) {
            repository.putIfAbsent(record);
            restored++;
        }
        log.info("Restored {} records from backup", restored);
    }
}
