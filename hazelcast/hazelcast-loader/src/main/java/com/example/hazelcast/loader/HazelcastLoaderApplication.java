package com.example.hazelcast.loader;

import com.example.model.CompanyRecord;
import com.example.model.backup.BackupManager;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.map.IMap;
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
public class HazelcastLoaderApplication implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(HazelcastLoaderApplication.class);

    private final HazelcastInstance hazelcastInstance;
    private final DataDownloader dataDownloader;
    private final ApplicationContext applicationContext;
    private final Path backupPath;

    public HazelcastLoaderApplication(HazelcastInstance hazelcastInstance,
                                      DataDownloader dataDownloader,
                                      ApplicationContext applicationContext,
                                      @Value("${backup.file.path}") Path backupPath) {
        this.hazelcastInstance = hazelcastInstance;
        this.dataDownloader = dataDownloader;
        this.applicationContext = applicationContext;
        this.backupPath = backupPath;
    }

    public static void main(String[] args) {
        SpringApplication.run(HazelcastLoaderApplication.class, args);
    }

    @Override
    public void run(String... args) {
        try {
            log.info("Hazelcast loader started, joining cluster...");
            IMap<String, CompanyRecord> companyMap = hazelcastInstance.getMap("companies");

            log.info("Downloading company data from source...");
            List<CompanyRecord> companies = dataDownloader.download();
            log.info("Downloaded {} records", companies.size());

            log.info("Populating Hazelcast map 'companies'...");
            companyMap.clear();
            for (CompanyRecord company : companies) {
                companyMap.put(company.getId(), company);
            }
            log.info("Successfully stored {} records in Hazelcast", companyMap.size());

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
