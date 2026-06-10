package com.example.infinispan.controller;

import com.example.infinispan.repository.CompanyRepository;
import com.example.model.CompanyRecord;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyRepository repository;

    public CompanyController(CompanyRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<CompanyRecord> getAll() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompanyRecord> getById(@PathVariable String id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/country/{country}")
    public List<CompanyRecord> getByCountry(@PathVariable String country) {
        return repository.findByCountry(country);
    }

    @GetMapping("/count")
    public long count() {
        return repository.size();
    }

    @PostMapping("/refresh")
    public String triggerRefresh() {
        return "Refresh must be triggered via the loader CronJob";
    }
}
