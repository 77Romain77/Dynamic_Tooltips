# TFOT Dynamic Tooltips

Mod Forge 1.20.1 : les sections et le redimensionnement fonctionnent exclusivement côté client, sans dépendance à Curios, MythicMobs ou CustomNPCs. Depuis 1.3.0, une installation serveur facultative permet de synchroniser les variables numériques personnelles de MythicMobs. Les sections sont configurées dans le lore de chaque item, quel que soit le système qui le crée. Le mod ne modifie ni l'objet, ni son NBT, ni les échanges serveur. Aucun nouveau raccourci. Les valeurs dynamiques utilisent un canal réseau facultatif, uniquement quand elles sont visibles.

## Balises

Chaque balise doit occuper sa propre ligne, sans autre texte (les codes couleur sont ignorés). Toutes les lignes hors des blocs sont toujours visibles.

| Mode | Début | Fin |
|---|---|---|
| Normal | `[[TFOT:DEFAULT:START]]` | `[[TFOT:DEFAULT:END]]` |
| Maj | `[[TFOT:SHIFT:START]]` | `[[TFOT:SHIFT:END]]` |
| Ctrl | `[[TFOT:CTRL:START]]` | `[[TFOT:CTRL:END]]` |
| Alt | `[[TFOT:ALT:START]]` | `[[TFOT:ALT:END]]` |
| Tab | `[[TFOT:TAB:START]]` | `[[TFOT:TAB:END]]` |

Exemple de lore MythicMobs:

```yaml
Lore:
  - '&d[MYTHIQUE]'
  - '&7Pages restaurées : 3/12'
  - '[[TFOT:DEFAULT:START]]'
  - ''
  - '&7Maintenir &fSHIFT &7pour les sorts.'
  - '&7Maintenir &fCTRL &7pour les passifs.'
  - '[[TFOT:DEFAULT:END]]'
  - '[[TFOT:SHIFT:START]]'
  - ''
  - '&b&lSORTILÈGES'
  - '&dÉclat spirituel'
  - '&710 dégâts | 16 blocs | 1s'
  - '[[TFOT:SHIFT:END]]'
  - '[[TFOT:CTRL:START]]'
  - ''
  - '&6&lPOUVOIRS D''ARTÉFACT'
  - '&dÉcho spirituel'
  - '&720% de chance de +25% dégâts.'
  - '[[TFOT:CTRL:END]]'
  - '&8Le Livre des Savoirs'
```

- Aucune section n'est obligatoire.
- Si plusieurs touches valides sont maintenues, la première observée reste prioritaire jusqu'à son relâchement. Si elles sont déjà enfoncées au premier affichage, ordre de secours Maj, Ctrl, Alt, Tab.
- Une touche sans section ne masque pas DEFAULT.
- Plusieurs blocs d'une même section sont autorisés; pas de blocs imbriqués.
- Une description mal fermée, imbriquée ou dont les balises ne correspondent pas est affichée intégralement, sans les balises reconnues; le contenu n'est jamais perdu.
- Les objets sans balises conservent leur contenu normal; le redimensionnement automatique reste actif.
- Alt+Tab et les autres raccourcis ne sont pas interceptés.

Sans le mod, Minecraft affiche le lore brut, balises incluses. Le mod ne filtre pas l'index de recherche au chargement du jeu; seul le tooltip en GUI est filtré.

## Masquer la ligne de slot Curios (1.1.0)

Ajoute cette directive sur sa propre ligne dans le lore pour masquer uniquement la ligne native
`Slot: ...` de Curios, quel que soit le nom du slot ou la langue du joueur :

```yaml
Lore:
  - '[[TFOT:HIDE_CURIOS_SLOT]]'
  - '&7Un grimoire'
```

La directive est globale, même si elle se trouve dans une page non affichée. Elle n'est jamais
affichée et fonctionne aussi sans pages. Les objets sans cette balise conservent leur tooltip
normal. Le mod reconnaît la clé de traduction native `curios.tooltip.slot`, pas le texte visible.
Aucune dépendance Curios n'est nécessaire et les attributs ou le NBT de l'item ne sont pas modifiés.

Pour masquer les attributs dans MythicMobs (1.20.1), utilise séparément :

```yaml
Options:
  HideFlags: true
```

## Redimensionnement automatique (1.2.0)

Les tooltips d'items sont mesurés après le filtrage des pages et la préparation Forge.
Si le tooltip tient à sa position native, le rendu reste inchangé. S'il tient dans
l'écran mais déborde à sa position native, il est repositionné. Si ses dimensions
dépassent l'écran, le tooltip entier (texte, fond et icônes) est réduit de manière
proportionnelle, avec une marge de 5 pixels GUI. L'échelle est recalculée à chaque
affichage, notamment au changement de page ou de résolution. Il n'y a pas de
configuration client.

Pour exclure un item du repositionnement et du redimensionnement automatiques :

```yaml
Lore:
  - '[[TFOT:DISABLE_AUTO_SCALE]]'
  - '&7Un grimoire'
```

La directive est globale, invisible et reconnue dans le lore d'origine, même
dans une page masquée. Les items exclus retrouvent leur rendu natif, qui peut
déborder. Les tooltips non associés à un item par le rendu Forge ne sont pas
concernés. Le mod conserve le rendu et les événements de couleur Forge; les
interfaces de mods qui dessinent elles-mêmes leur tooltip peuvent nécessiter
une compatibilité spécifique.


## Valeurs personnelles dynamiques (1.3.0)

```yaml
Lore:
  - '&7Réserve d''âmes : &d[[TFOT:VALUE:tfot_test_souls]]&7/100'
```

La balise en ligne est remplacée par la variable entière personnelle de MythicMobs
du joueur qui consulte le tooltip. Elle fonctionne dans toutes les pages et conserve
la couleur du texte. Le NBT de l'item n'est jamais modifié. Une variable absente
vaut zéro si le registre du joueur est disponible; une valeur indisponible affiche
`?`. Un serveur sans le mod reste compatible avec les pages statiques.

Pour cette fonctionnalité, installer le même JAR 1.3.0 sur le client et le serveur
Mohist avec MythicMobs 5.13. La lecture se fait via le registre du caster joueur.
Aucun autre mod ou plugin de compatibilité n'est modifié. Le serveur accepte
uniquement les noms autorisés dans sa configuration de monde
`serverconfig/tfot_dynamic_tooltips-server.toml` :

```toml
[values]
allowedMythicVariables = ["tfot_test_souls"]
```

Aucune configuration client. La réserve du livre est autorisée par défaut.
Le client demande les valeurs des balises visibles au maximum deux fois par
seconde, par lot de huit noms; le serveur limite également les demandes par
joueur et n'accepte jamais d'identifiant d'un autre joueur ni de scope global.
Le cache est éphémère, expiré et vidé à chaque changement de connexion. Il n'y a
aucune interrogation permanente des joueurs ni modification de leurs variables.

## Build

Java 17, Gradle 8.7, Forge 47.4.0. `gradle build` exécute aussi les tests du parseur, de la priorité des touches et de la géométrie du tooltip. JAR disponible dans `build/libs/` et dans les artefacts GitHub Actions.

Installation : placer dans `mods/` côté client. Pour les valeurs dynamiques seulement, installer le même JAR côté serveur. À valider en jeu avec les écrans et autres mods de TFOT.
