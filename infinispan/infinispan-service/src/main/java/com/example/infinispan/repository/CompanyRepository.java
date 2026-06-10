package com.example.infinispan.repository;

import com.example.model.CompanyRecord;
import org.infinispan.Cache;
import org.infinispan.manager.EmbeddedCacheManager;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class CompanyRepository {

    private final Cache<String, CompanyRecord> companyCache;

    public CompanyRepository(EmbeddedCacheManager cacheManager) {
        this.companyCache = cacheManager.getCache("companies");
    }

    public List<CompanyRecord> findAll() {
        return new ArrayList<>(companyCache.values());
    }

    public Optional<CompanyRecord> findById(String id) {
        return Optional.ofNullable(companyCache.get(id));
    }

    public List<CompanyRecord> findByCountry(String country) {
        return companyCache.values().stream()
                .filter(c -> c.getCountry().equalsIgnoreCase(country))
                .collect(Collectors.toList());
    }

    public void put(CompanyRecord record) {
        companyCache.put(record.getId(), record);
    }

    public void putAll(List<CompanyRecord> records) {
        records.forEach(r -> companyCache.put(r.getId(), r));
    }

    public void putIfAbsent(CompanyRecord record) {
        companyCache.putIfAbsent(record.getId(), record);
    }

    public void delete(String id) {
        companyCache.remove(id);
    }

    public int size() {
        return companyCache.size();
    }

    public void clear() {
        companyCache.clear();
    }
}
