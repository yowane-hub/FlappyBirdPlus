import java.awt.Color;
import java.awt.Graphics;

// Projectile hérite de ObjetJeu : il possède x, y, largeur, hauteur et getHitbox()
public class Projectile extends ObjetJeu {

    // Vitesse horizontale du projectile vers la gauche
    private double vitesseX;

    public Projectile(double x, double y, double vitesseX) {
        // Taille du projectile : 18x12 pixels
        super(x, y, 18, 12);
        this.vitesseX = vitesseX;
    }

    // Déplace le projectile vers la gauche de l'écran
    @Override
    public void mettreAJour() {
        this.x = this.x - this.vitesseX;
    }

    // Indique si le projectile est complètement sorti à gauche de l'écran
    public boolean estHorsEcran() {
        return (this.x + this.largeur) < 0;
    }

    // Dessine une boule d'énergie rouge/orange avec contour sombre
    public void dessiner(Graphics g) {
        int px = (int) this.x;
        int py = (int) this.y;

        g.setColor(new Color(255, 85, 35));
        g.fillOval(px, py, this.largeur, this.hauteur);

        g.setColor(new Color(140, 20, 10));
        g.drawOval(px, py, this.largeur, this.hauteur);
    }
}