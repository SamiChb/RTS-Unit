package hotel.web.service;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public class Main {

    public static void main(String[] args) {
        // 1. Définir le chemin du projet à analyser (à modifier selon votre PC)
        // Par exemple : "C:/Projets/jaxen/src/java/main" ou "/Users/nom/projets/jaxen"
        String projectPath = "C:\\Users\\narga\\Desktop\\ProjetS2\\extraction based rts\\GildedRose-Refactoring-Kata-main\\Java";

        // Dictionnaire qui va stocker notre graphe : "Fichier" -> [Dependance1, Dependance2...]
        Map<String, Set<String>> dependencyGraph = new HashMap<>();

        // 2. Configurer JavaParser (Optionnel mais recommandé pour mieux comprendre le code)
        CombinedTypeSolver combinedTypeSolver = new CombinedTypeSolver();
        combinedTypeSolver.add(new ReflectionTypeSolver());
        JavaSymbolSolver symbolSolver = new JavaSymbolSolver(combinedTypeSolver);
        StaticJavaParser.getParserConfiguration().setSymbolResolver(symbolSolver);

        System.out.println("Début de l'analyse du répertoire : " + projectPath);

        // 3. Parcourir tous les fichiers du dossier
        try (Stream<Path> paths = Files.walk(Paths.get(projectPath))) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            // Lire et parser le fichier Java
                            CompilationUnit cu = StaticJavaParser.parse(path);

                            // Instancier notre visiteur
                            DependencyVisitor visitor = new DependencyVisitor();

                            // Appliquer le visiteur sur l'arbre de syntaxe du fichier
                            visitor.visit(cu, null);

                            // Récupérer les dépendances trouvées et les ajouter au graphe
                            Set<String> dependencies = visitor.getDependencies();
                            dependencyGraph.put(path.getFileName().toString(), dependencies);

                            System.out.println("Fichier analysé : " + path.getFileName());

                        } catch (IOException e) {
                            System.err.println("Erreur de lecture sur le fichier : " + path);
                        } catch (Exception e) {
                            System.err.println("Erreur de parsing sur le fichier : " + path + " - " + e.getMessage());
                        }
                    });
        } catch (IOException e) {
            System.err.println("Erreur lors du parcours du répertoire : " + e.getMessage());
        }

        // 4. Sauvegarder le graphe en JSON
        sauvegarderGraphe(dependencyGraph, "graphe_dependances.json");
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