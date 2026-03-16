package hotel.web.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class GitChangeTracker {

    // Les trois listes définies dans l'algorithme Extraction-Based RTS
    private List<String> modifiedFiles = new ArrayList<>(); // M
    private List<String> addedFiles = new ArrayList<>();    // A
    private List<String> deletedFiles = new ArrayList<>();  // X

    /**
     * Exécute git diff pour trouver les changements entre le commit actuel et le précédent.
     * @param projectDirectory Le chemin vers le dossier du projet Git à analyser.
     */
    public void trackChanges(String projectDirectory) {
        modifiedFiles.clear();
        addedFiles.clear();
        deletedFiles.clear();

        try {
            // Préparation de la commande Git
            ProcessBuilder builder = new ProcessBuilder("git", "diff", "--name-status", "HEAD~1", "HEAD");
            builder.directory(new File(projectDirectory)); // Se placer dans le dossier du projet
            Process process = builder.start();

            // Lecture du résultat de la commande
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;

            while ((line = reader.readLine()) != null) {
                // On ignore ce qui n'est pas du code Java (optionnel mais recommandé)
                if (!line.endsWith(".java")) {
                    continue;
                }

                // line ressemble à : "M\tsrc/main/java/Item.java"
                String[] parts = line.split("\\s+");
                if (parts.length >= 2) {
                    String status = parts[0];
                    String filepath = parts[1]; // Vous pouvez extraire juste le nom du fichier si besoin

                    switch (status.charAt(0)) {
                        case 'M':
                            modifiedFiles.add(filepath);
                            break;
                        case 'A':
                            addedFiles.add(filepath);
                            break;
                        case 'D':
                            deletedFiles.add(filepath);
                            break;
                    }
                }
            }
            process.waitFor();

        } catch (Exception e) {
            System.err.println("Erreur lors de l'exécution de Git : " + e.getMessage());
        }
    }

    // Getters pour récupérer vos ensembles M, A et X
    public List<String> getModifiedFiles() { return modifiedFiles; }
    public List<String> getAddedFiles() { return addedFiles; }
    public List<String> getDeletedFiles() { return deletedFiles; }
}
