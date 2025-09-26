package com.example.hogwarts.controller;

import com.example.hogwarts.data.DataStore;
import com.example.hogwarts.model.Artifact;
import com.example.hogwarts.model.TransferHistory;

import java.util.Collection;
import java.util.List;
import java.util.NoSuchElementException;

public class ArtifactController {
    private final DataStore store = DataStore.getInstance();

    public Collection<Artifact> findAllArtifacts() {
        return this.store.findAllArtifacts();
    }

    public Artifact addArtifact(String name, String description) {
        Artifact artifact = new Artifact(name, description);
        return this.store.addArtifact(artifact);
    }

    public void updateArtifact(int id, String newName, String newDesc) {
        Artifact artifact = this.store.findArtifactById(id);
        if(artifact == null) {
            throw new NoSuchElementException("Artifact with ID " + id + " not found.");
        }
        artifact.setName(newName);
        artifact.setDescription(newDesc);
    }

    public void deleteArtifact(int id) {
        this.store.deleteArtifactById(id);
    }

    public boolean unassignArtifact(int id) {
        return this.store.unassignArtifact(id);
    }

    public boolean repairArtifact(int id, int repairAmount) {
        Artifact artifact = this.store.findArtifactById(id);
        if (artifact == null) {
            return false;
        }
        artifact.repair(repairAmount);
        return true;
    }

    public List<TransferHistory> getArtifactHistory(String artifactName) {
        return this.store.getTransferHistoryForArtifact(artifactName);
    }

    public String checkAssignmentEligibility(int artifactId) {
        Artifact artifact = this.store.findArtifactById(artifactId);
        if (artifact == null) {
            return "Artifact not found";
        }
        if (!artifact.canBeAssigned()) {
            return "Artifact condition is too low (minimum 10 required, current: " + artifact.getCondition() + ")";
        }
        return null; // No issues
    }
}