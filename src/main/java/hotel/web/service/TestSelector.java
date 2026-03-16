package hotel.web.service;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Paths;
import java.util.*;

public class TestSelector {

    // J'ai supprimé le public static void main(...) d'ici car c'est désormais Main2 qui dirige tout !

    /**
     * Algorithme de sélection (Parcours de graphe inversé - BFS)
     * PASSÉ EN PUBLIC pour que Main2 puisse l'appeler.
     */
    public Set<String> selectTests(Map<String, Set<String>> graph, List<String> modifiedFiles) {
        Set<String> selectedTests = new HashSet<>();
        Set<String> visited = new HashSet<>();
        Queue<String> queue = new LinkedList<>(modifiedFiles);

        // Parcours en largeur (Breadth-First Search)
        while (!queue.isEmpty()) {
            String currentFile = queue.poll();
            visited.add(currentFile);

            // Si le fichier actuel est lui-même un test, on l'ajoute à la liste
            if (isTestFile(currentFile)) {
                selectedTests.add(currentFile);
            }

            // CORRECTION CRUCIALE : on extrait juste le nom de la classe pour que ça matche avec JavaParser
            // Exemple : "src/main/java/.../Item.java" devient "Item"
            String className = Paths.get(currentFile).getFileName().toString().replace(".java", "");

            // On cherche tous les fichiers "f" qui dépendent de "currentFile"
            for (Map.Entry<String, Set<String>> entry : graph.entrySet()) {
                String f = entry.getKey();
                Set<String> dependenciesOfF = entry.getValue();

                // On compare avec 'className' et plus avec 'currentFile'
                if (dependenciesOfF.contains(className) && !visited.contains(f)) {
                    visited.add(f);
                    queue.add(f); // On l'ajoute à la file pour vérifier qui dépend de lui
                }
            }
        }

        return selectedTests;
    }

    /**
     * Charge le JSON dans une Map Java
     * PASSÉ EN PUBLIC STATIC pour que Main2 puisse l'appeler directement.
     */
    public static Map<String, Set<String>> loadGraph(String filepath) throws IOException {
        Gson gson = new Gson();
        Type type = new TypeToken<Map<String, Set<String>>>(){}.getType();
        try (FileReader reader = new FileReader(filepath)) {
            return gson.fromJson(reader, type);
        }
    }

    /**
     * Méthode simple pour identifier si un fichier est un test.
     */
    private boolean isTestFile(String filename) {
        return filename.endsWith("Test.java") || filename.endsWith("Fixture.java");
    }
}