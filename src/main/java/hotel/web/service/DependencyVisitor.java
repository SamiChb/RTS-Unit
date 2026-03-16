package hotel.web.service;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;

import java.util.HashSet;
import java.util.Set;

public class DependencyVisitor extends VoidVisitorAdapter<Void> {

    // Set pour éviter les doublons de dépendances dans un même fichier
    private final Set<String> dependencies = new HashSet<>();

    // Récupérer extends / implements
    @Override
    public void visit(ClassOrInterfaceDeclaration n, Void arg) {
        n.getExtendedTypes().forEach(t -> dependencies.add(t.getNameAsString()));
        n.getImplementedTypes().forEach(t -> dependencies.add(t.getNameAsString()));
        super.visit(n, arg);
    }

    // Récupérer les instanciations (new)
    @Override
    public void visit(ObjectCreationExpr n, Void arg) {
        dependencies.add(n.getType().getNameAsString());
        super.visit(n, arg);
    }

    // Méthode pour permettre au Main de récupérer le résultat
    public Set<String> getDependencies() {
        return dependencies;
    }
}
