#!/usr/bin/env bash
# Captures d'écran de l'app en mode démo, sur l'émulateur de la CI.
# Usage : scripts/screenshots.sh <apk> <dossier de sortie>
set -euo pipefail
APK="$1"
OUT="$2"
PKG="fr.baptiste.bank"
mkdir -p "$OUT"

# L'émulateur logiciel est lent au démarrage : on le laisse se stabiliser, et on masque les
# messages « l'application ne répond pas » qui finiraient sur les captures.
sleep 30
adb shell settings put global hide_error_dialogs 1 || true
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell input keyevent KEYCODE_HOME
adb install -r "$APK"

close_dialogs() {
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS > /dev/null 2>&1 || true
}

# Premier lancement : remplit la base de démo, puis on laisse le temps à l'écriture de finir.
adb shell am start -W -n "$PKG/.MainActivity" --ez demo true > /dev/null
sleep 40

shoot() {
  local style="$1" tab="$2" theme="$3"
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/.MainActivity" --ez demo true --es style "$style" --es tab "$tab" > /dev/null
  sleep 8
  close_dialogs
  sleep 1
  adb exec-out screencap -p > "$OUT/${style,,}-${tab,,}-${theme}.png"
  echo "capture : ${style} ${tab} ${theme}"
}

# L'interface verre est toujours sombre (bleu nuit) : le thème du système ne la change pas,
# une seule série suffit.
adb shell cmd uimode night yes
sleep 2
for tab in HOME BUDGET SAVINGS OPERATIONS; do
  shoot GLASS "$tab" sombre
done

# Mouvement : une courte vidéo de l'interface verre (changement d'onglet, défilement), pour
# vérifier ce qu'une capture fixe ne montre pas. Les animations sont réactivées le temps de la
# vidéo. Coordonnées pour un Pixel 7 (1080 x 2400) : centres des onglets Dépenses, Épargne, Résumé.
adb shell cmd uimode night yes
adb shell settings put global animator_duration_scale 1
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" --ez demo true --es style GLASS --es tab HOME > /dev/null
sleep 8
close_dialogs
sleep 1
adb shell screenrecord --time-limit 12 --bit-rate 8000000 /sdcard/motion.mp4 &
REC=$!
sleep 1.5
adb shell input tap 540 2226; sleep 1.5
adb shell input tap 736 2226; sleep 1.5
adb shell input tap 150 2226; sleep 1.5
# Défilement lent : les cartes passent sous la barre d'onglets puis sous les boutons du haut.
adb shell input swipe 540 1700 540 900 1800; sleep 1
adb exec-out screencap -p > "$OUT/glass-home-defile.png"
adb shell input swipe 540 1500 540 700 1800; sleep 1.5
adb exec-out screencap -p > "$OUT/glass-home-defile2.png"
wait $REC || true
adb pull /sdcard/motion.mp4 "$OUT/glass-mouvement.mp4" || echo "pas de vidéo"
adb shell settings put global animator_duration_scale 0

# Connexion bancaire (base de démo, réglages bancaires de démo séparés).
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" --ez demo true --es style GLASS --es tab HOME --es dialog BANK > /dev/null
sleep 8
close_dialogs
sleep 1
adb exec-out screencap -p > "$OUT/glass-banque.png"
adb shell input swipe 540 1800 540 600 600
sleep 2
adb exec-out screencap -p > "$OUT/glass-banque-suite.png"

# Scénario épargne : l'accueil défilé jusqu'au bloc Épargne, la liste des enveloppes avec
# l'achat prévu, et le formulaire d'un nouvel achat prévu.
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" --ez demo true --es style GLASS --es tab SAVINGS > /dev/null
sleep 8
close_dialogs
adb shell input swipe 540 1900 540 500 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-epargne.png"
adb shell input swipe 540 1900 540 900 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-epargne-suite.png"
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" --ez demo true --es style GLASS --es tab BUDGET > /dev/null
sleep 8
close_dialogs
adb shell input swipe 540 1900 540 400 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-envelopes-suite.png"
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" --ez demo true --es style GLASS --es tab BUDGET --es dialog PLANNED > /dev/null
sleep 8
close_dialogs
adb exec-out screencap -p > "$OUT/glass-achat-prevu.png"

# Budget : groupes, mois précédent, vue à l'année (paramètres de lancement, pas de tap).
shot_budget() {
  local name="$1"; shift
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/.MainActivity" --ez demo true --es style GLASS "$@" > /dev/null
  sleep 8
  close_dialogs
  sleep 1
  adb exec-out screencap -p > "$OUT/$name.png"
}
shot_budget glass-epargne-mois-precedent --es tab SAVINGS --ei monthsBack 1
shot_budget glass-mois-non-renseigne --es tab OPERATIONS --ei monthsBack 7
# Tri : fiche d'enveloppe avec ses dépenses, opérations (proposition, alias, outils), déclasser,
# règles, nom en double, menu développeur du verre.
shot_budget glass-fiche-enveloppe --es tab BUDGET --es dialog ENVELOPE
shot_budget glass-fiche-provision --es tab BUDGET --es dialog PROVISION
shot_budget glass-reserve --es tab SAVINGS --es dialog RESERVE
shot_budget glass-ajouter-argent --es tab BUDGET --es dialog COVER
shot_budget glass-repartir-livrets --es tab SAVINGS --es dialog PLACE
shot_budget glass-somme-fiche --es tab BUDGET --es dialog LUMP
shot_budget glass-somme-terminer --es tab BUDGET --es dialog FINISH
shot_budget glass-objectif-formulaire --es tab SAVINGS --es dialog GOAL
shot_budget glass-somme-formulaire --es tab BUDGET --es dialog LUMP_FORM
# Une catégorie sans dépense ce mois-ci, dépliée : ses enveloppes à 0 € y sont.
shot_budget glass-categorie-sans-depense --es tab OPERATIONS --es expand Voyages
shot_budget glass-essayer-un-plan --es tab BUDGET --es dialog PLAN
adb shell input swipe 540 1900 540 900 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-essayer-un-plan-suite.png"
shot_budget glass-operations-tri --es tab OPERATIONS --es spendingView LIST
# Analyse des dépenses : le mois (catégories), l'année (histogramme et tableau), un mois passé.
shot_budget glass-analyse-mois --es tab OPERATIONS
adb shell input swipe 540 1900 540 800 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-analyse-mois-suite.png"
shot_budget glass-analyse-annee --es tab OPERATIONS --es budgetView YEAR --es spendingView ANALYSIS
adb shell input swipe 540 1900 540 800 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-analyse-annee-suite.png"
shot_budget glass-analyse-mois-precedent --es tab OPERATIONS --ei monthsBack 1
shot_budget glass-declasser --es tab OPERATIONS --es dialog UNSORT
shot_budget glass-regles --es tab OPERATIONS --es dialog RULES
shot_budget glass-tri-cartes --es tab HOME --es dialog SORT_CARDS
shot_budget glass-historique --es tab HOME --es dialog HISTORY
shot_budget glass-verifier-dates --es tab OPERATIONS --es dialog DATES
shot_budget glass-claude-controle --es tab HOME --es dialog CLAUDE
shot_budget glass-claude-plan --es tab HOME --es dialog CLAUDE_PLAN
# Plantage éventuel : la trace du dernier crash, jointe aux captures.
adb logcat -d -b crash > "$OUT/crash.txt" 2>/dev/null || true
shot_budget glass-nom-en-double --es tab BUDGET --es dialog DUPLICATE
shot_budget glass-budget-rare --es tab BUDGET --es dialog RARE
shot_budget glass-reglages-verre --es tab HOME --ez tuning true
shot_budget glass-claude-envoi --es tab OPERATIONS --es dialog ASSISTED
shot_budget glass-claude-validation --es tab OPERATIONS --es dialog ASSISTED_REVIEW
shot_budget glass-comptes --es tab SAVINGS --es dialog ACCOUNTS
# Ossature (lot 3) : la sheet Ajouter, les Réglages, le Résumé d'un mois terminé.
shot_budget glass-ajouter --es tab HOME --es sheet ADD
shot_budget glass-reglages --es tab HOME --es sheet SETTINGS
shot_budget glass-resume-mois-precedent --es tab HOME --ei monthsBack 1
# Lot A : sauvegarder (mot de passe), restaurer (mot de passe, puis confirmation avec les données de la démo).
shot_budget glass-sauvegarder --es tab HOME --es dialog BACKUP
shot_budget glass-restaurer --es tab HOME --es dialog RESTORE
shot_budget glass-restaurer-confirmer --es tab HOME --es dialog RESTORE_CONFIRM
# Lot 5 : la recherche (le formulaire d'enveloppe en sheet : glass-budget-rare).
shot_budget glass-recherche --es tab OPERATIONS --es sheet SEARCH
shot_budget glass-epargne-comptes --es tab SAVINGS
adb shell input swipe 540 1900 540 700 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-epargne-comptes-suite.png"
adb shell input swipe 540 1900 540 800 900
sleep 2
adb exec-out screencap -p > "$OUT/glass-budget-annee-suite.png"
# Lot N1 : le détail d'une enveloppe chargée (22 opérations le mois dernier, total en tête) et les
# deux fenêtres d'explication, avec la ligne des mouvements du mois.
shot_budget glass-detail-enveloppe --es tab OPERATIONS --ei monthsBack 1 --es detail Courses
shot_budget glass-budget-repartition --es tab BUDGET --ez info true
shot_budget glass-reste-detail --es tab HOME --ez info true
# Lot 8 : glisser une ligne de Budget, le panneau « Déplacer ». Pixel 7 (1080 x 2400) : Nourriture vers y = 1236.
shot_budget glass-categories --es tab OPERATIONS
shot_budget glass-budget-arbre --es tab BUDGET
adb shell input swipe 900 1236 250 1236 300
sleep 2
adb exec-out screencap -p > "$OUT/glass-glisser.png"
# Trois actions de 84 dp sur une catégorie : « Déplacer » est celle du milieu.
adb shell input tap 720 1236
sleep 3
adb exec-out screencap -p > "$OUT/glass-deplacer.png"
shot_budget glass-sous-categorie --es tab OPERATIONS --es expand Bars
shot_budget glass-deplacer-enveloppe --es tab BUDGET --el moveEnvelope 2
# Accessibilité : texte à 200 %, pour voir ce qui se coupe ou déborde.
adb shell settings put system font_scale 2.0
sleep 2
shot_budget glass-texte-200-resume --es tab HOME
shot_budget glass-texte-200-depenses --es tab OPERATIONS
shot_budget glass-texte-200-epargne --es tab SAVINGS
shot_budget glass-texte-200-budget --es tab BUDGET
shot_budget glass-texte-200-analyse-annee --es tab OPERATIONS --es budgetView YEAR --es spendingView ANALYSIS
shot_budget glass-texte-200-essayer-un-plan --es tab BUDGET --es dialog PLAN
shot_budget glass-texte-200-detail-enveloppe --es tab OPERATIONS --ei monthsBack 1 --es detail Courses
shot_budget glass-texte-200-budget-repartition --es tab BUDGET --ez info true
shot_budget glass-texte-200-reste-detail --es tab HOME --ez info true
shot_budget glass-texte-200-reglages --es tab HOME --es sheet SETTINGS
shot_budget glass-texte-200-sauvegarder --es tab HOME --es dialog BACKUP
shot_budget glass-texte-200-restaurer --es tab HOME --es dialog RESTORE
shot_budget glass-texte-200-restaurer-confirmer --es tab HOME --es dialog RESTORE_CONFIRM
# Les autres fenêtres qui partagent l'en-tête « Annuler / titre / action ».
shot_budget glass-texte-200-declasser --es tab OPERATIONS --es dialog UNSORT
shot_budget glass-texte-200-verifier-dates --es tab OPERATIONS --es dialog DATES
shot_budget glass-texte-200-comptes --es tab SAVINGS --es dialog ACCOUNTS
adb shell settings put system font_scale 1.0
# Lot 8 : rester appuyé sur Courses, la poser dans Transports (en dernier : le déplacement change la démo).
shot_budget glass-budget-appui --es tab BUDGET
adb shell input motionevent DOWN 500 1365
sleep 1
adb shell input motionevent MOVE 500 1500
adb shell input motionevent MOVE 500 1700
adb shell input motionevent MOVE 500 1824
sleep 1
adb exec-out screencap -p > "$OUT/glass-soulever.png"
adb shell input motionevent UP 500 1824
sleep 1
adb exec-out screencap -p > "$OUT/glass-poser.png"
sleep 2
adb exec-out screencap -p > "$OUT/glass-poser-suite.png"
sleep 2
adb exec-out screencap -p > "$OUT/glass-poser-message.png"
