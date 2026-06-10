package com.example.hazelcast.repository;

import com.example.model.CompanyRecord;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.map.IMap;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class CompanyRepository {

    private final IMap<String, CompanyRecord> companyMap;

    public CompanyRepository(HazelcastInstance hazelcastInstance) {
        this.companyMap = hazelcastInstance.getMap("companies");
    }

    public List<CompanyRecord> findAll() {
        return new ArrayList<>(companyMap.values());
    }

    public Optional<CompanyRecord> findById(String id) {
        return Optional.ofNullable(companyMap.get(id));
    }

    public List<CompanyRecord> findByCountry(String country) {
        return companyMap.values().stream()
                .filter(c -> c.getCountry().equalsIgnoreCase(country))
                .collect(Collectors.toList());
    }

    public void put(CompanyRecord record) {
        companyMap.put(record.getId(), record);
    }

    public void putAll(List<CompanyRecord> records) {
        records.forEach(r -> companyMap.put(r.getId(), r));
    }

    public void putIfAbsent(CompanyRecord record) {
        companyMap.putIfAbsent(record.getId(), record);
    }

    public void delete(String id) {
        companyMap.delete(id);
    }

    public int size() {
        return companyMap.size();
    }

    public void clear() {
        companyMap.clear();
    }
}
