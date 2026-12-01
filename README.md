# Pagne du tisserin (kevpagne)

Casse-tête de grilles à indices de lignes et de colonnes (la famille du « nonogramme »). Au bout de
chaque rangée et de chaque colonne, des chiffres : les suites de cases teintes, dans l'ordre, séparées
par au moins un blanc. On touche une case ou on glisse le long d'une ligne pour teindre ; la croix
marque les cases qui restent vides. Quand toutes les lignes sont justes, le motif du pagne se révèle,
prend ses couleurs (indigo d'adire, kente, bogolan, Faso dan fani, ndop, velours du Kasaï) et rejoint
la collection. Tiko le tisserin, petit oiseau d'or au masque noir, tisse et commente.

« Pagne du tisserin » est un nom de travail : le nom public et l'icône restent à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevpagne/releases/latest/download/kevpagne.apk)

## Le parti pris

Le genre est dominé par des jeux bien faits mais plombés par la publicité. Celui-ci est aussi soigné
et plus juste :

- aucune publicité imposée, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- annuler, l'indice et recommencer sont gratuits et sans limite ;
- chaque grille a une solution unique, trouvable ligne par ligne sans jamais deviner (le solveur de
  lignes le prouve pour les 60 pagnes dans les tests) ;
- « sans erreur visible » : aucune marque n'est jugée d'après la solution cachée ; une faute n'est
  montrée que lorsqu'elle se voit sur la grille, avec la ligne en cause (cadre rouge, « ! », phrase qui
  nomme la rangée ou la colonne et ce qui cloche) ;
- l'indice nomme la ligne et la déduction (« Rangée 3 (4 1) : où que tu glisses la longue suite, elle
  recouvre les cases montrées ») et montre les cases sans les poser ;
- la couleur n'est jamais seule : une ligne juste est pâlie et barrée, une ligne fautive porte un « ! »,
  la croix a sa forme ; la palette est vérifiée pour les trois daltonismes.

Contenu : 60 pagnes en 6 ateliers (les 4 premiers apprennent les règles par l'action, une à la fois ;
le premier se gagne en un seul geste), chaque atelier ouvert par un motif figuratif fait main (poisson,
tisserin, nid suspendu, tortue, masque), des pagnes sans fin ensuite, un coffre toutes les 10
victoires, des nouveautés annoncées à l'avance, et un pagne du jour qui fait grandir une série.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, solveur de lignes, générateur de motifs, indices, campagne, sauvegarde, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Les 60 pagnes de la route sont figés dans `core/.../campaign/pagnes` (faits main ou générés puis figés
par l'outil de test `FigerPagnes`, `KEV_FIGER=1`) ; les tests vérifient que chacun se résout ligne par
ligne, sans deviner, et que la difficulté monte.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, boutons d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
