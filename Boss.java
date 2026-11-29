import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Polygon;

// Boss hérite de ObjetJeu : représente l'ennemi à vaincre à la fin d'un niveau
public class Boss extends ObjetJeu {

    private int numeroNiveau;
    private int pvMax;
    private int pvActuels;
    private double vitesseY;
    private int directionY;       // 1 = descend, -1 = monte
    private int limiteMinY;
    private int limiteMaxY;

    // Compteur en frames avant le prochain tir (ex. 75 frames ≈ 1,25 seconde)
    private int framesAvantTir;
    private int intervalleTir;

    public Boss(int numeroNiveau, int hauteurZoneJeu) {
        // Placé à droite de l'écran (x = 375), taille 68x68 pixels
        super(375.0, 180.0, 68, 68);

        this.numeroNiveau = numeroNiveau;
        // Plus le niveau est élevé, plus le boss a de points de vie (ex. 4 PV au niveau 1)
        this.pvMax = 3 + numeroNiveau;
        this.pvActuels = this.pvMax;

        this.vitesseY = 1.6 + (numeroNiveau * 0.25);
        this.directionY = 1;
        this.limiteMinY = 55;
        this.limiteMaxY = hauteurZoneJeu - this.hauteur - 35;

        this.intervalleTir = Math.max(42, 80 - (numeroNiveau * 5));
        this.framesAvantTir = 45;
    }

    public int getPvActuels() {
        return this.pvActuels;
    }

    public int getPvMax() {
        return this.pvMax;
    }

    public boolean estVaincu() {
        return this.pvActuels <= 0;
    }

    // Inflige des dégâts au boss (sans passer sous 0)
    public void subirDegats(int degats) {
        if (degats > 0) {
            this.pvActuels = this.pvActuels - degats;
            if (this.pvActuels < 0) {
                this.pvActuels = 0;
            }
        }
    }

    // Déplace le boss de haut en bas dans la zone de jeu
    @Override
    public void mettreAJour() {
        this.y = this.y + (this.vitesseY * this.directionY);

        if (this.y >= this.limiteMaxY) {
            this.y = this.limiteMaxY;
            this.directionY = -1;
        } else {
            if (this.y <= this.limiteMinY) {
                this.y = this.limiteMinY;
                this.directionY = 1;
            }
        }

        if (this.framesAvantTir > 0) {
            this.framesAvantTir--;
        }
    }

    // Indique s'il est temps pour le boss de lancer un projectile
    public boolean peutTirer() {
        return this.framesAvantTir <= 0;
    }

    // Réinitialise le délai après un tir et crée un nouveau projectile
    public Projectile creerProjectile() {
        this.framesAvantTir = this.intervalleTir;
        double departX = this.x - 18;
        double departY = this.y + (this.hauteur / 2.0) - 6;
        double vitesseBalle = 4.0 + (this.numeroNiveau * 0.35);
        return new Projectile(departX, departY, vitesseBalle);
    }

    // Dessine le boss, son visage/œil et sa barre de vie au-dessus de sa tête
    public void dessiner(Graphics g) {
        int px = (int) this.x;
        int py = (int) this.y;

        // 1. Bec / museau pointé vers la gauche (vers l'oiseau du joueur)
        int[] becX = { px + 4, px - 14, px + 4 };
        int[] becY = { py + 24, py + 32, py + 40 };
        Polygon becBoss = new Polygon(becX, becY, 3);

        g.setColor(new Color(255, 165, 0));
        g.fillPolygon(becBoss);
        g.setColor(Color.BLACK);
        g.drawPolygon(becBoss);

        //  Corps ovale du boss-oiseau (plus rond qu'un carré)
        g.setColor(new Color(155, 45, 95));
        g.fillOval(px, py, this.largeur, this.hauteur);

        g.setColor(Color.BLACK);
        g.drawOval(px, py, this.largeur, this.hauteur);

        //  Aile du boss sur le côté droit de son corps
        g.setColor(new Color(120, 30, 72));
        g.fillOval(px + 34, py + 22, 24, 18);
        g.setColor(Color.BLACK);
        g.drawOval(px + 34, py + 22, 24, 18);

        // Œil menaçant tourné vers la gauche (vers l'oiseau)
        g.setColor(Color.WHITE);
        g.fillOval(px + 10, py + 16, 22, 18);
        g.setColor(Color.RED);
        g.fillOval(px + 14, py + 20, 10, 10);

        // Label du boss
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString("BOSS N." + this.numeroNiveau, px - 2, py - 16);

        // Barre de vie au-dessus du boss
        int largeurBarre = this.largeur;
        int hauteurBarre = 8;
        int yBarre = py - 12;

        g.setColor(Color.DARK_GRAY);
        g.fillRect(px, yBarre, largeurBarre, hauteurBarre);

        int largeurVie = 0;
        if (this.pvMax > 0 && this.pvActuels > 0) {
            largeurVie = (int) ((double) this.pvActuels / this.pvMax * largeurBarre);
        }
        g.setColor(new Color(230, 55, 55));
        g.fillRect(px, yBarre, largeurVie, hauteurBarre);

        g.setColor(Color.BLACK);
        g.drawRect(px, yBarre, largeurBarre, hauteurBarre);
    }
}
