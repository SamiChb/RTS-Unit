package hotel.web.service;


import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GraphUpdater {

    /**
     * Met à jour le graphe de dépendances de manière incrémentale (Algorithme 3).
     * * @param graph Le graphe actuel (chargé depuis le JSON)
     * @param M     Liste des fichiers modifiés (Modified)
     * @param A     Liste des fichiers ajoutés (Added)
     * @param X     Liste des fichiers supprimés (Deleted)
     * @param projectRoot La racine du projet pour lire les fichiers physiques
     */
    public void updateGraph(Map<String, Set<String>> graph,
                            List<String> M,
                            List<String> A,
                            List<String> X,
                            String projectRoot) {

        // ÉTAPE 1 & 2 : Nettoyage des anciennes données (Remove outdated edges)
        // On retire les fichiers supprimés et on efface les anciennes dépendances des fichiers modifiés
        for (String f : X) {
            graph.remove(f); // Le fichier n'existe plus
        }
        for (String f : M) {
            graph.remove(f); // On efface pour préparer la nouvelle analyse
        }

        // ÉTAPE 3 : Analyse des nouveaux contenus (Add new edges)
        // On rassemble (M U A) pour les analyser
        List<String> filesToAnalyze = new ArrayList<>();
        filesToAnalyze.addAll(M);
        filesToAnalyze.addAll(A);

        for (String f : filesToAnalyze) {
            try {
                Path filePath = Paths.get(projectRoot, f);

                // On relance notre fonction GETDEPS (le DependencyVisitor)
                CompilationUnit cu = StaticJavaParser.parse(filePath);
                DependencyVisitor visitor = new DependencyVisitor();
                visitor.visit(cu, null);

                // On ajoute les nouvelles dépendances au graphe
                graph.put(f, visitor.getDependencies());

                System.out.println("Graphe mis à jour pour : " + f);

            } catch (Exception e) {
                System.err.println("Impossible d'analyser le fichier " + f + " : " + e.getMessage());
            }
        }
    }
}