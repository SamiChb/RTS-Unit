package hotel.web.service;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public class Main2 {

    public static void main(String[] args) throws IOException {
        String projectPath = "/chemin/vers/votre/projet/cible"; // À adapter
        String jsonFilePath = "graphe_dependances.json";

        Map<String, Set<String>> graph;

        File graphFile = new File(jsonFilePath);

        // ==========================================
        // ÉTAPE 1 : CHARGEMENT OU CRÉATION DU GRAPHE
        // ==========================================
        if (!graphFile.exists()) {
            System.out.println("Aucun graphe trouvé. Lancement de l'analyse initiale complète...");
            // Ici, vous appelez la logique de votre TOUT PREMIER Main (qui parcourt tous les dossiers)
            graph = buildFullGraph(projectPath);
        } else {
            System.out.println("Graphe existant trouvé. Démarrage du mode incrémental...");
            // On charge le graphe en mémoire depuis le JSON
            graph = TestSelector.loadGraph(jsonFilePath);

            // ==========================================
            // ÉTAPE 2 : IDENTIFIER LES CHANGEMENTS (Git)
            // ==========================================
            GitChangeTracker tracker = new GitChangeTracker();
            tracker.trackChanges(projectPath);

            System.out.println("Fichiers Modifiés (M) : " + tracker.getModifiedFiles());
            System.out.println("Fichiers Ajoutés (A) : " + tracker.getAddedFiles());
            System.out.println("Fichiers Supprimés (X) : " + tracker.getDeletedFiles());

            // S'il n'y a aucun changement, on peut s'arrêter là !
            if (tracker.getModifiedFiles().isEmpty() && tracker.getAddedFiles().isEmpty() && tracker.getDeletedFiles().isEmpty()) {
                System.out.println("Aucun changement détecté. Fin du programme.");
                return;
            }

            // ==========================================
            // ÉTAPE 3 : SÉLECTIONNER LES TESTS
            // ==========================================
            TestSelector selector = new TestSelector();
            // Attention : on passe uniquement les fichiers Modifiés au Sélecteur (les Ajoutés n'ont pas encore de tests qui dépendent d'eux)
            Set<String> testsToRun = selector.selectTests(graph, tracker.getModifiedFiles());

            System.out.println("\n=> Tests à lancer par Maven : ");
            testsToRun.forEach(System.out::println);

            // ==========================================
            // ÉTAPE 4 : METTRE À JOUR LE GRAPHE
            // ==========================================
            System.out.println("\nMise à jour du graphe en cours...");
            GraphUpdater updater = new GraphUpdater();
            updater.updateGraph(graph,
                    tracker.getModifiedFiles(),
                    tracker.getAddedFiles(),
                    tracker.getDeletedFiles(),
                    projectPath);
        }

        // ==========================================
        // ÉTAPE 5 : SAUVEGARDER LE GRAPHE MIS À JOUR
        // ==========================================
        sauvegarderGraphe(graph, jsonFilePath); // Votre méthode avec Gson
        System.out.println("Graphe sauvegardé avec succès pour le prochain commit !");
    }

    /**
     * Construit le graphe de dépendances complet depuis zéro (Phase d'initialisation).
     * @param projectPath Le chemin racine du projet à analyser.
     * @return Le graphe de dépendances sous forme de Map.
     */
    private static Map<String, Set<String>> buildFullGraph(String projectPath) {
        Map<String, Set<String>> dependencyGraph = new HashMap<>();

        System.out.println("Parcours de tous les fichiers du projet : " + projectPath);

        try (Stream<Path> paths = Files.walk(Paths.get(projectPath))) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            // 1. Lire et parser le fichier Java
                            CompilationUnit cu = StaticJavaParser.parse(path);

                            // 2. Instancier l'ouvrier (notre visiteur)
                            DependencyVisitor visitor = new DependencyVisitor();

                            // 3. Appliquer le visiteur sur l'arbre de syntaxe
                            visitor.visit(cu, null);

                            // 4. Ajouter le résultat dans le grand dictionnaire
                            // Note : On utilise un chemin relatif ou juste le nom du fichier
                            // pour que ça corresponde avec ce que renvoie GitChangeTracker
                            String relativePath = Paths.get(projectPath).relativize(path).toString().replace("\\", "/");
                            dependencyGraph.put(relativePath, visitor.getDependencies());

                        } catch (Exception e) {
                            System.err.println("Erreur de parsing sur le fichier : " + path + " - " + e.getMessage());
                        }
                    });
        } catch (IOException e) {
            System.err.println("Erreur lors du parcours du répertoire : " + e.getMessage());
        }

        System.out.println("Analyse initiale terminée. " + dependencyGraph.size() + " fichiers analysés.");
        return dependencyGraph;
    }

    private static void sauvegarderGraphe(Map<String, Set<String>> graph, String filename) {
        // Utiliser Gson pour formater joliment le JSON (Pretty Printing)
        Gson gson = new GsonBuilder().setPrettyPrinting().create();

        try (FileWriter writer = new FileWriter(filename)) {
            gson.toJson(graph, writer);
            System.out.println("\nAnalyse terminée avec succès !");
            System.out.println("Le graphe a été sauvegardé dans le fichier : " + filename);
        } catch (IOException e) {
            System.err.println("Erreur lors de la sauvegarde du fichier JSON : " + e.getMessage());
        }
    }
}
