package hotel.web.service;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;

public class TestSelectorOld {

    public static void main(String[] args) {
        String jsonFilePath = "graphe_dependances.json";

        //
        List<String> modifiedFiles = Arrays.asList("Item.java");


        System.out.println("Fichier(s) modifié(s) : " + modifiedFiles);

        try {
            // 1. Charger le graphe depuis le JSON
            Map<String, Set<String>> graph = loadGraph(jsonFilePath);

            // 2. Trouver les tests impactés
            Set<String> testsToRun = selectTests(graph, modifiedFiles);

            // 3. Afficher le résultat
            System.out.println("\n=> Vous devez lancer les tests suivants : ");
            if (testsToRun.isEmpty()) {
                System.out.println("Aucun test n'est impacté. Vous pouvez passer au commit suivant !");
            } else {
                testsToRun.forEach(test -> System.out.println("- " + test));
            }

        } catch (IOException e) {
            System.err.println("Impossible de lire le fichier JSON : " + e.getMessage());
        }
    }

    /**
     * Algorithme de sélection (Parcours de graphe inversé - BFS)
     */
    private static Set<String> selectTests(Map<String, Set<String>> graph, List<String> modifiedFiles) {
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

            // On cherche tous les fichiers "f" qui dépendent de "currentFile"
            for (Map.Entry<String, Set<String>> entry : graph.entrySet()) {
                String f = entry.getKey();
                Set<String> dependenciesOfF = entry.getValue();

                // Si "f" dépend de "currentFile" et n'a pas encore été visité
                if (dependenciesOfF.contains(currentFile.replace(".java", "")) && !visited.contains(f)) {
                    visited.add(f);
                    queue.add(f); // On l'ajoute à la file pour vérifier qui dépend de lui
                }
            }
        }

        return selectedTests;
    }

    /**
     * Charge le JSON dans une Map Java
     */
    private static Map<String, Set<String>> loadGraph(String filepath) throws IOException {
        Gson gson = new Gson();
        Type type = new TypeToken<Map<String, Set<String>>>(){}.getType();
        try (FileReader reader = new FileReader(filepath)) {
            return gson.fromJson(reader, type);
        }
    }

    /**
     * Méthode simple pour identifier si un fichier est un test.
     * Dans un vrai projet, on vérifie si le fichier utilise des annotations @Test
     */
    private static boolean isTestFile(String filename) {
        return filename.endsWith("Test.java") || filename.endsWith("Fixture.java");
    }
}