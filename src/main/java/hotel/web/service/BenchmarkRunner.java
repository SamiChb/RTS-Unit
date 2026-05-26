package hotel.web.service;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

/**
 * Point d'entree pour le benchmark.
 * 
 * Usage:
 *   java hotel.web.service.BenchmarkRunner <projectPath> <commitParent> <commitChild>
 * 
 * Sortie sur stdout (parsee par le script PowerShell):
 *   SELECTED:NomDuTest.java
 *   SELECTED:AutreTest.java
 *   GRAPH_SIZE:12
 *   MODIFIED:3
 */
public class BenchmarkRunner {

    public static void main(String[] args) {
        if (args.length < 3) {
            System.err.println("Usage: BenchmarkRunner <projectPath> <commitParent> <commitChild>");
            System.exit(1);
        }

        String projectPath = args[0];
        String parentCommit = args[1];
        String childCommit = args[2];

        try {
            // =============================================
            // ETAPE 1 : Checkout du commit enfant
            // =============================================
            exec(projectPath, "git", "checkout", childCommit, "--quiet", "--force");

            // =============================================
            // ETAPE 2 : Construire le graphe de dependances
            //           (analyse complete a ce commit)
            // =============================================
            Map<String, Set<String>> graph = buildFullGraph(projectPath);
            System.out.println("GRAPH_SIZE:" + graph.size());

            // =============================================
            // ETAPE 3 : Obtenir les fichiers modifies via git diff
            // =============================================
            List<String> modifiedFiles = getModifiedJavaFiles(projectPath, parentCommit, childCommit);
            System.out.println("MODIFIED:" + modifiedFiles.size());

            for (String f : modifiedFiles) {
                System.out.println("MODIFIED_FILE:" + f);
            }

            if (modifiedFiles.isEmpty()) {
                System.out.println("NO_CHANGES");
                return;
            }

            // =============================================
            // ETAPE 4 : Selection des tests (BFS inverse)
            // =============================================
            TestSelector selector = new TestSelector();
            Set<String> selectedTests = selector.selectTests(graph, modifiedFiles);

            if (selectedTests.isEmpty()) {
                System.out.println("NO_TESTS_SELECTED");
            } else {
                for (String test : selectedTests) {
                    System.out.println("SELECTED:" + test);
                }
            }

        } catch (Exception e) {
            System.err.println("ERREUR: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(2);
        }
    }

    /**
     * Construit le graphe complet de dependances en parsant tous les .java du projet.
     * (Copie de la logique de Main2.buildFullGraph, rendue publique et autonome)
     */
    public static Map<String, Set<String>> buildFullGraph(String projectPath) {
        Map<String, Set<String>> dependencyGraph = new HashMap<>();

        try (Stream<Path> paths = Files.walk(Paths.get(projectPath))) {
            paths.filter(Files::isRegularFile)
                 .filter(path -> path.toString().endsWith(".java"))
                 .forEach(path -> {
                     try {
                         CompilationUnit cu = StaticJavaParser.parse(path);
                         DependencyVisitor visitor = new DependencyVisitor();
                         visitor.visit(cu, null);

                         String relativePath = Paths.get(projectPath)
                                 .relativize(path).toString().replace("\\", "/");
                         dependencyGraph.put(relativePath, visitor.getDependencies());

                     } catch (Exception e) {
                         // Fichier non parsable, on l'ignore silencieusement
                     }
                 });
        } catch (IOException e) {
            System.err.println("Erreur parcours repertoire: " + e.getMessage());
        }

        return dependencyGraph;
    }

    /**
     * Obtient la liste des fichiers Java modifies entre deux commits via git diff.
     */
    private static List<String> getModifiedJavaFiles(String projectPath,
                                                      String parent,
                                                      String child) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "git", "diff", "--name-only", "--diff-filter=AMRC", parent, child);
        pb.directory(new File(projectPath));
        pb.redirectErrorStream(true);
        Process p = pb.start();

        List<String> files = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.endsWith(".java")) {
                    files.add(line);
                }
            }
        }
        p.waitFor();
        return files;
    }

    /**
     * Execute une commande systeme dans le repertoire donne.
     */
    private static void exec(String dir, String... cmd) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(new File(dir));
        pb.redirectErrorStream(true);
        Process p = pb.start();
        // Consommer la sortie pour eviter un blocage
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            while (reader.readLine() != null) { /* drain */ }
        }
        int exitCode = p.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("Commande echouee (exit " + exitCode + "): " + String.join(" ", cmd));
        }
    }
}
