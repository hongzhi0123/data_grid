package com.example.infinispan.loader;

import com.example.model.CompanyRecord;
import com.example.model.backup.BackupManager;
import org.infinispan.Cache;
import org.infinispan.manager.EmbeddedCacheManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

import java.nio.file.Path;
import java.util.List;

@SpringBootApplication
public class InfinispanLoaderApplication implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InfinispanLoaderApplication.class);

    private final EmbeddedCacheManager cacheManager;
    private final DataDownloader dataDownloader;
    private final ApplicationContext applicationContext;
    private final Path backupPath;

    public InfinispanLoaderApplication(EmbeddedCacheManager cacheManager,
                                       DataDownloader dataDownloader,
                                       ApplicationContext applicationContext,
                                       @Value("${backup.file.path}") Path backupPath) {
        this.cacheManager = cacheManager;
        this.dataDownloader = dataDownloader;
        this.applicationContext = applicationContext;
        this.backupPath = backupPath;
    }

    public static void main(String[] args) {
        SpringApplication.run(InfinispanLoaderApplication.class, args);
    }

    @Override
    public void run(String... args) {
        try {
            log.info("Infinispan loader started, joining cluster...");
            Cache<String, CompanyRecord> companyCache = cacheManager.getCache("companies");

            log.info("Downloading company data from source...");
            List<CompanyRecord> companies = dataDownloader.download();
            log.info("Downloaded {} records", companies.size());

            log.info("Populating Infinispan cache 'companies'...");
            companyCache.clear();
            for (CompanyRecord company : companies) {
                companyCache.put(company.getId(), company);
            }
            log.info("Successfully stored {} records in Infinispan", companyCache.size());

            log.info("Writing backup to {}", backupPath);
            BackupManager.save(companies, backupPath);
            log.info("Backup saved");

        } catch (Exception e) {
            log.error("Failed to load data", e);
        } finally {
            log.info("Shutting down loader");
            SpringApplication.exit(applicationContext, () -> 0);
        }
    }
}
