import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Random;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;

// PanneauJeu coordonne l'affichage, les entrées, les niveaux et le combat contre le boss
public class PanneauJeu extends JPanel implements ActionListener {

    public static final int LARGEUR_ECRAN = 480;
    public static final int HAUTEUR_ECRAN = 640;
    public static final int HAUTEUR_SOL = 100;
    public static final int COUT_CONTINUER = 20;

    private enum EtatPartie {
        PRET,
        JEU,
        PAUSE,
        GAME_OVER
    }

    private EtatPartie etat;
    private Niveau niveauActuel;
    private int tuyauxPassesNiveau;

    // Variables dédiées au combat de fin de niveau contre le boss
    private boolean combatBoss;
    private Boss bossActuel;
    private ArrayList<Projectile> projectiles;

    private Oiseau oiseau;
    private ArrayList<PaireTuyaux> tuyaux;
    private Random random;

    private double solX;
    private int score;
    private int meilleurScore;
    private int piecesGagneesPartie;

    private boolean repriseEnCours;
    private int framesCompteRebours;

    private String dernierBonusTexte;
    private int compteurMessageBonus;

    private Rectangle boutonContinuer;
    private Rectangle boutonRejouer;

    private Timer boucleJeu;

    public PanneauJeu() {
        this.random = new Random();
        this.tuyaux = new ArrayList<>();
        this.projectiles = new ArrayList<>();
        this.meilleurScore = 0;

        this.boutonContinuer = new Rectangle(115, 415, 250, 44);
        this.boutonRejouer = new Rectangle(115, 470, 250, 44);

        demarrerNouvellePartie();

        setFocusable(true);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();

                if (code == KeyEvent.VK_SPACE) {
                    if (etat == EtatPartie.GAME_OVER) {
                        demarrerNouvellePartie();
                    } else {
                        if (!repriseEnCours) {
                            actionSautOuDemarrage();
                        }
                    }
                } else if (code == KeyEvent.VK_P || code == KeyEvent.VK_ESCAPE) {
                    basculerPause();
                } else if (code == KeyEvent.VK_C && etat == EtatPartie.GAME_OVER) {
                    tenterContinuerAvecPieces();
                } else if (code == KeyEvent.VK_R && etat == EtatPartie.GAME_OVER) {
                    demarrerNouvellePartie();
                }
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int mx = e.getX();
                int my = e.getY();

                if (etat == EtatPartie.GAME_OVER) {
                    if (boutonContinuer.contains(mx, my)) {
                        tenterContinuerAvecPieces();
                    } else {
                        if (boutonRejouer.contains(mx, my)) {
                            demarrerNouvellePartie();
                        }
                    }
                } else {
                    if (!repriseEnCours) {
                        actionSautOuDemarrage();
                    }
                }
            }
        });

        this.boucleJeu = new Timer(16, this);
        this.boucleJeu.start();
    }

    // Initialise une nouvelle partie au Niveau 1 sans boss actif
    private void demarrerNouvellePartie() {
        this.niveauActuel = Niveau.pourNumero(1);
        this.tuyauxPassesNiveau = 0;
        this.combatBoss = false;
        this.bossActuel = null;
        this.projectiles.clear();

        this.oiseau = new Oiseau(110.0, 250.0);
        this.oiseau.reinitialiserPourNouvellePartie(110.0, 250.0);

        this.tuyaux.clear();
        this.solX = 0.0;
        this.score = 0;
        this.piecesGagneesPartie = 0;

        this.repriseEnCours = false;
        this.framesCompteRebours = 0;
        this.dernierBonusTexte = "";
        this.compteurMessageBonus = 0;
        this.etat = EtatPartie.PRET;

        for (int i = 0; i < 3; i++) {
            ajouterNouvellePaire(LARGEUR_ECRAN + i * 220);
        }
    }

    // Lance l'affrontement contre le boss du niveau actuel
    private void démarrerCombatBoss() {
        this.combatBoss = true;
        this.tuyaux.clear(); // On vide les tuyaux pendant le combat contre le boss
        this.projectiles.clear();
        int hauteurZoneJeu = HAUTEUR_ECRAN - HAUTEUR_SOL;
        this.bossActuel = new Boss(this.niveauActuel.getNumero(), hauteurZoneJeu);

        this.dernierBonusTexte = "ALERTE BOSS ! Esquivez ses tirs !";
        this.compteurMessageBonus = 75;
    }

    // Passe au niveau suivant et réinitialise l'état du boss
    private void passerAuNiveauSuivant() {
        int prochainNumero = this.niveauActuel.getNumero() + 1;
        this.niveauActuel = Niveau.pourNumero(prochainNumero);
        this.tuyauxPassesNiveau = 0;
        this.combatBoss = false;
        this.bossActuel = null;
        this.projectiles.clear();

        // Recrée les tuyaux du nouveau niveau
        for (int i = 0; i < 3; i++) {
            ajouterNouvellePaire(LARGEUR_ECRAN + i * 220);
        }

        this.dernierBonusTexte = "Niveau " + this.niveauActuel.getNumero() + " : " + this.niveauActuel.getNomDecor();
        this.compteurMessageBonus = 75;
    }

    private void tenterContinuerAvecPieces() {
        if (this.oiseau.depenserPieces(COUT_CONTINUER)) {
            this.oiseau.recupererVie();
            this.oiseau.replacerApresChoc(110.0, 230.0);
            this.oiseau.activerInvincibiliteDeuxSecondes();

            this.projectiles.clear();
            if (!this.combatBoss) {
                this.tuyaux.clear();
                for (int i = 0; i < 3; i++) {
                    ajouterNouvellePaire(LARGEUR_ECRAN + i * 220);
                }
            }

            this.etat = EtatPartie.JEU;
            this.dernierBonusTexte = "1 Vie recuperee !";
            this.compteurMessageBonus = 45;
        } else {
            this.dernierBonusTexte = "Pas assez de pieces (20 requis)";
            this.compteurMessageBonus = 50;
        }
    }

    private void basculerPause() {
        if (this.etat == EtatPartie.JEU && !this.repriseEnCours) {
            this.etat = EtatPartie.PAUSE;
        } else {
            if (this.etat == EtatPartie.PAUSE && !this.repriseEnCours) {
                this.repriseEnCours = true;
                this.framesCompteRebours = 180;
            }
        }
    }

    private void ajouterNouvellePaire(double positionX) {
        int hauteurZoneJeu = HAUTEUR_ECRAN - HAUTEUR_SOL;
        int ecartTrou = this.niveauActuel.getEcartTrou();
        int margeHautBas = 60;

        int minHaut = margeHautBas;
        int maxHaut = hauteurZoneJeu - ecartTrou - margeHautBas;
        int amplitude = Math.max(1, maxHaut - minHaut + 1);
        int hauteurTuyauHaut = minHaut + this.random.nextInt(amplitude);

        double vitesseTuyau = this.niveauActuel.getVitesse();
        boolean avecPiece = this.random.nextInt(100) < 65;

        PaireTuyaux paire = new PaireTuyaux(
            positionX,
            64,
            hauteurTuyauHaut,
            ecartTrou,
            hauteurZoneJeu,
            vitesseTuyau,
            avecPiece
        );
        this.tuyaux.add(paire);
    }

    private void actionSautOuDemarrage() {
        if (this.etat == EtatPartie.PRET) {
            this.etat = EtatPartie.JEU;
        }
        if (this.etat == EtatPartie.JEU) {
            this.oiseau.flap();
        }
    }

    private void gererChoc() {
        this.oiseau.perdreVie();

        if (this.score > this.meilleurScore) {
            this.meilleurScore = this.score;
        }

        if (this.oiseau.getVies() <= 0) {
            this.etat = EtatPartie.GAME_OVER;
            return;
        }

        this.oiseau.activerInvincibiliteDeuxSecondes();
        this.oiseau.replacerApresChoc(110.0, 230.0);
        this.dernierBonusTexte = "Choc ! Invincible 2s";
        this.compteurMessageBonus = 50;
    }

    private String obtenirMedaille(int scoreFinal) {
        if (scoreFinal >= 100) {
            return "PLATINE";
        } else {
            if (scoreFinal >= 50) {
                return "OR";
            } else {
                if (scoreFinal >= 25) {
                    return "ARGENT";
                } else {
                    if (scoreFinal >= 10) {
                        return "BRONZE";
                    } else {
                        return "AUCUNE";
                    }
                }
            }
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (this.repriseEnCours) {
            this.framesCompteRebours--;
            if (this.framesCompteRebours <= 0) {
                this.repriseEnCours = false;
                this.etat = EtatPartie.JEU;
            }
            repaint();
            return;
        }

        if (this.etat == EtatPartie.PAUSE || this.etat == EtatPartie.GAME_OVER) {
            repaint();
            return;
        }

        double vitesseSol = this.niveauActuel.getVitesse();
        this.solX = this.solX - vitesseSol;
        if (this.solX <= -24) {
            this.solX = 0.0;
        }

        if (this.compteurMessageBonus > 0) {
            this.compteurMessageBonus--;
            if (this.compteurMessageBonus == 0) {
                this.dernierBonusTexte = "";
            }
        }

        if (this.etat == EtatPartie.JEU) {
            this.oiseau.mettreAJour();
            Rectangle oiseauBox = this.oiseau.getHitbox();

            // --- MODE COMBAT CONTRE LE BOSS ---
            if (this.combatBoss && this.bossActuel != null) {
                this.bossActuel.mettreAJour();

                // Le boss tire un projectile lorsque son délai est écoulé
                if (this.bossActuel.peutTirer()) {
                    this.projectiles.add(this.bossActuel.creerProjectile());
                }

                // Mise à jour des projectiles de la fin vers le début
                for (int i = this.projectiles.size() - 1; i >= 0; i--) {
                    Projectile proj = this.projectiles.get(i);
                    proj.mettreAJour();

                    // Collision projectile <-> oiseau
                    if (!this.oiseau.estInvincible() && oiseauBox.intersects(proj.getHitbox())) {
                        this.projectiles.remove(i);
                        gererChoc();
                        break;
                    }

                    // Si le projectile dépasse l'oiseau sans le toucher, l'esquive blesse le boss !
                    if ((proj.getX() + proj.getLargeur()) < this.oiseau.getX()) {
                        this.bossActuel.subirDegats(1);
                        this.score = this.score + 2;
                        if (this.score > this.meilleurScore) {
                            this.meilleurScore = this.score;
                        }
                        this.projectiles.remove(i);

                        if (this.bossActuel.estVaincu()) {
                            this.score = this.score + 10;
                            if (this.score > this.meilleurScore) {
                                this.meilleurScore = this.score;
                            }
                            this.oiseau.gagnerPieces(3);
                            this.piecesGagneesPartie = this.piecesGagneesPartie + 3;
                            passerAuNiveauSuivant();
                            break;
                        }
                    } else {
                        if (proj.estHorsEcran()) {
                            this.projectiles.remove(i);
                        }
                    }
                }
            } else {
                // --- MODE TUYAUX NORMAL ---
                for (int i = 0; i < this.tuyaux.size(); i++) {
                    PaireTuyaux paire = this.tuyaux.get(i);
                    paire.mettreAJour();

                    Rectangle pieceBox = paire.getHitboxPiece();
                    if (!pieceBox.isEmpty() && oiseauBox.intersects(pieceBox)) {
                        paire.ramasserPiece();
                        this.oiseau.gagnerPieces(1);
                        this.piecesGagneesPartie++;
                        this.dernierBonusTexte = "+1 Piece !";
                        this.compteurMessageBonus = 35;
                    }

                    boolean depasseTuyau = (paire.getX() + paire.getLargeurTuyau()) < this.oiseau.getX();
                    if (!paire.isPointAttribue() && depasseTuyau) {
                        paire.marquerPointAttribue();

                        int pointsGagnes = paire.calculerPointsPassage(this.oiseau);
                        this.score = this.score + pointsGagnes;

                        if (this.score > this.meilleurScore) {
                            this.meilleurScore = this.score;
                        }

                        if (pointsGagnes == 2) {
                            this.dernierBonusTexte = "Parfait ! +2";
                            this.compteurMessageBonus = 45;
                        }

                        this.tuyauxPassesNiveau++;
                        if (this.tuyauxPassesNiveau >= this.niveauActuel.getTuyauxObjectif()) {
                            démarrerCombatBoss();
                            break;
                        }
                    }

                    boolean toucheTuyau = oiseauBox.intersects(paire.getHitboxHaut())
                        || oiseauBox.intersects(paire.getHitboxBas());
                    if (!this.oiseau.estInvincible() && toucheTuyau) {
                        gererChoc();
                        break;
                    }
                }

                if (!this.tuyaux.isEmpty()) {
                    PaireTuyaux premierePaire = this.tuyaux.get(0);
                    if ((premierePaire.getX() + premierePaire.getLargeurTuyau()) < 0) {
                        this.tuyaux.remove(0);
                        double dernierX = this.tuyaux.get(this.tuyaux.size() - 1).getX();
                        ajouterNouvellePaire(dernierX + 220);
                    }
                }
            }

            // Collisions plafond et sol (valables en mode tuyaux et en mode boss)
            int limiteSolY = HAUTEUR_ECRAN - HAUTEUR_SOL - this.oiseau.getHauteur();
            if (this.oiseau.getY() < 0) {
                this.oiseau.replacerApresChoc(this.oiseau.getX(), 0.0);
                if (!this.oiseau.estInvincible()) {
                    gererChoc();
                }
            } else {
                if (this.oiseau.getY() >= limiteSolY) {
                    this.oiseau.replacerApresChoc(this.oiseau.getX(), limiteSolY);
                    if (!this.oiseau.estInvincible()) {
                        gererChoc();
                    }
                }
            }
        }

        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        int ySol = HAUTEUR_ECRAN - HAUTEUR_SOL;

        // 1. Ciel
        g.setColor(this.niveauActuel.getCouleurCiel());
        g.fillRect(0, 0, LARGEUR_ECRAN, ySol);

        // 2. Tuyaux ou Boss + Projectiles
        for (PaireTuyaux paire : this.tuyaux) {
            paire.dessiner(g);
        }

        if (this.combatBoss && this.bossActuel != null) {
            this.bossActuel.dessiner(g);
        }

        for (Projectile proj : this.projectiles) {
            proj.dessiner(g);
        }

        // 3. Sol
        g.setColor(this.niveauActuel.getCouleurSol());
        g.fillRect(0, ySol, LARGEUR_ECRAN, HAUTEUR_SOL);

        g.setColor(this.niveauActuel.getCouleurHerbe());
        g.fillRect(0, ySol, LARGEUR_ECRAN, 18);

        g.setColor(this.niveauActuel.getCouleurHerbe().darker());
        for (int x = (int) this.solX; x < LARGEUR_ECRAN + 24; x += 24) {
            g.fillRect(x, ySol, 10, 18);
        }

        // 4. Oiseau
        this.oiseau.dessiner(g);

        // 5. HUD
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        g.drawString(String.valueOf(this.score), LARGEUR_ECRAN / 2 - 15, 55);

        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        StringBuilder coeurs = new StringBuilder("Vies : ");
        for (int i = 0; i < 3; i++) {
            if (i < this.oiseau.getVies()) {
                coeurs.append("♥ ");
            } else {
                coeurs.append("♡ ");
            }
        }
        g.drawString(coeurs.toString(), 20, 35);
        g.drawString("Pieces : " + this.oiseau.getPieces(), 20, 58);

        g.drawString("NIV " + this.niveauActuel.getNumero(), LARGEUR_ECRAN - 95, 35);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        if (this.combatBoss && this.bossActuel != null) {
            g.drawString("Boss PV : " + this.bossActuel.getPvActuels() + "/" + this.bossActuel.getPvMax(), LARGEUR_ECRAN - 125, 55);
        } else {
            g.drawString(
                this.tuyauxPassesNiveau + "/" + this.niveauActuel.getTuyauxObjectif() + " tuyaux",
                LARGEUR_ECRAN - 115,
                55
            );
        }

        if (!this.dernierBonusTexte.isEmpty()) {
            g.setColor(new Color(255, 245, 120));
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.drawString(this.dernierBonusTexte, 75, 92);
        }

        // 6. Écran "Prêt ?"
        if (this.etat == EtatPartie.PRET) {
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 26));
            g.drawString("Pret ? (Espace ou Clic)", 88, 185);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString(this.niveauActuel.getNomDecor() + " | Pause : P", 118, 212);
        }

        // 7. Pause / Reprise 3-2-1
        if (this.etat == EtatPartie.PAUSE) {
            g.setColor(new Color(0, 0, 0, 140));
            g.fillRect(0, 0, LARGEUR_ECRAN, HAUTEUR_ECRAN);

            g.setColor(Color.WHITE);
            if (this.repriseEnCours) {
                int chiffre = Math.max(1, (this.framesCompteRebours + 59) / 60);
                g.setFont(new Font("SansSerif", Font.BOLD, 56));
                g.drawString(String.valueOf(chiffre), LARGEUR_ECRAN / 2 - 18, 290);
                g.setFont(new Font("SansSerif", Font.PLAIN, 18));
                g.drawString("Reprise...", LARGEUR_ECRAN / 2 - 42, 330);
            } else {
                g.setFont(new Font("SansSerif", Font.BOLD, 34));
                g.drawString("PAUSE", LARGEUR_ECRAN / 2 - 62, 260);
                g.setFont(new Font("SansSerif", Font.PLAIN, 18));
                g.drawString("Appuyez sur P pour reprendre (3-2-1)", 85, 305);
            }
        }

        // 8. Écran Game Over
        if (this.etat == EtatPartie.GAME_OVER) {
            g.setColor(new Color(0, 0, 0, 165));
            g.fillRect(0, 0, LARGEUR_ECRAN, HAUTEUR_ECRAN);

            g.setColor(new Color(245, 232, 190));
            g.fillRoundRect(75, 140, 330, 395, 20, 20);
            g.setColor(new Color(120, 85, 40));
            g.drawRoundRect(75, 140, 330, 395, 20, 20);

            g.setColor(new Color(190, 40, 40));
            g.setFont(new Font("SansSerif", Font.BOLD, 32));
            g.drawString("GAME OVER", 145, 190);

            g.setColor(Color.DARK_GRAY);
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.drawString("Score : " + this.score, 110, 240);
            g.drawString("Meilleur : " + this.meilleurScore, 110, 272);
            g.drawString("Medaille : " + obtenirMedaille(this.score), 110, 304);
            g.drawString("Pieces gagnees : +" + this.piecesGagneesPartie, 110, 336);

            if (this.oiseau.getPieces() >= COUT_CONTINUER) {
                g.setColor(new Color(235, 165, 25));
            } else {
                g.setColor(Color.GRAY);
            }
            g.fillRoundRect(boutonContinuer.x, boutonContinuer.y, boutonContinuer.width, boutonContinuer.height, 10, 10);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 17));
            g.drawString("Continuer (" + COUT_CONTINUER + " pieces) [C]", 128, 443);

            g.setColor(new Color(76, 175, 80));
            g.fillRoundRect(boutonRejouer.x, boutonRejouer.y, boutonRejouer.width, boutonRejouer.height, 10, 10);
            g.setColor(Color.WHITE);
            g.drawString("Rejouer [Espace / R]", 152, 498);
        }
    }

    public static void main(String[] args) {
        JFrame fenetre = new JFrame("Flappy Bird+ - Jour 8");
        fenetre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fenetre.setResizable(false);

        PanneauJeu panneau = new PanneauJeu();
        panneau.setPreferredSize(new Dimension(LARGEUR_ECRAN, HAUTEUR_ECRAN));

        fenetre.add(panneau);
        fenetre.pack();
        fenetre.setLocationRelativeTo(null);
        fenetre.setVisible(true);
        panneau.requestFocusInWindow();
    }
}