# Extraction-Based Regression Test Selection (RTS)

Ce projet est un outil d'analyse statique incrémentale pour Java. Il implémente la technique décrite dans l'article *Extraction-Based Regression Test Selection*.

---

## Fonctionnalités

* **Analyse Statique "Gros Grains" :** Parse les fichiers `.java` (via JavaParser) pour construire un graphe de dépendances au niveau des fichiers (classes, interfaces, instanciations).
* **Intégration Git (Change Tracker) :** Détecte automatiquement les fichiers modifiés, ajoutés et supprimés entre les deux derniers commits.
* **Sélection Intelligente (Test Selector) :** Utilise un algorithme de parcours de graphe inversé (BFS) pour trouver tous les tests affectés par les modifications.
* **Exécution Automatique (Maven Runner) :** Lance automatiquement la commande `mvn test` sur le projet cible avec uniquement le sous-ensemble de tests identifié.
* **Mise à jour Incrémentale (Graph Updater) :** Met à jour le graphe de dépendances (`graphe_dependances.json`) de manière dynamique pour minimiser le temps d'analyse au prochain commit.

---

## 🛠️ Prérequis

Pour utiliser cet outil, vous devez avoir installé sur votre machine :
* **Java** (JDK 11 ou supérieur)
* **Maven** (pour l'exécution des tests du projet cible)
* **Git** (pour le suivi de l'historique)

---

## ⚙️ Configuration

Avant de lancer l'outil, vous devez lui indiquer quel projet Java vous souhaitez analyser.

1. Ouvrez le fichier `Main2.java` (le point d'entrée de l'application).
2. Modifiez la variable `projectPath` pour pointer vers le chemin absolu de votre projet cible :
   ```java
   String projectPath = "/chemin/absolu/vers/votre/projet/cible";