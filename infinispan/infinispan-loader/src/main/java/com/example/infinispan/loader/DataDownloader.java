package com.example.infinispan.loader;

import com.example.model.CompanyRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Service
public class DataDownloader {

    private static final Logger log = LoggerFactory.getLogger(DataDownloader.class);
    private static final Random RANDOM = new Random();

    private static final String[] COUNTRIES = {
            "DE", "AT", "CH", "FR", "IT", "ES", "NL", "BE", "UK", "PL", "CZ", "SE", "NO", "DK", "FI"
    };

    private static final String[] PERMISSIONS = {
            "READ", "WRITE", "ADMIN", "EXPORT", "IMPORT", "DELETE", "AUDIT", "REPORT"
    };

    private static final String[] COMPANY_PREFIXES = {
            "Tech", "Global", "Euro", "Data", "Cloud", "Smart", "Net", "Cyber", "Info", "Meta",
            "Quantum", "Digital", "Sys", "Biz", "Corp", "Alpha", "Omega", "Prime", "Peak", "Nova"
    };

    private static final String[] COMPANY_SUFFIXES = {
            "Corp", "GmbH", "AG", "Solutions", "Systems", "Group", "Inc", "Ltd", "Consulting", "Partners"
    };

    @Value("${data.source.url:}")
    private String dataSourceUrl;

    @Value("${data.mock.total:10000}")
    private int mockTotal;

    public List<CompanyRecord> download() {
        if (dataSourceUrl != null && !dataSourceUrl.isBlank()) {
            return downloadFromUrl(dataSourceUrl);
        }
        log.info("No data source URL configured, generating {} mock records", mockTotal);
        return generateMockData(mockTotal);
    }

    private List<CompanyRecord> downloadFromUrl(String url) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .build();

        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("HTTP " + response.statusCode() + " from " + url);
            }
            return parseResponse(response.body());
        } catch (Exception e) {
            throw new RuntimeException("Failed to download data from " + url, e);
        }
    }

    private List<CompanyRecord> parseResponse(String body) {
        List<CompanyRecord> records = new ArrayList<>();
        String[] lines = body.split("\n");
        if (lines.length < 2) return records;
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isBlank()) continue;
            String[] parts = line.split(",");
            if (parts.length >= 3) {
                List<String> perms = parts.length > 3
                        ? List.of(parts[3].split(";"))
                        : List.of("READ");
                records.add(new CompanyRecord(parts[0].trim(), parts[1].trim(), parts[2].trim(), perms));
            }
        }
        return records;
    }

    public List<CompanyRecord> generateMockData(int count) {
        List<CompanyRecord> records = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String id = UUID.randomUUID().toString();
            String name = COMPANY_PREFIXES[RANDOM.nextInt(COMPANY_PREFIXES.length)] + " "
                    + COMPANY_SUFFIXES[RANDOM.nextInt(COMPANY_SUFFIXES.length)];
            String country = COUNTRIES[RANDOM.nextInt(COUNTRIES.length)];
            int permCount = 1 + RANDOM.nextInt(PERMISSIONS.length);
            List<String> perms = new ArrayList<>();
            for (int j = 0; j < permCount; j++) {
                String perm = PERMISSIONS[RANDOM.nextInt(PERMISSIONS.length)];
                if (!perms.contains(perm)) {
                    perms.add(perm);
                }
            }
            records.add(new CompanyRecord(id, name, country, perms));
        }
        return records;
    }
}
