# Bank : ce qu'il reste à faire

La seule liste de travail. Le prochain lot est le premier élément ouvert, dans l'ordre. Un
élément se ferme à la clôture de son lot (`[x]`, build, date). Origine des constats : le rapport
d'analyse du 10 novembre 2026 (commit `4c898ec`) ; les suivants viendront des tours de test et du
journal d'usage.

Sévérité : 4 perte de données ou blocage · 3 gêne majeure sur une tâche · 2 gêne contournable ·
1 finition. « Décision » renvoie à `docs/decisions.md` : l'élément attend qu'elle soit tranchée.

## Lot A · Protéger les données

- [ ] **F1** (4) Sauvegarde et restauration. *Réussi quand :* « Sauvegarder » écrit un fichier
  chiffré par mot de passe dans un dossier choisi, sans la clé bancaire ; « Restaurer » rend
  enveloppes, opérations, règles, objectifs et Historique ; un test sur l'appareil restaure une
  sauvegarde du schéma précédent. *Recette :* sauvegarder, désinstaller, réinstaller, restaurer,
  retrouver le même « Reste du mois ».
- [ ] **F2** (3) Clé de signature hors du dépôt. Après F1. *Réussi quand :* la clé est un secret
  de la CI, `signing/` n'existe plus dans le dépôt, l'ancienne clé n'est plus acceptée.
  *Recette :* installer la nouvelle build, restaurer la sauvegarde.
- [ ] **F7** (2) Suites de F1, venues des restes du lot A (tri du lot N1) : pas de capture de
  « Reprendre » (la démo n'a pas d'enveloppe arrêtée) ; « Annuler » une restauration n'est proposé
  que dans le message qui la suit ; sur un nouveau téléphone, les opérations entre la sauvegarde et
  le début du mois ne reviennent pas seules ; sans fin d'IBAN donnée par la banque, une reconnexion
  sous un autre identifiant crée un second compte courant.
- [ ] **F3** (2) Verrouillage facultatif. *Réussi quand :* un réglage demande l'empreinte à
  l'ouverture ; l'aperçu des apps récentes ne montre aucun montant.

## Lot B · Des chiffres justes

- [ ] **L1** (3) Opérations à trier comptées. Décision D2 prise : option A. *Réussi quand :*
  l'invariant I3 a son test ; une dépense non triée réduit le reste du mois ; la trier ne change
  pas ce reste si elle va au quotidien.
- [ ] **L2** (3) « Aujourd'hui » affiché. Décision D3 prise : option A. *Réussi quand :* I4 a son
  test ; le Résumé montre ce qui reste aujourd'hui, achats du jour déduits. *Recette :* saisir
  une dépense de 10 €, voir le chiffre baisser de 10 €. Constat du 2026-12-01 (relecture naïve du lot N1) : « Par jour 25 € » alors que le
  détail du reste dit « ce reste divisé par les 31 jours » (665,93 / 31 = 21,48 €) ; le calcul
  ne retire pas les dépenses du jour, la phrase ne le dit pas.
- [ ] **L3** (3) Enveloppe parente avec son reste. *Réussi quand :* I7 a son test ; dans la démo,
  Sorties montre « Dépassé » dans Dépenses comme sur le Résumé.
- [ ] **L4** (3) Reste d'une provision = argent réuni. *Réussi quand :* I6 a son test ; la fiche
  Vacances affiche le réuni en grand et l'objectif de l'année en second.
- [ ] **L5** (2) Sources d'une couverture. *Réussi quand :* une enveloppe en retard n'est jamais
  proposée d'office ; test sur `coverSources`.
- [ ] **L10** (3) Plan du mois : I5 cassé et sans test. Constat du 2026-11-16 (téléphone) : lignes
  2 079 € pour un salaire de 1 986 €. Cause : « Au quotidien » ajoute les ajouts du mois venus de
  « Disponible sur le compte » ou d'une enveloppe d'une autre famille, sans les retirer d'ailleurs
  (`Dashboard.kt` 209-224). Décision D8 prise : option A. *Réussi quand :* le test `I5` (salaire 2 000 €, 93 €
  ajoutés depuis le compte à une enveloppe du quotidien) donne 2 000 € pour la somme des lignes.
- [ ] **L11** (3) « À surveiller » oublie une enveloppe dépassée. Constat du 2026-11-16 : Transports
  (dépassé de 28 €) absent, trois « Prévu » affichés. Cause : `alerts.take(3)` sans tri, ordre
  alphabétique de la base (`GlassHome.kt` 162). T3. *Réussi quand :* un test met les dépassées
  avant les prévues, puis par montant ; quatre alertes dont une dépassée gardent celle-ci.
- [ ] **L12** (2) Arrondis contradictoires sur une même ligne (I1). Constat du 2026-11-16 :
  « −27 € » et « Dépassé 28 € » ; « 26 € » et « −175 € vs 200 € ». Cause : `Money.summary()`
  arrondit −27,50 vers −27 (`MoneyFormat.kt` 38), et l'écart d'épargne se calcule avant
  l'arrondi. *Réussi quand :* `Money(-2750).summary()` donne « −28 € » ; la puce d'épargne est
  l'écart des deux montants affichés.
- [ ] **L9** (1) Démo calculée par les vraies fonctions. *Réussi quand :* I10 a son test ;
  l'objectif Voiture de la démo affiche la part que `goalMonthly` calcule.

## Tour de test 1

- [ ] **M1** (3) Cinq personnes extérieures, tâches T1 à T6, sur la build du lot B
  (`docs/test-utilisateur.md`). Les résultats ferment, confirment ou abaissent les constats E1 à
  E8, et ajoutent ici ce que trois testeurs ont rencontré. Avec la séance de test SUS sur la vraie app (quatre tâches), venue des restes (tri du lot N1).

## Lot C · Lisibilité

- [ ] **E1** (3) Une seule grandeur dans la colonne de Dépenses. Décision D1 prise : option A.
- [ ] **E2** (3) Fiche : « Ajouter » et « Retirer » seulement. *Réussi quand :* « Ajouter de
  l'argent » n'existe plus ; « Ajouter » porte le montant manquant quand l'enveloppe dépasse.
- [ ] **E4** (3) Barre d'onglets lisible. *Réussi quand :* aucun texte ne se lit à travers la
  barre ; le libellé d'onglet tient 4,5:1 sur les captures défilées, à 100 % et à 200 %.
- [ ] **E5** (3) Texte à 200 %. *Réussi quand :* chaque écran a sa capture à 200 % sans
  chevauchement ni texte coupé.
- [ ] **E10** (2) Cibles de 48 dp : chevron de l'arbre, barre des mois.

## Lot D · Moins de mots, moins d'écrans

- [ ] **E3** (3) Vocabulaire aligné sur `docs/produit.md`, paragraphe 7. *Réussi quand :*
  `scripts/lexique.sh` refuse chaque mot retiré ; `refonte-ux.md` et `suivi.md` ne se
  contredisent plus sur « Catégorie ».
- [ ] **E8** (2) Créer une enveloppe : le + propose « Dépense » et « Enveloppe » ; quatre usages
  dans le formulaire ; « financée en une fois » en option.
- [ ] **E6** (2) Dépenses : le filtre devient des puces, affichées au-delà de dix enveloppes.
- [ ] **E7** (2) Épargne : Épargne prévue, Objectifs, Comptes ; le reste derrière un lien.
- [ ] **L6** (2) Périmètre nommé pour chaque « budget du mois » du Résumé et du bilan.
- [ ] **L7** (2) Règle du quotidien dite à l'écran. Décision D4 prise : option A.
- [ ] **E9** (2) Historique : trente jours ou cinquante entrées ; un tri en série = une entrée ;
  accès depuis le message « Annuler ».
- [ ] **E11** (2) Raccourcis du tri classés : libellé proche, enveloppe la plus utilisée, montant
  voisin.

## Tour de test 2

- [ ] Cinq nouvelles personnes, mêmes tâches. Condition 2 de la définition d'abouti.

## Ensuite, dans cet ordre

- [ ] **L8** (2) Salaire : « finance ce mois » ou « le mois suivant », réglable par revenu.
- [ ] **F4** (2) Widget « Aujourd'hui », synchronisation de fond, deux notifications au plus.
- [ ] **F6** (1) Premier lancement en trois étapes. D5 = A : finition.
- [ ] **E12** (2) « Vérifier les dates » en une phrase ; détail derrière ⓘ.
- [ ] **F5** (2) Aide de Claude : seulement après E11.
- [ ] **M2** (2) Grille de `revue-ux` complétée (fait dans le fichier de l'agent ; à vérifier au
  premier lot qui touche l'interface).
- [ ] **E13**, **F8** (1) Finitions : avec le lot qui touche le même écran. Ajoutés au tri du lot
  N1 : espace vide sous les boutons de l'encart du bilan ; « mois-ci » avec un trait d'union espacé
  dans « Ajouter de l'argent » (police) ; points gris de `glass-declasser` (couleur « Autres ») ;
  couleurs de secours proches de certaines catégories (nom toujours écrit).

Constats de l'audit du 2026-11-16 (captures du téléphone), à ranger dans le lot qui touche
l'écran :

- [ ] **E14** (2) Bilan de l'année : la moyenne par catégorie porte sur les mois terminés, le total
  inclut le mois en cours (« 117 € », « 3,66 € / mois »). Le calcul est juste, l'écran ne le dit
  pas. Un mot à changer : décision de Baptiste.
- [ ] **E15** (2) Une même enveloppe change de couleur selon l'écran (Nourriture orange dans Budget,
  grise dans Résumé et Opérations).
- [ ] **E16** (2) Épargne : « Épargne prévue 26 € » et « Si tu dépenses 23 € par jour : 200 € » se
  contredisent pour le lecteur.
- [ ] **E17** (1) Totaux par jour des Opérations : signe affiché pour une sortie, absent pour une
  entrée (« −56,60 € », « 11,41 € »).
- [ ] **E18** (3) Détail d'une enveloppe du mois (Analyse, `GlassAnalysis.kt` 258-273) : au-delà
  d'une vingtaine d'opérations, la ligne « Total » et « Budget du mois » sortent de la fenêtre,
  qui ne défile pas (`InfoSheet`, `Kit.kt` 127-146). Constat du 2026-12-01 (Nourriture,
  novembre, 24 opérations) : ni total ni montant attendu visibles.
- [ ] **L14** (2) Reportés du lot 8e (tri du lot N1) : un dépôt à côté de l'enfant d'un parent
  arrêté entre dans le parent arrêté, affiché au même niveau ; « Retirer » d'une somme mise à part
  vers À répartir ; le bilan d'un mois passé ne cite pas ses sommes mises à part ; la catégorie
  héritée est cherchée dans la seule liste reçue (un enfant actif d'un parent arrêté retombe en
  « Autres » dans l'export).
- [ ] **M3** (1) Captures manquantes (tri du lot N1) : une ligne « modifié depuis » (Historique de
  la démo vide), une catégorie dépliée à 0 € (sous le pli), l'arbre du formulaire ouvert, le trait
  avant/après, le champ « Nouvelle catégorie », le message long d'une enveloppe posée dans une
  enveloppe.
- [ ] **E19** (3) Résumé : Baptiste ne comprend pas comment est calculé le grand chiffre « Reste du
  mois » et le prend pour une épargne (usage, 2026-12-15). Sa fenêtre « D'où vient le reste du
  mois » est trop longue et trop chargée en texte. Piste de Baptiste : le compte courant en grand,
  le reste du mois en petit dessous, présenté comme un chiffre calculé ; fenêtre en tableau court
  avec une note de bas de page. À trancher contre `produit.md` § 1 et D3 · T1
- [ ] **E20** (2) Le menu + (Dépense, Achat prévu, Enveloppe, Mise de côté) n'est pas intuitif :
  les quatre choix se ressemblent (usage, 2026-12-15) · T4, T5
- [ ] **E21** (2) « Essayer un plan » est introuvable : un bouton texte en bas de l'onglet Épargne
  (usage, 2026-12-15) · T5
- [ ] **E22** (1) Le mini graphique en face de chaque catégorie (Analyse, `Sparkline`) est jugé
  inutile : à retirer (usage, 2026-12-15) · T6
- [ ] **E23** (2) Un salaire saisi comme dépense passe sans alerte : un montant qui ressemble à une
  rentrée d'argent devrait être signalé avant d'être compté (usage, 2026-12-15) · T2
- [ ] **E24** (2) Analyse, Année, à 200 % : le titre « Par catégorie » s'écrit lettre par lettre
  (le texte de droite de l'en-tête prend toute la largeur, `GlassCommon.kt` 92-94) et la légende
  du graphique est coupée. À vérifier aussi : « 412 € / mois » de Nourriture ne se recalcule pas
  depuis le total (relectures du lot N2) · T6
- [ ] **E25** (3) « Essayer un plan » ne simule pas vraiment : il retire l'épargne voulue du
  quotidien et compare à la dépense moyenne, sans recalculer les enveloppes, le reste du mois,
  Aujourd'hui ni l'épargne de fin de mois comme si le changement était appliqué (usage,
  2026-12-15). Rejoint l'idée des curseurs liés du simulateur · T4, T5
- [ ] **L13** (2) Libellés avec « Carte 1567 » : vérifier que l'avis de Claude, qui annonce
  « aucun numéro », les retire bien avant l'envoi.

## Idées (gelées)

Une ligne par idée, avec sa date et la tâche qu'elle servirait. Rien ici ne se développe avant
que l'app soit aboutie. À la relecture mensuelle, une idée qui ne sert aucune tâche est supprimée.

- 2026-11-09 · Lot 9, revue du tri par Claude depuis le bilan d'un mois · T2
- 2026-11-09 · « Prévoir une dépense » · T5
- 2026-11-10 · Connexion à la banque sans profil de développeur (D5 = A) · aucune tâche
- 2026-11-15 · Enveloppe à 0 € pour observer un poste avant d'en fixer le montant : sans signal de dépassement, avec sa moyenne visible sur sa fiche (le formulaire la propose déjà) · T4
- 2026-12-15 · Recentrer l'app sur l'épargne de fin de mois : d'abord, en vert, l'épargne des mois passés ; les dépenses en neutre ; le rouge réservé au déficit par rapport à ce qui était prévu. D11 prise, option B : la promesse ne change pas, les couleurs et l'épargne des mois passés feront un lot · T1, T5
- 2026-12-15 · Simulateur : ajuster chaque enveloppe par curseurs liés entre eux (ce que l'un prend, les autres le rendent) et par saisie au clavier · T5
- 2026-12-15 · Histogramme annuel des dépenses : choisir la période observée, afficher ou masquer chaque enveloppe, lignes de seuil (dépense moyenne, budget par enveloppes, point où le revenu est épuisé, épargne réalisée en vert). `produit.md` § 8 : pas de réglage ni de graphique en plus sans retrait · T6
- 2026-12-04 · Formulaire d'enveloppe : montrer l'épargne obtenue si on s'y tient, par mois et sur un an, à côté de « Par jour : X au lieu de Y » ; recoupe E16 et « Essayer un plan » · T4
- 2026-12-04 · Suivi mensuel avec Claude : envoyer chaque mois les objectifs d'enveloppes et le dépensé réel pour un conseil sur les leviers et les tendances sur plusieurs mois. L'export et la revue des habitudes existent déjà ; au-delà, `produit.md` § 8 exclut toute nouvelle intégration de Claude · T5
- 2026-12-03 · « rattrapé demain : X € par jour » se lit de deux façons (dépassement oublié ou à rendre), relecture naïve du lot L2 · T1
- 2026-12-03 · Détail du reste : montrer la part du jour et les dépenses du jour, pour refaire « Aujourd'hui » depuis la fenêtre (relecture UX du lot L2) · T1
- 2026-12-01 · Lignes des fenêtres d'explication lues d'un seul tenant par TalkBack (libellé et montant), comme les lignes du plan depuis le lot N1 · T3
- 2026-12-01 · Épargne indexée sur ce qui reste au compte jusqu'à la clôture du mois : une part (pourcentage ou somme) de ce reste par enveloppe d'épargne, la portion mangée par un dépassement en rouge sur la barre, pour pousser à répartir ou annuler ; les enveloppes restent indexées le mois suivant. Contredit `produit.md` § 5 (épargne décidée en début de mois) ; recoupe la règle 5 et E16 · T5
