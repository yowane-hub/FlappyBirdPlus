# 🐤 Flappy Bird+

Un clone enrichi de **Flappy Bird** développé en **Java** (Swing / AWT), sans aucune bibliothèque externe.
En plus du gameplay classique, le jeu ajoute des **niveaux thématiques**, des **bonus**, des **pièces**, des **combats de boss** et un **système de sauvegarde**.

> Projet réalisé dans un cadre d'apprentissage de la **programmation orientée objet** (héritage, classes abstraites, encapsulation, polymorphisme).

---

## ✨ Fonctionnalités

- 🎮 Gameplay Flappy Bird avec physique (gravité, saut) à ~60 images par seconde
- 🌍 **5 niveaux thématiques** + un **mode sans fin** progressif
- 👾 **Combat de boss** à la fin de chaque niveau (barre de vie, projectiles)
- 🎁 **3 bonus** : Bouclier, Aimant à pièces, Ralentissement
- 🪙 Pièces à ramasser, utilisables pour **continuer après un Game Over**
- ⭐ « Passage parfait » : **+2 points** si vous passez près du centre du trou
- ❤️ 3 vies avec invincibilité temporaire après un choc
- 💾 Sauvegarde automatique du **meilleur score** et du **total de pièces**
- ⏸️ Pause avec compte à rebours 3-2-1

---

## 🕹️ Contrôles

| Touche / action | Effet |
|---|---|
| `Espace` ou clic gauche | Sauter / démarrer la partie |
| `P` ou `Échap` | Pause / reprise (compte à rebours 3-2-1) |
| `S` | Sauvegarde manuelle |
| `C` (Game Over) | Continuer en dépensant **20 pièces** |
| `R` ou `Espace` (Game Over) | Rejouer |

### Les bonus

| Lettre | Bonus | Effet |
|---|---|---|
| 🔵 **B** | Bouclier | Absorbe un choc et donne 2 s d'invincibilité |
| 🟣 **A** | Aimant | Attire les pièces pendant ~5 s |
| 🟢 **R** | Ralentissement | Ralentit temporairement le défilement |

### Les niveaux

| Niveau | Décor | Tuyaux avant le boss | Vitesse | Écart du trou |
|---|---|---|---|---|
| 1 | Plaine ensoleillée | 4 | 2.0 | 200 px |
| 2 | Coucher de soleil | 15 | 2.3 | 140 px |
| 3 | Nuit étoilée | 20 | 2.6 | 130 px |
| 4 | Montagne neigeuse | 25 | 2.9 | 120 px |
| 5 | Volcan | 30 | 3.2 | 110 px |
| 6+ | Mode sans fin | 20 | 3.5 → 4.0 | 105 → 95 px |

---

## 🚀 Lancer le jeu sur votre PC

### 1. Prérequis

Il faut uniquement un **JDK (Java Development Kit) version 11 ou supérieure**.

Vérifiez si Java est déjà installé :

```bash
java -version
javac -version
```

Sinon, installez-le :

| Système | Commande / lien |
|---|---|
| **Linux (Debian, Ubuntu, Kali…)** | `sudo apt update && sudo apt install default-jdk` |
| **Linux (Fedora)** | `sudo dnf install java-latest-openjdk-devel` |
| **macOS** | `brew install openjdk` |
| **Windows** | Télécharger un JDK sur [adoptium.net](https://adoptium.net) |

### 2. Récupérer le projet

```bash
git clone https://github.com/VOTRE_PSEUDO/flappy_bird.git
cd flappy_bird
```

Ou téléchargez le ZIP via le bouton vert **Code → Download ZIP** sur GitHub, puis décompressez-le.

### 3. Compiler et lancer

Depuis le dossier du projet (celui qui contient les fichiers `.java`) :

```bash
javac *.java
java PanneauJeu
```

> Le point d'entrée du jeu (`main`) se trouve dans `PanneauJeu.java`.

Sous **Windows** (invite de commandes ou PowerShell), les deux commandes sont identiques.

### 4. (Optionnel) Créer un fichier JAR exécutable

```bash
javac *.java
printf "Main-Class: PanneauJeu\n" > manifest.txt
jar cfm FlappyBirdPlus.jar manifest.txt *.class
java -jar FlappyBirdPlus.jar
```

---

## 🗂️ Structure du projet

```
flappy_bird/
├── ObjetJeu.java                 # Classe abstraite parente (position, taille, hitbox)
├── Oiseau.java                   # Le joueur : physique, vies, pièces, bonus
├── PaireTuyaux.java              # Obstacle : tuyau haut + tuyau bas + pièce
├── Bonus.java                    # Power-ups flottants (bouclier, aimant, ralentissement)
├── Boss.java                     # Ennemi de fin de niveau
├── Projectile.java               # Boules d'énergie tirées par le boss
├── Niveau.java                   # Configuration d'un niveau (décor, vitesse, difficulté)
├── GestionnaireSauvegarde.java   # Lecture / écriture du fichier de sauvegarde
├── PanneauJeu.java               # Boucle de jeu, entrées clavier/souris, affichage, main()
└── README.md
```

---

## 🧠 Explication du code

### Architecture orientée objet

```
                    ObjetJeu  (abstract)
                  x, y, largeur, hauteur
                  getHitbox(), mettreAJour()
                          ▲
      ┌─────────┬─────────┼──────────┬────────────┐
   Oiseau     Boss     Bonus     Projectile
```

Toutes les entités mobiles **héritent** de `ObjetJeu`, qui fournit la position, la taille et la **hitbox** (un `Rectangle` utilisé pour détecter les collisions). La méthode abstraite `mettreAJour()` oblige chaque sous-classe à définir son propre comportement : c'est le **polymorphisme**.

### Rôle de chaque classe

| Classe | Rôle |
|---|---|
| **`ObjetJeu`** | Classe abstraite. Contient les attributs communs (`x`, `y`, `largeur`, `hauteur`), `getHitbox()` et la méthode abstraite `mettreAJour()`. |
| **`Oiseau`** | Gère la gravité (`+0.5` par frame), le saut (`vitesseY = -8`), les 3 vies, les pièces, l'invincibilité (120 frames ≈ 2 s), le bouclier et l'aimant (300 frames ≈ 5 s). Dessine l'oiseau avec une aile animée. |
| **`PaireTuyaux`** | Un obstacle complet : deux hitbox (haut et bas), une pièce au centre du trou, et `calculerPointsPassage()` qui rend 2 points si l'oiseau passe à moins de 18 px du centre du trou. |
| **`Bonus`** | Power-up qui avance vers la gauche en ondulant grâce à `Math.sin()`. Son apparence dépend de son `TypeBonus` (enum). |
| **`Boss`** | Monte et descend entre deux limites, tire à intervalle régulier. Plus le niveau est élevé, plus il a de PV (`3 + niveau`), bouge et tire vite. |
| **`Projectile`** | Boule d'énergie qui se déplace vers la gauche ; supprimée quand elle sort de l'écran (`estHorsEcran()`). |
| **`Niveau`** | Contient les paramètres d'un niveau (couleurs, vitesse, écart, nombre de tuyaux). La méthode statique `pourNumero(n)` agit comme une **fabrique** (*factory*). |
| **`GestionnaireSauvegarde`** | Lit et écrit `sauvegarde_flappy.txt` avec `BufferedReader` / `FileWriter`. Gère les erreurs (fichier absent ou corrompu → valeurs à 0). |
| **`PanneauJeu`** | Cœur du jeu : hérite de `JPanel`, implémente `ActionListener`, gère la boucle, les entrées, les collisions et tout l'affichage. |

### La boucle de jeu

Un `javax.swing.Timer` appelle `actionPerformed` environ toutes les **16 ms (~60 FPS)**. À chaque tick :

1. Mise à jour de l'oiseau, des tuyaux, des bonus, du boss et des projectiles
2. Détection des collisions (`Rectangle.intersects`)
3. Mise à jour du score, des pièces et des messages
4. `repaint()` pour redessiner l'écran

### Machine à états

Le jeu utilise une énumération `EtatPartie` :

```
PRET ──(Espace)──► JEU ◄──(P / Échap)──► PAUSE
                    │
              (plus de vies)
                    ▼
                GAME_OVER ──(R / Espace)──► PRET
                    │
                 (C : 20 pièces)
                    └──────────────────────► JEU
```

### Détection des collisions

Chaque objet expose une `Rectangle` via `getHitbox()`. Une collision est détectée avec :

```java
oiseau.getHitbox().intersects(tuyau.getHitboxHaut())
```

### Sauvegarde

Le fichier `sauvegarde_flappy.txt` est créé à côté du jeu, dans un format lisible :

```
Meilleur score : 74
Total pieces : 68
```

Il est chargé au démarrage et écrit à la fin d'une partie ou en appuyant sur `S`.

### Concepts Java utilisés

- Héritage, classes abstraites, `@Override`, polymorphisme
- Encapsulation (attributs `private` / `protected` + accesseurs)
- Énumérations (`TypeBonus`, `EtatPartie`)
- Collections (`ArrayList`)
- Swing / AWT : `JFrame`, `JPanel`, `Graphics`, `Timer`, `KeyAdapter`, `MouseAdapter`
- Entrées / sorties de fichiers avec `try-with-resources`

---

## 🔧 Pistes d'amélioration

- [ ] Ajouter des effets sonores et de la musique
- [ ] Menu principal et boutique de skins
- [ ] Classement des meilleurs scores
- [ ] Passage à un système de build (Maven / Gradle)

---

## 👤 Auteur

Projet développé par **VOTRE NOM** — [@VOTRE_PSEUDO](https://github.com/VOTRE_PSEUDO)

## 📄 Licence

Ce projet est distribué sous licence **MIT**. Voir le fichier `LICENSE`.
