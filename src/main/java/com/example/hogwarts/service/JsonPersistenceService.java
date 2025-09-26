package com.example.hogwarts.service;

import com.example.hogwarts.model.Artifact;
import com.example.hogwarts.model.Wizard;
import com.example.hogwarts.model.TransferHistory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.ArrayList;

public class JsonPersistenceService {
    private static final String DATA_DIR = "data";
    private static final String WIZARDS_FILE = DATA_DIR + "/wizards.json";
    private static final String ARTIFACTS_FILE = DATA_DIR + "/artifacts.json";
    private static final String TRANSFERS_FILE = DATA_DIR + "/transfers.json";

    private final ObjectMapper objectMapper;

    public JsonPersistenceService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // Create data directory if it doesn't exist
        File dataDir = new File(DATA_DIR);
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
    }

    public void saveWizards(List<Wizard> wizards) throws IOException {
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(WIZARDS_FILE), wizards);
    }

    public void saveArtifacts(List<Artifact> artifacts) throws IOException {
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(ARTIFACTS_FILE), artifacts);
    }

    public void saveTransfers(List<TransferHistory> transfers) throws IOException {
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(TRANSFERS_FILE), transfers);
    }

    public List<Wizard> loadWizards() throws IOException {
        File file = new File(WIZARDS_FILE);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        return objectMapper.readValue(file,
                objectMapper.getTypeFactory().constructCollectionType(List.class, Wizard.class));
    }

    public List<Artifact> loadArtifacts() throws IOException {
        File file = new File(ARTIFACTS_FILE);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        return objectMapper.readValue(file,
                objectMapper.getTypeFactory().constructCollectionType(List.class, Artifact.class));
    }

    public List<TransferHistory> loadTransfers() throws IOException {
        File file = new File(TRANSFERS_FILE);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        return objectMapper.readValue(file,
                objectMapper.getTypeFactory().constructCollectionType(List.class, TransferHistory.class));
    }

    public boolean dataFilesExist() {
        return new File(WIZARDS_FILE).exists() &&
                new File(ARTIFACTS_FILE).exists() &&
                new File(TRANSFERS_FILE).exists();
    }
}