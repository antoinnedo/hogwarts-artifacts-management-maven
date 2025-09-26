package com.example.hogwarts.model;

import java.time.LocalDateTime;

public class TransferHistory {
    private String artifactName;
    private String fromWizard; // null for initial assignment
    private String toWizard; // null for unassignment
    private LocalDateTime timestamp;

    public TransferHistory() {
    }

    public TransferHistory(String artifactName, String fromWizard, String toWizard) {
        this.artifactName = artifactName;
        this.fromWizard = fromWizard;
        this.toWizard = toWizard;
        this.timestamp = LocalDateTime.now();
    }

    public String getArtifactName() { return artifactName; }
    public String getFromWizard() { return fromWizard; }
    public String getToWizard() { return toWizard; }
    public LocalDateTime getTimestamp() { return timestamp; }

    public void setArtifactName(String artifactName) { this.artifactName = artifactName; }
    public void setFromWizard(String fromWizard) { this.fromWizard = fromWizard; }
    public void setToWizard(String toWizard) { this.toWizard = toWizard; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        String from = fromWizard != null ? fromWizard : "Unassigned";
        String to = toWizard != null ? toWizard : "Unassigned";
        return String.format("%s: %s → %s at %s", artifactName, from, to, timestamp);
    }
}