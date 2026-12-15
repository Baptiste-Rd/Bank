# Bank : décisions de produit

Le seul endroit où une décision de produit s'écrit. Baptiste tranche ; Claude prépare. Une
décision « proposée » ne se développe pas. Une décision « prise » se change par une nouvelle
entrée qui cite l'ancienne, jamais en la réécrivant.

Pour répondre : remplace `proposée` par `prise le AAAA-MM-JJ : option X`, et ajoute une ligne si
tu veux nuancer.

## Modèle d'une entrée

```
## Dn · La question, en une ligne
- État : proposée | prise le AAAA-MM-JJ : option X | remplacée par Dm
- Pourquoi maintenant : l'élément du backlog qui attend.
- Option A : ce qu'elle change · gain · coût.
- Option B : ce qu'elle change · gain · coût.
- Recommandation : A ou B, et la raison en une phrase.
- Comment le vérifier : la tâche ou la mesure qui dira si le choix était bon.
```

## D12 · Comment simuler un changement d'enveloppe ?

- État : prise le 2026-12-15 : option A, précisée par Baptiste
- Pourquoi maintenant : E25. « Essayer un plan » ne recalcule pas le mois comme si le changement
  était appliqué.
- Option A, une simulation dans le panneau : chaque enveloppe a un curseur et une saisie précise ;
  un bouton crée une nouvelle enveloppe dans la simulation ; l'épargne voulue, l'épargne prévue par
  mois (« Épargne au rythme habituel » à l'écran), le budget du quotidien et Aujourd'hui se recalculent en direct par les fonctions mêmes de
  l'app (panneau du prototype validé le 2026-12-15, sans le reste du mois) ; « Appliquer »
  enregistre, fermer n'enregistre rien · contenu, sans confusion avec les vrais chiffres.
- Option B, un mode brouillon sur toute l'app · plus complet · risque de confondre réel et simulé.
- Recommandation de Claude : A. Choix de Baptiste : A.
- Comment le vérifier : Baptiste essaie une nouvelle épargne, applique, et retrouve exactement le
  budget du quotidien et Aujourd'hui du panneau sur le Résumé, et l'épargne voulue dans Épargne
  (« Objectif »). L'épargne au rythme habituel n'a pas d'équivalent ailleurs.

## D11 · L'app répond-elle d'abord sur le quotidien ou sur l'épargne de fin de mois ?

- État : prise le 2026-12-15 : option B
- Pourquoi maintenant : Baptiste veut « tout axer sur l'épargne de fin de mois », voir d'abord en
  vert ce qui a été épargné les mois passés, les dépenses en neutre, le rouge pour le seul déficit
  par rapport au prévu, et épurer l'app pour qu'elle se comprenne sans calcul de tête.
- Option A, l'épargne devient la promesse : `produit.md` § 1 est réécrit (« combien vais-je
  épargner ce mois, et suis-je dans les clous ? ») ; le Résumé, les couleurs et l'ordre des lots
  suivent ; D3 et D10 sont revues · un seul fil pour tout l'écran · une refonte, qui repousse les
  lots en cours.
- Option B, l'épargne en second chiffre du Résumé, sans changer la promesse : les couleurs
  (vert pour l'épargne, neutre pour les dépenses, rouge pour le déficit) s'appliquent partout ;
  « Aujourd'hui » garde sa place · peu de rupture · deux questions coexistent à l'écran.
- Recommandation de Claude : B, pour commencer ; revoir A après quelques semaines d'usage.
- Comment le vérifier : Baptiste voit d'abord ce qu'il a épargné, et le rouge ne marque qu'un déficit.
- Suite : les couleurs (vert épargne, neutre dépenses, rouge déficit) et l'épargne des mois passés
  sur le Résumé feront un lot, revu avec E19 puisqu'ils touchent le même écran.

## D10 · Quel grand chiffre à gauche du Résumé ?

- État : prise le 2026-12-15 : option A
- Pourquoi maintenant : E19. À l'usage, Baptiste prend « Reste du mois » pour une épargne et ne
  comprend pas son calcul.
- Option A, le compte courant en grand : le solde du compte courant devient le grand chiffre de
  gauche, le reste du mois passe en petit dessous et se dit calculé ; « Aujourd'hui » reste le
  grand chiffre de droite (D3) · on lit ce qu'on a et ce qui restera · le solde contient l'argent
  déjà promis aux charges et à l'épargne, ce que la mention « calculé » et la fenêtre doivent dire.
- Option B, garder « Reste du mois » en grand avec une mention de ce qu'il est · rien ne bouge ·
  la confusion reste possible.
- Recommandation de Claude : B. Choix de Baptiste : A, « on verra bien les deux ».
- Pour le mois en cours, le solde affiché est le dernier connu (banque ou saisie), avec sa date.
- Comment le vérifier : Baptiste lit son solde, puis ce qui restera à dépenser, sans hésiter.

## D9 · Où placer le total dans le détail d'une enveloppe du mois ?

- État : prise le 2026-12-01 : option A
- Pourquoi maintenant : E18. Avec 24 opérations (Nourriture, novembre), « Total » et « Budget du
  mois » sortent de la fenêtre, qui ne défile pas.
- Option A, le total en tête : « Total » et « Budget du mois » sous le titre, la liste défile
  dessous · la réponse se lit sans geste, quel que soit le nombre d'opérations · l'ordre de la
  fenêtre change.
- Option B, la fenêtre défile : rien ne bouge, il faut descendre jusqu'au total · aucun
  changement d'aspect · le total reste caché tant qu'on ne défile pas.
- Recommandation : A.
- Comment le vérifier : Baptiste ouvre Nourriture de novembre dans Analyse et lit le total et le
  budget sans défiler.

## D8 · Que montre le plan du mois quand de l'argent vient d'ailleurs que du salaire ?

- État : prise le 2026-11-16 : option A
- Pourquoi maintenant : L10. I5 dit « somme des lignes = salaire », mais un ajout depuis
  « Disponible sur le compte » ou depuis une autre famille gonfle « Au quotidien » (constat :
  2 079 € de lignes pour 1 986 € de salaire).
- Option A, le plan reste le salaire : « Au quotidien » ne compte que sa part du salaire ; l'ajout
  s'écrit dessous, « + 93 € ajoutés depuis le compte » · I5 tient tel quel, le plan se vérifie
  d'un coup d'œil · une ligne de plus sous « Au quotidien » quand cela arrive.
- Option B, le plan devient tout l'argent du mois : une ligne « Disponible sur le compte » en tête,
  et I5 devient « somme des lignes = salaire + ajouts » · la carte dit d'où vient tout l'argent ·
  l'invariant change, et « Salaire 1 986 € » ne suffit plus comme titre.
- Recommandation : A.
- Comment le vérifier : test `I5` ; la carte de Baptiste additionne à son salaire.
- Nuance, le 2026-11-16 (fiche du lot B1) : une seule ligne sous « Au quotidien », le solde net
  du mois, signé : « +93 € ajoutés hors salaire » ou « −40 € mis dans d'autres enveloppes »
  (par exemple 40 € pris sur À répartir pour une enveloppe d'épargne). Elle n'apparaît pas à 0 €.
  En échange, la ligne « dont enveloppes du quotidien » du détail du reste du mois (Résumé) est
  retirée. Le 2026-11-16, décidé par Baptiste après la relecture logique : le « dont X à répartir » sous « Au quotidien » de la
  carte du plan est retiré aussi (il pouvait dépasser la ligne) ; il reste dans le détail du reste
  du mois et dans « Pris sur ».

## D5 · Pour qui est l'app ?

- État : prise le 2026-11-10 : option A
- Pourquoi maintenant : fixe la priorité de F6, F7 et E12. À trancher en premier.
- Option A, pour Baptiste seul : F6 et F7 passent en finition ; l'effort va aux chiffres et à la
  lisibilité · lots courts · l'app reste réglée sur une personne.
- Option B, pour d'autres aussi : premier lancement guidé, import de relevé sans compte
  développeur, plusieurs banques et revenus, publication signée · des usages réels · plusieurs
  mois de travail, et des obligations sur les données bancaires de tiers à faire vérifier.
- Recommandation : A maintenant. Les testeurs extérieurs sur le mode démo restent obligatoires :
  ils mesurent l'intuitivité, pas la diffusion.
- Comment le vérifier : la question se repose une fois l'app aboutie.

## D2 · Que faire d'une dépense pas encore triée ?

- État : prise le 2026-11-10 : option A
- Nuance : une opération reconnue par une règle est rangée d'office.
- Pourquoi maintenant : L1, premier élément du lot B.
- Option A, la compter d'office au quotidien : elle réduit tout de suite le reste du mois, le tri
  la déplace ensuite · le chiffre n'est jamais trop optimiste · une grosse charge non triée fait
  chuter « Aujourd'hui » jusqu'au tri.
- Option B, l'afficher à côté : « 437 € · 65 € à trier non comptés » · aucun calcul à changer ·
  le grand chiffre reste faux.
- Recommandation : A, sauf pour une opération reconnue par une règle, rangée d'office.
- Comment le vérifier : tâche T1 avec trois opérations à trier ; nombre de jours où une opération
  reste à trier dans le journal d'usage.

## D3 · Quel second grand chiffre sur le Résumé ?

- État : prise le 2026-11-10 : option A
- Nuance : un chiffre négatif s'affiche en ambre, avec « rattrapé demain : X € par jour », sans
  rouge.
- Pourquoi maintenant : L2.
- Option A, « Aujourd'hui 9 € » avec « sur 21 € par jour » dessous : baisse à chaque achat du
  jour · répond à la question fondatrice · peut devenir négatif en fin de journée.
- Option B, « Par jour 21 € » avec « 12 € dépensés aujourd'hui » : repère stable · le calcul du
  reste est laissé à la personne.
- Recommandation : A. Un chiffre négatif s'affiche en ambre avec « rattrapé demain : X € par
  jour », sans rouge.
- Comment le vérifier : tâche T1, cible de 10 s.
- Nuance, le 2026-12-03 (fiche du lot L2, validée par Baptiste) : le dernier jour du mois, un
  chiffre négatif s'affiche en ambre sans « rattrapé demain », puisqu'il n'y a pas de lendemain.
  La fenêtre d'explication dit le calcul réel (voir la nuance suivante pour la phrase retenue). Les fenêtres d'explication trop longues
  montrent une ombre en bas pour dire qu'elles défilent (aucun mot, aucun réglage).
- Nuance, le 2026-12-03, décidée par Baptiste après la relecture logique du lot L2 : I4 dit la
  vérité plutôt que de figer la part du jour (une opération arrivée en retard la fait baisser, la
  fenêtre l'explique, le rattrapage se dit « réparti sur les jours restants, aujourd'hui compris ») ; « rattrapé demain » ne s'affiche que si le
  montant est positif, sinon rien sous le chiffre, comme le dernier jour.

## D4 · Le quotidien : pot commun ou enveloppes strictes ?

- État : prise le 2026-11-10 : option A
- Pourquoi maintenant : L7 ; change le sens de « Dépassé » pour une enveloppe du quotidien.
- Option A, pot commun assumé : une enveloppe du quotidien dépassée devient une information
  ambre, sans bouton de couverture · un seul signal, moins de gestes · ces enveloppes deviennent
  des repères.
- Option B, enveloppes strictes : « Aujourd'hui » se calcule sans les restes des autres
  enveloppes · chaque poste tient sa limite · plus de couvertures à faire, chiffre du jour plus bas.
- Recommandation : A. C'est déjà ce que fait le calcul, et c'est ce qui réduit la charge mentale.
- Comment le vérifier : tâche T3 ; nombre de couvertures faites par mois dans le journal d'usage.

## D1 · Quelle grandeur dans la colonne de Dépenses ?

- État : prise le 2026-11-10 : option A
- Pourquoi maintenant : E1, premier élément du lot C. Peut attendre le tour de test 1.
- Option A, le dépensé partout : « 129 € » à droite, « sur 320 € » et la barre dessous, une puce
  si l'enveloppe dépasse · colonne additionnable, fidèle au nom de l'onglet · le reste demande un
  second coup d'œil.
- Option B, le reste partout : les branches affichent aussi un reste · répond à « combien
  encore ? » · additionne des restes de périodes différentes.
- Recommandation : A.
- Comment le vérifier : tâche T6, les deux questions posées sur chaque version à cinq testeurs.

## D6 · Quels mots pour la sauvegarde ?

- État : prise le 2026-11-12 : option A
- Pourquoi maintenant : F1, lot A. « Sauvegarder » et « Restaurer » ne sont pas au paragraphe 7 de
  `produit.md`, et « Restaurer » désigne déjà la reprise d'une enveloppe arrêtée.
- Option A, un sens par mot : « Sauvegarder » et « Restaurer » s'ajoutent aux verbes ; le
  « Restaurer » des enveloppes arrêtées devient « Reprendre » · un mot garde un seul sens · un
  libellé change, et la liste compte neuf verbes au lieu de six.
- Option B, les ajouter sans rien retirer, par exception écrite · plus rapide · première entorse
  au gel, et « Restaurer » a deux sens.
- Recommandation : A.
- Comment le vérifier : relecture `revue-naive` de l'écran Réglages et du bas de Budget.
- Nuance, le 2026-11-14, laissée par Baptiste au choix de Claude : les fenêtres gardent « Mot de
  passe », « Le même mot de passe », « Continuer », « Remplacer tes données ? », et les messages
  « Fichier enregistré. Copie-le hors du téléphone. », « Données du … restaurées. » et
  « Restauration annulée. ». Les deux lignes des Réglages n'ont pas de détail. « Reprendre » donne
  « … reprise » à l'Historique.

## D7 · Que fait « Restaurer » des données déjà sur le téléphone ?

- État : prise le 2026-11-12 : option A
- Pourquoi maintenant : F1, lot A.
- Option A, elle remplace tout, après confirmation ; une copie de l'état d'avant est gardée
  jusqu'au prochain lancement, et le message qui suit propose « Annuler » · simple et prévisible ·
  un fichier ancien efface ce qui a été fait depuis.
- Option B, elle n'est proposée que sur une app vide · aucun risque d'écraser · il faut
  désinstaller pour revenir à une sauvegarde.
- Recommandation : A.
- Comment le vérifier : recette de F1 ; un test sur l'appareil annule une restauration.
- Nuance, le 2026-11-14, laissée par Baptiste au choix de Claude : la copie d'avant est supprimée
  dès que le message qui porte « Annuler » disparaît (au plus tard au lancement suivant). Une copie
  en clair qui ne peut plus servir ne reste pas sur le téléphone. Ce message reste affiché jusqu'à
  ce qu'on y touche : c'est le seul endroit où « Annuler » une restauration est proposé. Cette
  nuance l'emporte sur « jusqu'au prochain lancement » de l'option A.

## Décisions prises avant ce registre

Elles restent dans `docs/suivi.md` (« Lot 8 : décisions prises », « Décisions du 6 novembre »).
Une contradiction est à lever au lot D : `suivi.md` dit « Catégorie = type de dépense », alors que
`refonte-ux.md` et `produit.md` en font ce qui regroupe des enveloppes. `produit.md` l'emporte.
