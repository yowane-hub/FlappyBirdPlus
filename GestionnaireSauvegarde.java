// Importe BufferedReader pour lire un fichier texte ligne par ligne
import java.io.BufferedReader;
// Importe File pour vérifier l'existence du fichier sur le disque
import java.io.File;
// Importe FileReader pour ouvrir le fichier en lecture
import java.io.FileReader;
// Importe FileWriter pour écrire dans le fichier
import java.io.FileWriter;
// Importe IOException pour gérer les erreurs d'entrée/sortie sur les fichiers
import java.io.IOException;

// Classe chargée d'enregistrer et de recharger le meilleur score et le total de pièces
public class GestionnaireSauvegarde {

    // Nom du fichier texte local créé dans le dossier du projet
    private static final String NOM_FICHIER = "sauvegarde_flappy.txt";

    // Meilleur score sauvegardé
    private int meilleurScore;

    // Nombre total de pièces sauvegardées
    private int totalPieces;

    // Constructeur : initialise les valeurs par défaut à 0
    public GestionnaireSauvegarde() {
        this.meilleurScore = 0;
        this.totalPieces = 0;
    }

    // Renvoie le meilleur score chargé ou sauvegardé
    public int getMeilleurScore() {
        return this.meilleurScore;
    }

    // Renvoie le total de pièces chargé ou sauvegardé
    public int getTotalPieces() {
        return this.totalPieces;
    }

    // Lit le fichier de sauvegarde s'il existe et met à jour meilleurScore et totalPieces
    public void charger() {
        // Crée un objet File pointant vers "sauvegarde_flappy.txt"
        File fichier = new File(NOM_FICHIER);

        // Si le fichier n'existe pas encore (première partie), on garde 0 et 0
        if (!fichier.exists()) {
            this.meilleurScore = 0;
            this.totalPieces = 0;
            return;
        }

        // Ouvre le fichier en lecture avec fermeture automatique grâce au try-with-resources
        try (BufferedReader reader = new BufferedReader(new FileReader(fichier))) {
            // Lit la 1re ligne (meilleur score) et la 2e ligne (total de pièces)
            String ligneScore = reader.readLine();
            String lignePieces = reader.readLine();

            // Si la 1re ligne n'est pas vide, on la convertit en entier (>= 0)
            if (ligneScore != null) {
                int scoreLu = Integer.parseInt(ligneScore.trim());
                if (scoreLu > 0) {
                    this.meilleurScore = scoreLu;
                } else {
                    this.meilleurScore = 0;
                }
            }

            // Si la 2e ligne n'est pas vide, on la convertit en entier (>= 0)
            if (lignePieces != null) {
                int piecesLues = Integer.parseInt(lignePieces.trim());
                if (piecesLues > 0) {
                    this.totalPieces = piecesLues;
                } else {
                    this.totalPieces = 0;
                }
            }
        } catch (IOException | NumberFormatException e) {
            // En cas d'erreur de lecture ou de format invalide, on repart proprement à 0
            this.meilleurScore = 0;
            this.totalPieces = 0;
        }
    }

    // Écrit le meilleur score et le total de pièces dans le fichier texte
    public void sauvegarder(int nouveauMeilleurScore, int nouveauTotalPieces) {
        // Sécurise les valeurs pour qu'elles ne soient jamais négatives
        if (nouveauMeilleurScore >= 0) {
            this.meilleurScore = nouveauMeilleurScore;
        } else {
            this.meilleurScore = 0;
        }

        if (nouveauTotalPieces >= 0) {
            this.totalPieces = nouveauTotalPieces;
        } else {
            this.totalPieces = 0;
        }

        // Écrit chaque valeur sur sa propre ligne dans le fichier
        try (FileWriter writer = new FileWriter(NOM_FICHIER)) {
            writer.write(this.meilleurScore + "\n");
            writer.write(this.totalPieces + "\n");
        } catch (IOException e) {
            // Affiche un message dans la console si l'écriture échoue
            System.out.println("Impossible de sauvegarder : " + e.getMessage());
        }
    }
}
