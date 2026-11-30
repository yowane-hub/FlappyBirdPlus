import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;

// Oiseau hérite de ObjetJeu : il gère sa physique, ses vies, ses pièces, ses bonus et son rendu
public class Oiseau extends ObjetJeu {

    // Vitesse verticale actuelle (négative = monte, positive = descend)
    private double vitesseY;

    // Nombre de vies restantes dans la partie en cours
    private int vies;

    // Nombre de pièces possédées par le joueur
    private int pieces;

    // Durée restante d'invincibilité après un choc (~120 frames = 2 secondes)
    private int framesInvincibilite;

    // Indique si le bonus Bouclier est actuellement actif
    private boolean aBouclier;

    // Durée restante du bonus Aimant (~300 frames = 5 secondes)
    private int framesAimant;

    // Constructeur simple : démarre avec 0 pièce
    public Oiseau(double x, double y) {
        // Appelle le second constructeur avec 0 pièce initiale
        this(x, y, 0);
    }

    // Constructeur complet : initialise position, taille (34x24), 3 vies et pièces initiales
    public Oiseau(double x, double y, int piecesInitiales) {
        // Appelle le constructeur de ObjetJeu (parent)
        super(x, y, 34, 24);
        this.vitesseY = 0.0;
        this.vies = 3;
        // Empêche un nombre négatif de pièces
        if (piecesInitiales >= 0) {
            this.pieces = piecesInitiales;
        } else {
            this.pieces = 0;
        }
        this.framesInvincibilite = 0;
        this.aBouclier = false;
        this.framesAimant = 0;
    }

    // Retourne le nombre de vies restantes
    public int getVies() {
        return this.vies;
    }

    // Retourne le nombre de pièces
    public int getPieces() {
        return this.pieces;
    }

    // Renvoie true si l'oiseau est actuellement invincible
    public boolean estInvincible() {
        return this.framesInvincibilite > 0;
    }

    // Active 2 secondes d'invincibilité (~120 frames)
    public void activerInvincibiliteDeuxSecondes() {
        this.framesInvincibilite = 120;
    }

    // Renvoie true si l'oiseau porte un bouclier actif
    public boolean aBouclier() {
        return this.aBouclier;
    }

    // Active le bouclier
    public void activerBouclier() {
        this.aBouclier = true;
    }

    // Si un bouclier est actif, il absorbe le choc, active 2s d'invincibilité et renvoie true
    public boolean consommerBouclier() {
        if (this.aBouclier) {
            this.aBouclier = false;
            activerInvincibiliteDeuxSecondes();
            return true;
        }
        return false;
    }

    // Renvoie true si le bonus Aimant est encore actif
    public boolean aAimantActif() {
        return this.framesAimant > 0;
    }

    // Retourne le nombre de frames restantes pour l'aimant
    public int getFramesAimant() {
        return this.framesAimant;
    }

    // Active l'aimant pendant ~5 secondes (300 frames)
    public void activerAimantCinqSecondes() {
        this.framesAimant = 300;
    }

    // Retire "cout" pièces si le joueur en possède assez, puis renvoie true ; sinon renvoie false
    public boolean depenserPieces(int cout) {
        if (cout > 0 && this.pieces >= cout) {
            this.pieces = this.pieces - cout;
            return true;
        }
        return false;
    }

    // Ajoute 1 vie sans dépasser le maximum de 3 vies
    public void recupererVie() {
        if (this.vies < 3) {
            this.vies = this.vies + 1;
        }
    }

    // Réinitialise l'oiseau pour une nouvelle partie tout en conservant ses pièces
    public void reinitialiserPourNouvellePartie(double x, double y, int piecesConservées) {
        this.x = x;
        this.y = y;
        this.vitesseY = 0.0;
        this.vies = 3;
        if (piecesConservées >= 0) {
            this.pieces = piecesConservées;
        } else {
            this.pieces = 0;
        }
        this.framesInvincibilite = 0;
        this.aBouclier = false;
        this.framesAimant = 0;
    }

    // Replace l'oiseau à (x, y) et remet sa vitesse verticale à zéro
    public void replacerApresChoc(double x, double y) {
        this.x = x;
        this.y = y;
        this.vitesseY = 0.0;
    }

    // Fait sauter l'oiseau vers le haut en fixant une vitesse verticale négative
    public void flap() {
        this.vitesseY = -8.0;
    }

    // Met à jour les compteurs temporaires puis applique la gravité à l'oiseau
    @Override
    public void mettreAJour() {
        // Décrémente l'invincibilité si active
        if (this.framesInvincibilite > 0) {
            this.framesInvincibilite--;
        }

        // Décrémente l'aimant si actif
        if (this.framesAimant > 0) {
            this.framesAimant--;
        }

        // Gravité : augmente la vitesse vers le bas, puis déplace y
        double gravite = 0.5;
        this.vitesseY = this.vitesseY + gravite;
        this.y = this.y + this.vitesseY;
    }

    // Retire 1 vie si vies > 0
    public void perdreVie() {
        if (this.vies > 0) {
            this.vies = this.vies - 1;
        }
    }

    // Ajoute "quantite" pièces si la quantité est positive
    public void gagnerPieces(int quantite) {
        if (quantite > 0) {
            this.pieces = this.pieces + quantite;
        }
    }

    // Dessine l'oiseau (bec, corps, aile, œil et éventuel halo de bouclier)
    public void dessiner(Graphics g) {
        // Clignotement pendant l'invincibilité : on saute le dessin une fois sur deux
        if (estInvincible() && (this.framesInvincibilite / 4) % 2 == 0) {
            return;
        }

        // Convertit les coordonnées double en entiers pour le dessin pixel
        int px = (int) this.x;
        int py = (int) this.y;

        // 1. Bec orange orienté vers la droite
        int[] becX = { px + this.largeur - 3, px + this.largeur + 8, px + this.largeur - 3 };
        int[] becY = { py + 8, py + 12, py + 16 };
        Polygon bec = new Polygon(becX, becY, 3);

        g.setColor(new Color(255, 140, 0));
        g.fillPolygon(bec);
        g.setColor(Color.BLACK);
        g.drawPolygon(bec);

        // 2. Corps de l'oiseau
        if (estInvincible()) {
            g.setColor(new Color(255, 240, 120));
        } else {
            g.setColor(Color.YELLOW);
        }
        g.fillOval(px, py, this.largeur, this.hauteur);

        g.setColor(Color.BLACK);
        g.drawOval(px, py, this.largeur, this.hauteur);

        // 3. Petite aile qui réagit au mouvement vertical
        int decalageAileY = 0;
        if (this.vitesseY < -1.0) {
            decalageAileY = -3;
        } else {
            if (this.vitesseY > 2.0) {
                decalageAileY = 2;
            }
        }
        g.setColor(new Color(245, 200, 30));
        g.fillOval(px + 6, py + 9 + decalageAileY, 12, 8);
        g.setColor(Color.BLACK);
        g.drawOval(px + 6, py + 9 + decalageAileY, 12, 8);

        // 4. Œil blanc et pupille noire
        g.setColor(Color.WHITE);
        g.fillOval(px + this.largeur - 13, py + 4, 8, 8);
        g.setColor(Color.BLACK);
        g.fillOval(px + this.largeur - 9, py + 6, 3, 4);

        // 5. Cercle bleu autour de l'oiseau lorsque le bouclier est actif
        if (this.aBouclier) {
            if (g instanceof Graphics2D) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setStroke(new BasicStroke(2.0f));
                g2.setColor(new Color(70, 180, 255));
                g2.drawOval(px - 5, py - 5, this.largeur + 10, this.hauteur + 10);
            }
        }
    }
}