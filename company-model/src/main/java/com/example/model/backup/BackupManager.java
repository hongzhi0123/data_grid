package com.example.model.backup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.example.model.CompanyRecord;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

public class BackupManager {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private static final TypeReference<List<CompanyRecord>> TYPE_REF =
            new TypeReference<List<CompanyRecord>>() {};

    public static void save(Collection<CompanyRecord> records, Path targetPath) {
        Path parent = targetPath.getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new RuntimeException("Cannot create backup directory: " + parent, e);
            }
        }
        Path temp = targetPath.resolveSibling(targetPath.getFileName() + ".tmp");
        try {
            MAPPER.writeValue(temp.toFile(), new ArrayList<>(records));
            Files.move(temp, targetPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
            throw new RuntimeException("Failed to save backup to " + targetPath, e);
        }
    }

    public static List<CompanyRecord> load(Path path) {
        if (!Files.exists(path)) {
            return Collections.emptyList();
        }
        try {
            return MAPPER.readValue(path.toFile(), TYPE_REF);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load backup from " + path, e);
        }
    }
}
