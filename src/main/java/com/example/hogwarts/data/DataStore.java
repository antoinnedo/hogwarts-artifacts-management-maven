package com.example.hogwarts.data;

import com.example.hogwarts.model.Artifact;
import com.example.hogwarts.model.Role;
import com.example.hogwarts.model.User;
import com.example.hogwarts.model.Wizard;
import com.example.hogwarts.model.TransferHistory;
import com.example.hogwarts.service.JsonPersistenceService;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class DataStore {
    private static DataStore instance;

    private final Map<Integer, Wizard> wizards = new HashMap<>();
    private final Map<Integer, Artifact> artifacts = new HashMap<>();
    private final List<TransferHistory> transferHistory = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private User currentUser;

    private final AtomicInteger wizardIdCounter = new AtomicInteger(1);
    private final AtomicInteger artifactIdCounter = new AtomicInteger(1);

    private final JsonPersistenceService jsonService = new JsonPersistenceService();

    private DataStore() {
        initializeData();
    }

    public static DataStore getInstance() {
        if (instance == null) {
            instance = new DataStore();
        }
        return instance;
    }

    private void initializeData() {
        try {
            if (jsonService.dataFilesExist()) {
                loadFromJson();
            } else {
                seedDefaultData();
            }
        } catch (Exception e) {
            System.err.println("Error loading data from JSON, using default seed data: " + e.getMessage());
            e.printStackTrace(); // Added for better debugging
            seedDefaultData();
        }
    }

    private void loadFromJson() throws Exception {
        // Load wizards
        List<Wizard> loadedWizards = jsonService.loadWizards();
        for (Wizard wizard : loadedWizards) {
            wizards.put(wizard.getId(), wizard);
            if (wizard.getId() >= wizardIdCounter.get()) {
                wizardIdCounter.set(wizard.getId() + 1);
            }
            // Clear any stale artifact relationships from the file
            wizard.setArtifacts(new ArrayList<>());
        }

        // Load artifacts
        List<Artifact> loadedArtifacts = jsonService.loadArtifacts();
        for (Artifact artifact : loadedArtifacts) {
            artifacts.put(artifact.getId(), artifact);
            if (artifact.getId() >= artifactIdCounter.get()) {
                artifactIdCounter.set(artifact.getId() + 1);
            }
        }

        // Load transfer history
        List<TransferHistory> loadedTransfers = jsonService.loadTransfers();
        transferHistory.addAll(loadedTransfers);

        // Reconstruct current artifact ownership state from the transfer history
        reconstructStateFromHistory();

        // Initialize users (which are not persisted)
        initializeUsers();
    }

    private void reconstructStateFromHistory() {
        // Sort transfers by timestamp to process them in chronological order
        transferHistory.sort(Comparator.comparing(TransferHistory::getTimestamp));

        // Create maps for quick lookups by name
        Map<String, Wizard> wizardByName = this.wizards.values().stream()
                .collect(Collectors.toMap(Wizard::getName, wizard -> wizard, (w1, w2) -> w1));
        Map<String, Artifact> artifactByName = this.artifacts.values().stream()
                .collect(Collectors.toMap(Artifact::getName, artifact -> artifact, (a1, a2) -> a1));

        // Determine the final owner of each artifact by replaying the history
        Map<String, String> currentOwners = new HashMap<>(); // Key: artifactName, Value: wizardName
        for (TransferHistory transfer : transferHistory) {
            if (transfer.getToWizard() != null) {
                currentOwners.put(transfer.getArtifactName(), transfer.getToWizard());
            } else {
                // A null 'toWizard' signifies an unassignment
                currentOwners.remove(transfer.getArtifactName());
            }
        }

        // Apply the final ownership state to the in-memory objects
        for (Map.Entry<String, String> entry : currentOwners.entrySet()) {
            String artifactName = entry.getKey();
            String wizardName = entry.getValue();

            Artifact artifact = artifactByName.get(artifactName);
            Wizard wizard = wizardByName.get(wizardName);

            if (artifact != null && wizard != null) {
                wizard.addArtifact(artifact);
            }
        }
    }

    private void seedDefaultData() {
        // Initialize users
        initializeUsers();

        // Seed wizards
        Wizard harry = addWizard(new Wizard("Harry Potter"));
        Wizard hermione = addWizard(new Wizard("Hermione Granger"));
        Wizard ron = addWizard(new Wizard("Ron Weasley"));

        // Seed artifacts
        Artifact invisibilityCloak = addArtifact(new Artifact("Invisibility Cloak", "A cloak that makes the wearer invisible"));
        Artifact elderWand = addArtifact(new Artifact("Elder Wand", "The most powerful wand in existence"));
        Artifact timeTurner = addArtifact(new Artifact("Time-Turner", "A device for time travel"));
        Artifact marauders = addArtifact(new Artifact("Marauder's Map", "A magical map showing everyone's location"));

        // Initial assignments
        assignArtifactToWizard(invisibilityCloak.getId(), harry.getId());
        assignArtifactToWizard(timeTurner.getId(), hermione.getId());
    }

    private void initializeUsers() {
        users.clear();
        users.add(new User("admin", "admin", Role.ADMIN));
        users.add(new User("user", "user", Role.USER));
    }

    public void saveToJson() {
        try {
            jsonService.saveWizards(new ArrayList<>(wizards.values()));
            jsonService.saveArtifacts(new ArrayList<>(artifacts.values()));
            jsonService.saveTransfers(transferHistory);
        } catch (Exception e) {
            System.err.println("Error saving data to JSON: " + e.getMessage());
        }
    }

    // Wizard operations
    public Collection<Wizard> findAllWizards() {
        return new ArrayList<>(wizards.values());
    }

    public Wizard findWizardById(int id) {
        return wizards.get(id);
    }

    public Wizard addWizard(Wizard wizard) {
        wizard.setId(wizardIdCounter.getAndIncrement());
        wizards.put(wizard.getId(), wizard);
        return wizard;
    }

    public void deleteWizardById(int id) {
        Wizard wizard = wizards.get(id);
        if (wizard != null) {
            // Unassign all artifacts first
            for (Artifact artifact : new ArrayList<>(wizard.getArtifacts())) {
                unassignArtifact(artifact.getId());
            }
            wizards.remove(id);
        }
    }

    // Artifact operations
    public Collection<Artifact> findAllArtifacts() {
        return new ArrayList<>(artifacts.values());
    }

    public Artifact findArtifactById(int id) {
        return artifacts.get(id);
    }

    public Artifact addArtifact(Artifact artifact) {
        artifact.setId(artifactIdCounter.getAndIncrement());
        artifacts.put(artifact.getId(), artifact);
        return artifact;
    }

    public void deleteArtifactById(int id) {
        Artifact artifact = artifacts.get(id);
        if (artifact != null && artifact.getOwner() != null) {
            artifact.getOwner().removeArtifact(artifact);
        }
        artifacts.remove(id);
    }

    // Assignment operations
    public boolean assignArtifactToWizard(int artifactId, int wizardId) {
        Artifact artifact = artifacts.get(artifactId);
        Wizard wizard = wizards.get(wizardId);

        if (artifact == null || wizard == null) {
            return false;
        }

        if (!artifact.canBeAssigned()) {
            return false; // Condition too low
        }

        String fromWizardName = artifact.getOwner() != null ? artifact.getOwner().getName() : null;

        wizard.addArtifact(artifact);
        artifact.wear(5); // Each assignment reduces condition by 5

        // Record transfer
        transferHistory.add(new TransferHistory(artifact.getName(), fromWizardName, wizard.getName()));

        return true;
    }

    public boolean unassignArtifact(int artifactId) {
        Artifact artifact = artifacts.get(artifactId);
        if (artifact == null || artifact.getOwner() == null) {
            return false; // Already unassigned or doesn't exist
        }

        String fromWizardName = artifact.getOwner().getName();
        artifact.getOwner().removeArtifact(artifact);

        // Record transfer
        transferHistory.add(new TransferHistory(artifact.getName(), fromWizardName, null));

        return true;
    }

    // Transfer history
    public List<TransferHistory> getTransferHistory() {
        return new ArrayList<>(transferHistory);
    }

    public List<TransferHistory> getTransferHistoryForArtifact(String artifactName) {
        return transferHistory.stream()
                .filter(transfer -> transfer.getArtifactName().equals(artifactName))
                .toList();
    }

    // User management
    public User authenticate(String username, String password) {
        return users.stream()
                .filter(user -> user.getUsername().equals(username) && user.getPassword().equals(password))
                .findFirst()
                .orElse(null);
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }
}