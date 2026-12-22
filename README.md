# TFOT Dynamic Tooltips

Mod Forge 1.20.1 exclusivement client-side, sans dépendance à Curios, MythicMobs ou CustomNPCs. Les sections sont configurées dans le lore de chaque item, quel que soit le système qui le crée. Le mod ne modifie ni l'objet, ni son NBT, ni les échanges serveur. Aucun nouveau raccourci ni paquet réseau.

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
- Les objets normaux ne sont pas modifiés.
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

## Build

Java 17, Gradle 8.7, Forge 47.4.0. `gradle build` exécute aussi les tests du parseur et de la priorité des touches. JAR disponible dans `build/libs/` et dans les artefacts GitHub Actions.

Installation: placer uniquement sur le client dans `mods/`. Le serveur n'a pas besoin du mod. À valider en jeu avec les écrans et autres mods de TFOT.
