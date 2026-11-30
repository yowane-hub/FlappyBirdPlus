import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;

// Bonus hérite de ObjetJeu : représente un power-up flottant qui avance vers la gauche
public class Bonus extends ObjetJeu {

    public enum TypeBonus {
        BOUCLIER,
        AIMANT,
        RALENTISSEMENT
    }

    private TypeBonus type;
    private double vitesseX;
    private int angleFlottement; // Sert à faire onduler légèrement le bonus verticalement
    private double yBase;

    public Bonus(TypeBonus type, double x, double y, double vitesseX) {
        // Taille 24x24 pixels
        super(x, y, 24, 24);
        this.type = type;
        this.vitesseX = vitesseX;
        this.yBase = y;
        this.angleFlottement = 0;
    }

    public TypeBonus getType() {
        return this.type;
    }

    // Déplace le bonus vers la gauche et lui donne une légère oscillation verticale
    @Override
    public void mettreAJour() {
        this.x = this.x - this.vitesseX;
        this.angleFlottement = this.angleFlottement + 6;
        double onde = Math.sin(Math.toRadians(this.angleFlottement)) * 4.0;
        this.y = this.yBase + onde;
    }

    public boolean estHorsEcran() {
        return (this.x + this.largeur) < 0;
    }

    // Dessine le bonus avec une couleur et une lettre distinctives selon son type
    public void dessiner(Graphics g) {
        int px = (int) this.x;
        int py = (int) this.y;

        Color couleurFond;
        String lettre;

        if (this.type == TypeBonus.BOUCLIER) {
            couleurFond = new Color(50, 150, 255);
            lettre = "B";
        } else {
            if (this.type == TypeBonus.AIMANT) {
                couleurFond = new Color(215, 70, 180);
                lettre = "A";
            } else {
                couleurFond = new Color(45, 200, 175);
                lettre = "R";
            }
        }

        g.setColor(couleurFond);
        g.fillOval(px, py, this.largeur, this.hauteur);

        g.setColor(Color.BLACK);
        g.drawOval(px, py, this.largeur, this.hauteur);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString(lettre, px + 7, py + 17);
    }
}