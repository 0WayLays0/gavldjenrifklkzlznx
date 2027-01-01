# Eclipse

**Anciennement « Arcanes Oubliés »** : seul le nom a changé. L'identifiant reste `arcanes_oublies` : mondes, objets,
configurations et commandes (`/arcanes`…) continuent de marcher. **Enlever l'ancien `arcanes-oublies-….jar`** du dossier `mods`
avant de mettre `eclipse-….jar` (les deux ensemble, le jeu refuse de démarrer).

Addon pour **Iron's Spells 'n Spellbooks** (Minecraft 1.21.1, NeoForge 21.1.221+), pour notre serveur RP.
La dernière version pour Minecraft 1.20.1 (Forge) est la 0.9.0 (commit `6359b13` de l'historique).
La liste complète des écoles et des sorts prévus est dans [`ADDONS_SPELLS.txt`](ADDONS_SPELLS.txt).

## Contenu de la bêta 1.0.0 : écoles de l'Or, de l'Explosion, du Livre, d'Errethys, Caractéristique Physique, Magie Runique, Magie de Glyphe, Magie des Jetons, Magie de Mousse, Cuivre et Rouille, Magie des Murs et Magie des Pierres Précieuses

Quatre nouvelles écoles complètes dans Iron's Spells, chacune avec ses attributs « Puissance des sorts » et
« Résistance », ses parchemins et son livre de sorts 3D (+10 % puissance de l'école, +200 mana ; 10 emplacements,
12 pour le Grimoire Vivant), plus l'école d'invocation Errethys (5 sorts, pas encore de livre) et les techniques de
combat de Caractéristique Physique (38 techniques pour 9 styles d'armes, ce n'est pas de la magie).

**Onglet créatif** : un seul onglet « Eclipse », rangé école par école (le livre de l'école puis le parchemin
de chacun de ses sorts à tous les niveaux, dans l'ordre ; style par style pour Caractéristique Physique). Une colonne de
boutons à gauche de l'inventaire (toutes les écoles, puis une par école) n'affiche qu'une école à la fois.

**Parchemins** : ce sont les parchemins d'Iron's Spells, seule la couleur change d'une école à l'autre (comme les
parchemins de feu, de glace, etc. d'Iron's). La licence d'Iron's interdit de reprendre ses images : l'addon ne
contient que les palettes de couleurs, et le jeu recolore lui-même le parchemin d'Iron's au chargement
(`tools/scroll_assets.py`).

**Invocations** (Sentinelles d'Or, Bibliothèque Interdite, Pile Volante, Dragon d'Origami et tous les sorts
d'Errethys) : relancer le sort renvoie ses invocations (relance d'Iron's, instantanée et gratuite, visible sur
l'écran) ; le temps de recharge démarre quand elles sont toutes parties (renvoyées, tuées ou à la fin de leur temps).

### Or

| Sort | Effet |
|---|---|
| **Trait d'Or** (Gold Bolt) | Lingot d'or tournoyant qui frappe sa cible, projette des pièces et ricoche sur l'ennemi visible le plus proche (75 % des dégâts, 1 ricochet + 1 tous les 4 niveaux). |
| **Chaînes Dorées** (Gilded Chains) | De vraies chaînes d'or sortent de médaillons solaires, se referment en deux boucles et un cadenas : la cible est clouée sur place, les chaînes se resserrent toutes les 2 s. |
| **Pluie d'Or** (Goldfall) | La pierre du soleil s'ouvre dans le ciel, des lingots géants en tombent pointe en avant, écrasent et repoussent, restent plantés puis fondent en pièces. |
| **Pics d'Or** (Golden Spikes) | Vague de grappes de cristaux d'or (formes et tailles toutes différentes) qui blessent et projettent, terminée par une couronne de pics. |
| **Malédiction de Midas** (Midas Curse) | La cible se change en or depuis les pieds jusqu'à se figer en statue qui vole en éclats et blesse ceux autour. |
| **Lame Aurum** (Aurum Blade) | Épée géante forgée d'or fondu sous la voûte solaire (garde au soleil gravé, pommeau en rubis) qui se plante sur la cible : onde de choc, puis une réplique avant de fondre en pièces. |
| **Torrent d'Or Fondu** (Molten Torrent) | Sort maintenu : filet d'or fondu qui brûle. Les flaques refroidissent en plaques d'or massif qui retiennent ceux qui s'y tiennent, puis se brisent en pièces. |
| **Armure Dorée** (Gilded Armor) | De l'or liquide monte le long du corps et durcit : armure en plus et une partie des dégâts renvoyée à l'attaquant. |
| **Sentinelles d'Or** (Golden Sentinels) | 2 à 4 chevaliers d'or couronnés du soleil, qui sortent de l'or fondu et frappent tes ennemis. |
| **Soleil d'Eldorado** (Sun of Eldorado, ultime) | La pierre du soleil sertie de rubis et d'émeraudes : ses rayons brûlent et changent en statues les ennemis frappés 5 fois, puis supernova d'or. |

Livre : **Grimoire d'Or**. Focus de l'école : bloc d'or.

### Explosion

Chaque explosion : boule de feu, flash blanc, ondes de choc en anneaux (blanc puis violet), fumée, sifflement qui
monte avant la détonation et écran qui tremble. Le lanceur et ses alliés ne sont jamais touchés.

| Sort | Effet |
|---|---|
| **Orbe Explosif** (Blast Orb) | Orbe d'énergie instable crépitant qui éclate en double onde de choc à l'impact (3 blocs). |
| **Détonation en Chaîne** (Chain Detonation) | Explosion sur la cible, puis saut d'ennemi en ennemi (3 à 5 explosions, chacune plus grosse). |
| **Sceaux de Ruine** (Sigils of Ruin) | 3 à 5 runes au sol devant le lanceur. Un ennemi qui marche dessus les fait exploser, en cascade avec les sceaux voisins. |
| **Vague de Détonation** (Detonation Wave) | Le lanceur frappe le sol : des anneaux d'explosions s'étendent autour de lui, chaque ennemi touché une fois. |
| **Implosion** | Point de lumière noire qui aspire les ennemis proches, se contracte, puis détone en sphère blanche. |
| **Marque Volatile** (Volatile Brand) | Marque incandescente sur la cible : chaque coup reçu la charge, au 5e elle explose. Sinon elle s'éteint. |
| **Saut Explosif** (Blast Leap) | Explosion sous les pieds qui propulse le lanceur, piqué, puis seconde explosion à l'atterrissage. Pas de dégâts de chute. |
| **Barrage à Fragmentation** (Cluster Barrage) | Obus qui monte au-dessus de la cible et éclate en 8 sous-charges qui retombent et explosent en cascade. |
| **Bouclier Réactif** (Reactive Shield) | Bulle hexagonale crépitante : absorbe une partie de chaque coup et explose sur les attaquants (3 charges). |
| **Cataclysme** (Cataclysm, ultime) | Le lanceur s'élève, une sphère grossit 3 s en aspirant la lumière, puis dôme de lumière blanche géant et couronne de 12 explosions. |

Livre : **Codex de Détonation** (couverture noire craquelée, fissures de magma). Focus de l'école : TNT.

**Option staff** : par défaut les explosions ne cassent aucun bloc. Pour l'activer, dans
`<monde>/serverconfig/arcanes_oublies-server.toml`, mettre `explosionsBreakBlocks = true` (section `[explosion]`).
Même activée, la roche du fond, l'obsidienne et les blocs résistants aux explosions ne cassent pas.

### Livre (10 sorts + 6 sorts bonus)

| Sort | Effet |
|---|---|
| **Pages Tranchantes** (Razor Pages) | Éventail de 3 à 6 pages aux bords dorés brûlants ; chacune traverse un ou deux ennemis puis se déchire. |
| **Tempête de Pages** (Page Storm) | Un tourbillon de pages runiques entoure la cible, la suit et la lacère toutes les 0,4 s (et la ralentit). |
| **Encre Vivante** (Living Ink) | Vague d'encre qui s'étend en cône devant le lanceur ; des mains noires saisissent chaque ennemi touché, l'immobilisent, l'aveuglent et le serrent. |
| **Tome du Jugement** (Tome of Judgment) | Un livre géant pourpre apparaît dans le ciel au-dessus de la zone visée, s'ouvre, descend, puis ses deux moitiés se referment d'un coup sur la zone : gros dégâts, ralentissement, faiblesse. |
| **Marque-page** (Bookmark) | Pose un ruban lumineux sur un cercle de runes. Relancer le sort (relance d'Iron's, visible sur l'écran) ramène le lanceur au marque-page dans une pluie de pages. Même dimension seulement ; pas utilisable en parchemin (comme le Portail d'Iron's). |
| **Sceau du Silence** (Seal of Silence) | Un sceau de cire violette s'abat sur la cible : elle ne peut plus lancer de sorts (joueurs, parchemins compris, et mages d'Iron's) pendant 3 à 7 s. Le lait l'enlève. |
| **Bibliothèque Interdite** (Forbidden Library) | 2 à 4 grimoires volants (yeux violets, crocs le long des pages) qui suivent le lanceur, mordent et crachent de petits sorts runiques, 20 s ou plus. |
| **Mot de Pouvoir** (Word of Power) | Un mot runique géant s'écrit lettre par lettre en lettres de feu devant le lanceur, puis explose vers l'avant en cône de flammes. |
| **Réécriture** (Rewrite) | Le lanceur efface tous ses effets négatifs (et le feu) puis récupère un peu de vie ; des bandes d'écriture dorée s'enroulent autour de lui. |
| **Le Dernier Chapitre** (The Final Chapter, ultime) | Un grimoire colossal s'ouvre au-dessus de la zone, ses 64 pages forment un dôme, chaque ennemi dessous est marqué d'une rune qui explose ; puis le livre se referme. |
| **Grues de Papier** (Paper Cranes, bonus) | 3 à 5 grues en origami lumineuses s'envolent, puis piquent sur les ennemis devant le lanceur et éclatent en confettis de papier. |
| **Plume du Destin** (Quill of Fate, bonus) | Une plume spectrale géante trace une ligne d'encre au sol ; l'écriture s'illumine puis s'embrase en piliers de runes qui projettent les ennemis en l'air. |
| **Égide de Parchemin** (Parchment Aegis, bonus) | 3 à 6 pages tournent autour du lanceur : chacune arrête un projectile ennemi ou absorbe une partie d'un coup et repart lacérer l'attaquant. |
| **Tempête de Papier** (Paper Tempest, bonus) | Une tornade de pages (7 blocs de haut) se lève là où le lanceur regarde et suit son regard : elle aspire les ennemis, les lacère deux fois par seconde, les aveugle, avale les flèches, puis projette tout au loin en se dissipant. 6 à 12 s. |
| **Pile Volante** (Flying Stack, bonus) | Une pile de papier soulève le lanceur : il vole là où il regarde (avancer, regarder en haut ou en bas pour monter ou piquer, pas de côté ; sans touche elle flotte sur place). S'accroupir pour descendre, avec une chute lente ; clic droit dessus pour remonter (elle attend 5 s). 11 à 16 blocs/s, 1 à 3 min ; on peut l'abattre. |
| **Dragon d'Origami** (Origami Dragon, ultime bonus) | Une grande feuille apparaît **à côté du lanceur** et se plie toute seule, pli après pli, en un dragon de 8 blocs : corps plissé comme une lanterne, ailes en éventail à motif de vagues, cornes et ourlets d'or, deux selles. Il se pose et attend. **Deux joueurs montent dessus** (clic droit) ; le premier **pilote** : il va où on regarde, saut pour monter, sprint pour accélérer, clic gauche pour **cracher un cône de papier tranchant** ; foncer dans quelqu'un le blesse. Accroupi pour descendre, et personne ne tombe. Sans cavalier, il chasse seul ce que le lanceur combat (et les monstres autour, après 8 s). À la fin il se replie en feuille et éclate en confettis. 50 à 70 s, invulnérable. |

Livre : **Grimoire Vivant** (Living Grimoire) : couverture violette aux veines de runes qui pulsent, un œil qui
regarde autour de lui et cligne, des pages qui bougent toutes seules. Focus de l'école : livre.

### Errethys (invocations de créatures de mana)

Des animaux de mana bleu ciel transparent, aux veines de lumière qui brillent de l'intérieur. Ils restent **paisibles**
tant que le lanceur ne se bat pas, même à côté d'un monstre : ils n'attaquent que **ce que le lanceur frappe** (au
corps à corps, à l'arc ou avec un sort) et **ce qui attaque le lanceur**. Ils ne touchent jamais ses alliés, ne
laissent rien en mourant et se dissolvent en étincelles quand leur temps est écoulé.

| Sort | Effet |
|---|---|
| **Rat de Mana** (Mana Rat) | Un rat rapide (queue qui ondule) qui suit le lanceur et mord ses ennemis, 30 s ou plus. |
| **Piranha de Mana** (Mana Piranha) | Un piranha qui ne vit que dans l'eau : il apparaît dans l'eau que regarde le lanceur (ou la plus proche, 6 blocs ; sinon le sort échoue), y file comme une flèche, suit le lanceur le long de l'eau et mord les ennemis dans l'eau ou au bord, deux fois plus vite que les autres créatures, ses dents de lumière étincelantes. **Frénésie** : chaque morsure d'affilée sur la même proie (en moins de 3 s) mord 25 % plus fort, jusqu'au double. Échoué sur la terre ferme, il se débat puis se dissout au bout de 3 s. |
| **Dromadaire de Mana** (Mana Dromedary) | Un dromadaire sellé : clic droit pour le monter, avec la ruée du chameau ; un second joueur peut monter derrière le lanceur. 2 à 4 min. |
| **Serpent de Mana** (Mana Serpent) | Un serpent qui ondule en S ; sa morsure empoisonne (Poison II au niveau 4) et ralentit. |
| **Corbeau de Mana** (Mana Crow) | Un corbeau qui vole comme un oiseau : battements d'ailes, vol plané en descente, cercles au-dessus du lanceur, piqués sur les ennemis. |
| **Salamandre de Mana** (Mana Salamander) | Une salamandre de mana **rouge**, des braises dans les veines et une crête de petites flammes sur le dos : elle ondule comme un lézard, sa morsure met le feu (4 s) et, toutes les 3 s, elle crache un jet de flammes sur les ennemis proches devant elle (seulement ceux qu'elle combat). Le feu ne lui fait rien ; elle n'enflamme jamais les blocs. |
| **Raton Laveur de Mana** (Mana Raccoon) | Un petit voleur masqué, rapide : chaque morsure qui touche **vole un bienfait** de la proie (un effet positif : le plus fort, sinon le plus long) et le donne au lanceur, 30 s au plus. |
| **Colombe de Mana** (Mana Dove) | Une colombe qui ne se bat jamais : elle tourne au-dessus de la tête du lanceur et, toutes les 8 s, **lave tous ses effets néfastes** (poison, faiblesse, lenteur, wither...). Seulement le lanceur. |
| **Bouc de Mana** (Mana Goat) | Un bouc aux cornes rabattues : il donne des coups de tête et, de 4 à 12 blocs, baisse les cornes, gratte le sol et **charge** en ligne droite : un coup une fois et demie plus fort qui projette la proie loin en arrière (toutes les 4 s au plus). Un mur arrête la charge. |
| **Gorille de Mana** (Mana Gorilla) | Un énorme gorille qui marche sur les poings : beaucoup de vie, d'armure, presque impossible à repousser ; de gros coups de poing et, toutes les 5 s, il **frappe le sol** des deux poings : les ennemis du lanceur à 4 blocs (sa proie et ce qui s'en prend au lanceur ou à ses créatures) sont blessés et projetés en l'air, personne d'autre. |
| **Mouton de Mana** (Mana Sheep) | Un leurre laineux qui ne se bat pas : il reste près du lanceur et, toutes les 2 s, **bêle** : les monstres à 8 blocs qui s'en prennent au lanceur (ou à ses créatures) se tournent vers lui. Beaucoup de vie, de l'armure, impossible à repousser. |

Chaque sort n'invoque qu'une seule créature (plus forte qu'un membre des anciennes nuées) ; le relancer la renvoie.
Les créatures de sorts différents peuvent se battre ensemble.

Focus de l'école : cristaux de prismarine.

### Caractéristique Physique (techniques de combat, pas de la magie)

Des coups et des mouvements de combattant pour se battre sans magie, rangés dans Iron's comme des sorts (dans un livre
de sorts, ou incrustés dans une arme à l'Enclume Arcanique d'Iron's). Ce n'est pas de la magie : la force d'une
technique vient de son niveau et de la **Puissance physique** (jamais de la puissance des sorts), les armes ajoutent
une part de leurs dégâts (Tranchant compris), les dégâts sont physiques (l'armure et la **Résistance physique** les
réduisent) et le Sceau du Silence ne les empêche pas. Chaque coup est calé sur l'animation du corps : presque toutes
sont propres à l'addon (hanches et épaules qui tournent derrière le coup, la main gauche qui vient saisir les armes à
deux mains, la tête qui garde ton regard), seules la tranche, la coupe montante et les deux premières techniques de faux
reprennent les animations de combat d'Iron's. Les coups laissent une traînée pâle dans l'air (lame, tour complet,
estoc, onde d'un coup de poing). Les armes de jet et de tir (haches, javelots, couteaux, flèches, carreaux) sont des
projectiles qu'on ne peut pas ramasser et qui ne touchent jamais les alliés. Coût en mana faible, recharges courtes.

| Technique | Effet |
|---|---|
| **Coup de Poing** (Punch) | Le poing armé à la hanche, puis un direct avec les hanches et les épaules derrière : frappe fort l'ennemi le plus proche devant (3 blocs) et le repousse. |
| **Rafale de Coups de Poing** (Punch Flurry) | Pieds plantés, 7 directs gauche-droite depuis la garde sur tout ce qui est devant, puis un direct armé qui repousse. |
| **Tranche** (Slash) | Une entaille en diagonale à travers tout un arc devant (3,2 blocs), à la lame ou au tranchant de la main. |
| **Rafale de Tranches** (Slash Flurry) | Trois entailles en aller-retour puis une grande taille horizontale qui repousse, en une seconde. |
| **Dash** | 4 à 5 blocs d'un coup dans le sens où l'on se déplace déjà (en arrière ou de côté pour esquiver), sinon droit devant ; s'arrête net. |
| **Saut** (Leap) | Un saut de 3 blocs de haut (6 au niveau 3), en gardant l'élan ; la retombée ne fait pas de dégâts (seule une chute plus profonde que le saut en fait) ; pieds au sol seulement. |
| **Esquive** (Evade) | Un grand bond en arrière pour sortir d'un combat : 6 à 8 blocs, en arc bas, sans dégâts de chute ; pieds au sol seulement. |
| **Ruée** (Rush) | Contrairement au Dash, on fonce sur l'ennemi qu'on regarde (10 à 14 blocs) en le suivant s'il bouge, et on s'arrête juste devant lui d'un coup d'épaule qui le fait chanceler. Sans personne en vue : une longue course basse droit devant (7 blocs). |
| **Faux 1 : Fauchage** (Scythe 1: Reap) | Armé lent puis balayage au ras du sol à travers un grand demi-cercle (4,5 blocs) : ralentit les victimes. |
| **Faux 2 : Danse de la Faucheuse** (Scythe 2: Reaper's Dance) | Une taille devant, puis un tour complet qui fauche tout autour (4,5 blocs) et projette. |
| **Faux 3 : Crochet de la Faucheuse** (Scythe 3: Reaper's Hook) | La lame accroche les ennemis loin devant (5,5 blocs, cône étroit) et les traîne jusqu'à tes pieds. |
| **Épée 1 : Coupe Montante** (Sword 1: Rising Cut) | Une taille de bas en haut qui soulève les ennemis d'environ un bloc et demi. |
| **Épée 2 : Fente** (Sword 2: Lunge) | Une fente d'escrime : la jambe avant part, le corps descend et l'estoc traverse toute la ligne (3,5 blocs). |
| **Épée 3 : Désarmement** (Sword 3: Disarm) | Lie et arrache l'arme de l'ennemi en face : une créature la perd quelques secondes (rien n'est perdu), un joueur perd sa prise (Faiblesse, bouclier écarté, objet en main inutilisable). |
| **Dague 1 : Estocs Rapides** (Dagger 1: Quick Stabs) | Trois estocs courts depuis la hanche sur l'ennemi le plus proche ; le troisième va plus loin et frappe plus fort. |
| **Dague 2 : Contournement** (Dagger 2: Flank) | Un bond autour de l'ennemi en face (5 blocs) pour finir dans son dos (ou sur son flanc), puis un coup : dans le dos, x1,75. |
| **Dague 3 : Coup de Grâce** (Dagger 3: Coup de Grâce) | Dague retournée, enfoncée de haut en bas : x2,5 contre un ennemi à moins d'un tiers de sa vie, x1,6 s'il est cloué ou ralenti. |
| **Marteau 1 : Coup Sonné** (Hammer 1: Concussive Blow) | Un coup à plat à la tête : l'ennemi pivote d'un demi-tour (la vue d'un joueur tourne de 180°), étourdi (nausée) et ralenti. |
| **Marteau 2 : Séisme** (Hammer 2: Earthshaker) | Le marteau abattu au sol : l'onde blesse, soulève et ralentit tous ceux qui sont au sol à 4 blocs autour de l'impact. |
| **Marteau 3 : Bélier** (Hammer 3: Battering Ram) | Le marteau enfoncé droit devant : l'ennemi est projeté plusieurs blocs en arrière, second coup s'il percute un mur. |
| **Hache 1 : Fendoir** (Axe 1: Cleave) | Coup vertical sur l'ennemi le plus proche ; un bouclier levé est écarté (5 s sans pouvoir le relever) avant que la hache ne morde. |
| **Hache 2 : Lancer de Hache** (Axe 2: Axe Throw) | Une hache lancée en tournoyant là où tu regardes (celle que tu tiens si c'est une hache). |
| **Hache 3 : Brise-Armure** (Axe 3: Armor Splitter) | Un coup en biais qui fend l'armure : Armure Fendue (-25 % d'armure, -50 % dès le niveau 4) et usure de chaque pièce. |
| **Lance 1 : Estoc Long** (Spear 1: Long Thrust) | Un estoc à deux mains qui traverse toute la ligne jusqu'à 5 blocs. |
| **Lance 2 : Charge** (Spear 2: Charge) | Une course de 7 blocs lance baissée : le premier ennemi touché est embroché et projeté, la charge s'arrête là. |
| **Lance 3 : Javelot** (Spear 3: Javelin) | Une lance projetée loin et vite qui traverse le premier ennemi et touche le suivant, et les ralentit. |
| **Épée Longue 1 : Taille de Colère** (Longsword 1: Wrath Cut) | Une grande taille en diagonale à deux mains dans un large arc (3,6 blocs) qui fait chanceler. |
| **Épée Longue 2 : Demi-Lune** (Longsword 2: Half-Moon) | Un balayage à plat en demi-cercle jusque sur les côtés (4 blocs) qui repousse. |
| **Épée Longue 3 : Parade-Riposte** (Longsword 3: Parry and Riposte) | Une garde d'environ une seconde : le premier coup porté de face est paré (les flèches déviées), l'attaquant est déséquilibré et reçoit la riposte. Ne pare pas la magie. |
| **Arc 1 : Flèche Téléguidée** (Bow 1: Guided Arrow) | Une flèche qui suit ton regard pendant 3 à 5 secondes, vers la créature que tu regardes. |
| **Arc 2 : Volée** (Bow 2: Volley) | Cinq flèches d'un coup en éventail de 40 degrés. |
| **Arc 3 : Pluie de Flèches** (Bow 3: Arrow Rain) | Des flèches tirées vers le ciel qui retombent une seconde plus tard là où tu regardais (cercle de 3,5 blocs). |
| **Arbalète 1 : Carreau Perforant** (Crossbow 1: Piercing Bolt) | Un carreau très rapide qui traverse 3 ennemis et touche un quatrième (plus avec Perforation). |
| **Arbalète 2 : Rafale de Carreaux** (Crossbow 2: Bolt Burst) | Trois carreaux à un cinquième de seconde d'intervalle, chacun là où tu vises. |
| **Arbalète 3 : Harpon** (Crossbow 3: Harpoon) | Un carreau barbelé sur une corde de ~24 blocs : ramène l'ennemi à tes pieds, ou te tire jusqu'au mur touché. |
| **Couteaux 1 : Lancer Précis** (Throwing Knives 1: Precise Throw) | Un couteau rapide et droit ; x1,5 à 8 blocs ou plus. |
| **Couteaux 2 : Éventail de Lames** (Throwing Knives 2: Fan of Knives) | Cinq couteaux en éventail de 60 degrés. |
| **Couteaux 3 : Clouage** (Throwing Knives 3: Pinning Throw) | Un couteau dans le pied : impossible de marcher ou de sauter pendant 2,4 à 4 secondes (Cloué). |

Les techniques d'armes ne demandent pas d'avoir l'arme en main (à vous de les donner aux bons personnages), mais les
techniques de mêlée frappent surtout avec les dégâts de l'arme tenue : à mains nues, une technique de faux fait peu de
mal. Les tirs ne consomment pas de flèches ; la Puissance d'un arc tenu renforce les techniques d'arc, la Perforation
d'une arbalète allonge le Carreau Perforant. Focus de
l'école : cuir. Les coûts, recharges et la puissance de chaque technique se règlent dans la configuration serveur
d'Iron's, comme pour tous les sorts.

### Magie Runique

Des runes **gravées** dans le sol, dans la pierre et dans les armes, qui brillent en violet et magenta. Ses sorts sont
rangés en **quatre catégories**, chacune sa partie de l'onglet créatif (sous le Codex des Runes Anciennes, comme les
couleurs du Feu Stellaire) et une ligne « Catégorie » dans l'infobulle du sort : **Défensive**, **Offensive**,
**Soutien** et **Alchimie**. Aucun sort n'invoque de créature.

**Défensive**

| Sort | Effet |
|---|---|
| **Rune de Garde** (Ward Rune, soutien) | Un cercle de runes gravé aux pieds du lanceur, sous un rideau de lumière ; ses alliés à l'intérieur ont Résistance (II au niveau 4) pendant 8 à 14 s. |
| **Mur Runique** (Runic Bulwark, soutien) | Un arc de dalles de pierre gravées jaillit du sol devant le lanceur : solide, il arrête les passants, les flèches et les sorts, puis s'effondre (7 à 11 s). |
| **Cercle des Anciens** (Circle of the Elders, ultime) | Huit grandes pierres runiques s'élèvent en cercle autour du lanceur (8 blocs) : chaque seconde, ses alliés à l'intérieur sont soignés et protégés, et des éclairs runiques frappent jusqu'à 6 ennemis à l'intérieur. |
| **Égide Runique** (Rune Aegis, rare) | Une sphère de runes violettes se referme autour du lanceur (3 blocs, 7 à 11 s) : ce qu'on lui lance ou tire dessus s'arrête au bord, ses alliés dedans ont Résistance, et les ennemis qui entrent sont rejetés. |
| **Chaînes Gardiennes** (Chain Ward, peu commun) | Trois chaînes spectrales tournent autour du lanceur (12 à 20 s) : tout ennemi qui approche (3,6 blocs) est fouetté et repoussé. |
| **Rune de Riposte** (Counter Rune, rare) | Un sceau de runes tourne devant le lanceur (6 à 10 s) : le premier coup qu'il reçoit est pris en entier par la rune, et celui qui l'a frappé reçoit trois entailles sombres. |

**Offensive**

| Sort | Effet |
|---|---|
| **Rune Piège** (Snare Rune) | Une petite rune qui brille à peine, posée à l'endroit visé ; le premier ennemi qui marche dessus la fait éclater en pics de pierre (dégâts, ralentissement, projection). Trois au plus à la fois. |
| **Éclats Runiques** (Rune Shards) | Un éventail de 3 à 5 éclats de pierre gravés ; chacun traverse un ennemi avant de se briser. |
| **Rune de Pétrification** (Petrifying Rune) | La pierre monte le long des jambes de la cible : ni marche ni saut pendant 3 à 5 s, la pierre la broie, puis vole en éclats en la blessant une dernière fois. |
| **Éruption de Menhirs** (Menhir Surge) | Une ligne de menhirs gravés jaillit du sol l'un après l'autre droit devant le lanceur, projetant et blessant ce qui se trouve dessus. Un mur ou une falaise arrête la ligne. |
| **Corbeaux Runiques** (Rune Crows, peu commun) | Une volée de corbeaux de lumière runique sombre jaillit de la main du lanceur et file droit devant (14 blocs), traînées magenta derrière eux : tout ce qui est sur leur ligne est entaillé (dégâts, Faiblesse, Lenteur). |
| **Chaînes Spectrales** (Spectral Chains, rare) | Un cercle de runes s'ouvre là où l'on vise et des chaînes violettes en jaillissent : chaque ennemi dedans (4,5 blocs) est enchaîné sur place (ni pas, ni saut) et mordu chaque seconde, 3,5 à 5,5 s. |
| **Rupture Runique** (Rune Rupture, peu commun) | Le sol se fend en étoile de runes là où l'on vise, et des éclats de granit gravé jaillissent en anneau qui s'élargit : chaque ennemi atteint est blessé et projeté en l'air. |

**Soutien**

| Sort | Effet |
|---|---|
| **Pierre de Guérison** (Mending Runestone, soutien) | Une pierre levée aux runes orchidée surgit à l'endroit visé ; toutes les 2 s elle soigne les alliés autour d'elle (5,5 blocs). Une seule par lanceur. |
| **Rune Tranchante** (Edge Rune, soutien) | Une rune gravée sur l'arme du lanceur et des alliés proches (6 blocs) : chaque coup au corps à corps (arme, poing, technique de combat) fait des dégâts en plus, 24 à 40 s. |
| **Sentier Runique** (Runic Path, soutien) | Un chemin de dalles runiques qui s'allument en vague devant le lanceur (10 à 16 blocs) : Vitesse II (III au niveau 5) et Saut pour les alliés dessus. |
| **Lien d'Âme** (Soul Link, rare) | Une chaîne de lumière lie le lanceur à l'allié regardé (18 à 30 s, jusqu'à 32 blocs) : la moitié de chaque coup que reçoit l'allié passe sur le lanceur, et l'allié est soigné chaque seconde. |
| **Rune de Célérité** (Haste Rune, peu commun) | Des runes de vitesse s'allument aux pieds et aux mains du lanceur et de ses alliés proches (6 blocs) : Vitesse et Célérité (II à partir du niveau 3), 12 à 20 s. |
| **Phare Runique** (Rune Beacon, rare) | Une vieille pierre levée, gravée, sort du sol là où l'on vise, entourée de pierres plus petites et cerclée de runes (18 à 30 s) : les alliés autour (7 blocs) régénèrent (Régénération II au niveau 5), les ennemis autour brillent et se voient à travers les murs. |

**Alchimie** : les runes écrites en rouge. Violettes et noires comme toutes les runes, leur écriture est rouge ; elles
sont très puissantes, et chacune **se paie**. Les quatre sont **INSPIRÉES** d'œuvres connues (le dôme d'une « extension
du territoire » de Jujutsu Kaisen, le kagune de Tokyo Ghoul, les portails des Éliatropes de Wakfu, la sphère noire d'All
For One dans My Hero Academia) : l'idée seulement ; les runes, leur dessin et leurs règles sont originaux.

| Sort | Effet | Prix |
|---|---|---|
| **Dôme Arcanique** (Arcane Dome, légendaire, l'ultime) | On lance le sort **6 fois, chaque fois ailleurs** (pas à moins de 3 blocs d'une autre marque) : une marque écrite en rouge se pose **là où l'on se tient** (sous ses pieds) ; on parcourt donc l'endroit à enfermer (les marques restent 5 minutes). À la sixième, les marques se lèvent en un **dôme** violet et noir au-dessus d'elles, **d'autant plus grand qu'elles étaient écartées** (rayon de 6 à **96 blocs**, 40 à 60 s) : rangées d'écriture runique rouge sur sa structure et flottant dedans, runes qui montent (décor). À l'intérieur, **les runes offensives** (Corbeaux, Chaînes, Rupture, Piège, Éclats, Menhirs, Pétrification) sont lancées encore et encore sur **tous sauf le lanceur et ses alliés**, et aucun ennemi n'en sort (la paroi le renvoie dedans). Il tombe si son lanceur meurt ou s'en va. | **Aucune magie du tout pendant 10 minutes** (temps réel, même hors ligne ; les techniques de combat restent). Jamais en créatif. Le staff le lève avec **`/arcanes pardonrunes [joueurs]`** ; réglable (`rune_alchemy` dans la config serveur). |
| **Sacrifice** (épique, s'active et se coupe) | Le lanceur **sacrifie un sens au hasard** : la vue (cécité), la vitesse (lenteur), l'équilibre (nausée) ou 3 cœurs de vie maximum. En échange, **8 pattes d'araignée** en chitine runique (sombre, violette, fendue de runes rouges) sortent **de son dos** : arquées par-dessus ses épaules, **pointes tenues vers l'avant** comme prêtes à frapper, elles frappent **au clic droit** (maintenu : elles continuent) l'ennemi le plus proche (4,5 blocs), le **repoussent** et lui laissent **Wither ou Obscurité** au hasard ; elles frappent aussi **plus loin** (7,5 blocs) celui que le lanceur regarde (portée des pattes seulement, pas de la main). Fumée violette des pattes et du corps, petits éclairs rouges, écriture runique qui flotte autour. **Relancer le sort le coupe** et rend le sens : pour un joueur, ce second lancer est une **relance d'Iron's Spells** (gratuite, immédiate, même sans mana), ouverte tant que les pattes sont là. Sans clic droit, elles ne frappent personne ; sur le dos d'une créature, elles frappent toutes seules. | **Pas de durée**, mais plus on le garde, plus les éclairs rouges grossissent ; **après 2 minutes** ils frappent le lanceur, de plus en plus fort chaque minute (puis Faiblesse, puis Wither). |
| **Portail du Jugement** (épique) | Un portail s'ouvre là où l'on vise : **au sol ou sur un mur** (debout contre le mur, comme une porte). Qui marche dessus ou entre dedans (sauf les alliés) est **aspiré dans le vide** : 4 s hors du monde, écran noir et violet, il **suffoque** (barre d'air qui se vide, dégâts chaque seconde), puis il est **remis à sa place**, au bord du portail. Si le **lanceur** y entre : **purifié** de toutes ses altérations néfastes ; **accroupi**, le portail **explose** à la place (5 blocs, plusieurs ennemis, **aucun bloc cassé**). Dans les deux cas il se referme. Un portail à la fois (30 à 50 s). Écriture runique autour, fumée qui en sort, petits éclairs violets. | **Lenteur et Fatigue de minage** tant qu'un portail est ouvert. |
| **Pierre Philosophale** (légendaire, se charge 2 s) | Une **sphère violette pleine de pierres runiques** se forme dans la main ; des éclairs rouges y naissent et deviennent de plus en plus violents jusqu'au lancer. Qui est touché reçoit des **éclairs rouges** qui restent sur lui : **paralysé 5 s toutes les 10 s** (ni marcher, ni sauter, ni frapper, ni lancer de sort), **empoisonné pendant la paralysie**. Ils tiennent **jusqu'à ce que le lanceur ait pris assez de coups** (4 à 6 selon le niveau ; au plus 3 minutes). | Pendant **3 minutes**, le lanceur devient **aveugle 10 s de temps en temps**, au hasard. |

Le lanceur voit sur sa barre d'action pourquoi une rune ne prend pas (pas d'allié regardé, marque trop proche, temps
restant sans magie). Livre : **Codex des Runes Anciennes** (couvertures de pierre grise
gravée, cercle de runes lumineux, coins de fer, gemme violette). Focus de l'école : briques de pierre sculptées. Les runes
et les cercles de transmutation sont dessinés pour l'addon (aucun alphabet réel).

### Magie de Glyphe

Des glyphes **élémentaires écrits dans la lumière**, en temps réel : le lanceur trace le glyphe dans l'air devant lui
(on voit la plume de lumière dessiner chaque trait), et le sort part dès que le glyphe est terminé. Six éléments, six
glyphes dessinés pour l'addon : **Feu**, **Givre**, **Orage**, **Marée**, **Vent** et **Pierre**. Rien de gravé, rien
qui dure dans le sol comme la Magie Runique : ici tout est instantané, élémentaire, et se combine.

**Marques et réactions** : chaque coup inscrit la marque de son élément sur la victime (son glyphe flotte au-dessus de
sa tête pendant 6 s). Un glyphe d'un **autre** élément qui la frappe efface la marque et déclenche la réaction des
deux éléments (son nom s'affiche à l'écran du lanceur) :

| Réaction | Éléments | Effet |
|---|---|---|
| **Fonte** | Feu + Givre | Le coup fait 60 % de dégâts en plus. |
| **Surcharge** | Feu + Orage | Explosion autour de la victime : dégâts et projection. |
| **Vapeur** | Feu + Marée | Colonne de vapeur 4 s : dégâts et Cécité. |
| **Tempête de feu** | Feu + Vent | Tornade de flammes 4 s : dégâts, brûlure, aspiration. |
| **Magma** | Feu + Pierre | Mare de lave 4 s : dégâts, brûlure, ralentissement. |
| **Supraconduction** | Givre + Orage | Décharge glacée autour : dégâts et Faiblesse II. |
| **Gel** | Givre + Marée | La victime est prise dans un bloc de glace 2,5 s (ni marche ni saut). |
| **Blizzard** | Givre + Vent | Tourbillon de neige 4 s : dégâts, ralentissement, gel. |
| **Brisure** | Givre + Pierre | Le coup fait le double de dégâts (brise aussi le Gel). |
| **Électrocution** | Orage + Marée | La foudre saute sur les ennemis autour (4 blocs) et les immobilise. |
| **Orage** | Orage + Vent | Nuage d'orage 4 s : un éclair toutes les 0,5 s sur un ennemi dedans. |
| **Magnétisme** | Orage + Pierre | Les ennemis autour (6 blocs) sont attirés sur la victime. |
| **Typhon** | Marée + Vent | Trombe d'eau 4 s qui aspire et soulève les ennemis. |
| **Bourbier** | Marée + Pierre | Mare de boue 4 s : ralentissement IV et Faiblesse. |
| **Tempête de sable** | Vent + Pierre | Tourbillon de sable 4 s : dégâts et Cécité. |

| Sort | Effet |
|---|---|
| **Glyphe du Feu** (Fire Glyph) | Le glyphe de la flamme lance 3 à 6 comètes de feu l'une après l'autre ; elles embrasent ce qu'elles touchent. |
| **Glyphe du Givre** (Frost Glyph) | Le flocon éclate en un éventail de 5 à 8 aiguilles de glace qui traversent chacune un ennemi et le ralentissent. |
| **Glyphe de l'Orage** (Storm Glyph) | La foudre jaillit vers l'ennemi visé puis bondit d'ennemi en ennemi (3 à 5). |
| **Glyphe de la Marée** (Tide Glyph) | Un mur d'eau roule devant le lanceur en un large arc (8 à 12 blocs), repousse les ennemis et éteint les flammes. |
| **Glyphe du Vent** (Gale Glyph) | Une bourrasque en arc étroit (11 blocs) projette les ennemis en l'air. |
| **Glyphe de la Pierre** (Stone Glyph) | Un rocher lancé en cloche, qui éclate à l'impact (2,5 blocs). |
| **Sceau élémentaire** (Elemental Seal) | Les six glyphes tournent autour du lanceur (12 à 22 s) et lancent tour à tour leur trait sur l'ennemi le plus proche : les réactions s'enchaînent toutes seules. |
| **Écriture élémentaire** (Elemental Script) | Une ligne de 4 à 6 glyphes s'écrit au sol, chacun dans l'élément suivant, et chacun entre en éruption dès qu'il est écrit. |
| **Résonance des glyphes** (Glyph Resonance) | Toutes les marques des ennemis autour (16 blocs) éclatent à la fois ; leur élément rejaillit sur les voisins et déclenche leurs propres marques. |
| **Glyphe Primordial** (Primordial Glyph, ultime) | Un grand glyphe s'écrit dans le ciel : anneau d'or, les six glyphes, l'étoile qui les relie ; puis chaque élément abat son trait à tour de rôle sur les ennemis en dessous (14 blocs), toutes les 0,2 s. |

Livre : **Codex des Six Encres** (cuir bleu nuit, étoile du Glyphe Primordial dorée à la feuille sur la couverture,
une goutte de chaque encre, opale). Focus de l'école : plume. Les glyphes sont dessinés pour l'addon : le jeu et les
icônes (`tools/glyph_assets.py`) utilisent les mêmes tracés.

### Magie des Jetons

Des **jetons d'âme** bleu cyan : de petites pièces carrées qui gardent une étincelle d'âme (le modèle 3D est le
**Jeton d'Âme** de l'équipe du serveur, fait sous Blockbench, passé du turquoise au bleu cyan). On les lance, on les
sème, on les fait tourbillonner, et un jeton lancé est une porte : le lanceur peut s'y téléporter.

| Sort | Effet |
|---|---|
| **Lancer de Jeton** (Token Throw) | Un jeton lancé là où tu regardes : il blesse ce qu'il touche et reste là où il tombe (8 à 18 s, un fil de lumière le signale). **Relancer le sort** (instantané et gratuit, relance d'Iron's) te téléporte sur le jeton. |
| **Vague de Jetons** (Token Wave) | Une vague de jetons jaillit du sol et roule devant toi (11 à 18 blocs, 3 de large) : chaque ennemi touché est frappé et projeté en l'air. |
| **Tempête de Jetons** (Token Storm) | Un tourbillon de 24 jetons autour de toi qui te suit (3,5 blocs, 7 à 12 s) : il taillade les ennemis à l'intérieur toutes les demi-secondes et abat en plein vol les tirs ennemis qui y entrent. |
| **Ricochet** (Token Ricochet) | Un jeton tiré sur un ennemi rebondit sur le suivant, puis encore (3 à 6 ennemis, 8 blocs entre deux). |
| **Pile ou Face** (Coin Flip) | Un jeton lancé en l'air décide. **Face** (doré) : il file sur l'ennemi visé et frappe deux fois plus fort (sans personne en vue : Force 10 s). **Pile** (cyan) : il te soigne et te donne Absorption 10 s. |
| **Égide de Jetons** (Token Aegis) | 3 à 6 jetons tournent autour de toi (20 s) : chacun arrête un coup ou un tir qui t'était destiné (aucun dégât) et repart frapper l'attaquant. Les chutes et le feu passent. |
| **Pluie de Jetons** (Token Rain) | Des jetons pleuvent 2 à 4 s sur l'endroit visé (cercle de 4 blocs, jusqu'à 24 blocs), chacun éclate à l'impact. |
| **Jetons Piégés** (Trap Tokens) | Un éventail de 3 à 5 jetons semés au sol devant toi ; armés au bout d'une seconde, ils éclatent quand un ennemi approche (dégâts et ralentissement autour). Neuf au plus à la fois, 45 s. |
| **Tribut des Âmes** (Soul Tribute) | Arrache un jeton à chaque ennemi autour de toi (10 blocs, 8 au plus), ce qui le blesse ; les jetons volent jusqu'à toi et te soignent en arrivant. |
| **Main des Âmes** (Hand of Souls, ultime) | Des dizaines de jetons arrivent de toutes parts et forment une **main géante** au-dessus de l'ennemi visé : elle le saisit, le soulève de 3 blocs en l'écrasant pendant 2 s, puis le fracasse au sol (projection et dégâts à 4 blocs autour). Sans personne en vue, la main ouverte frappe l'endroit visé. |

Livre : **Registre des Âmes** (cuir bleu nuit, un cercle de jetons serti dans la couverture, coins d'argent).
Focus de l'école : le **Jeton d'Âme**, un objet à part entière (4 jetons = 1 cristal de prismarine + 1 pépite d'or +
1 sable des âmes, sans forme).

### Magie de Mousse, Cuivre et Rouille

La magie des temples engloutis, **offensive** de bout en bout (elle remplace l'école « Mousse et Flore » prévue au
départ, qui faisait surtout du soin). Des pics, des piliers et des murs de **vieux cuivre vert-de-gris** jaillissent du
sol dans un style antique, couverts de mousse, des **lianes** pendues en décor ; la rouille ronge les armures. Tout est
construit avec les blocs du jeu (cuivre oxydé, coupé et ciselé, briques de pierre moussues, mousse, lianes) mis à
l'échelle, pas de textures inventées.

| Sort | Effet |
|---|---|
| **Pics de Cuivre** (Copper Spikes) | Tu frappes le sol : un coin de pics de cuivre jaillit devant toi, rangée après rangée (8 à 14 blocs), empale et projette en l'air les ennemis. |
| **Pilier Antique** (Ancient Pillar) | Un pilier moussu jaillit sous l'ennemi visé (ou là où tu vises, jusqu'à 20 blocs) et le projette haut. |
| **Mur Basculant** (Toppling Wall) | Un pan de rempart crénelé (5 blocs de large, 3,5 de haut) surgit devant toi, vacille et s'abat vers l'avant : il écrase et ralentit fort tout ce qui est dessous. |
| **Rouille** (Rust) | Un caillot de rouille : la cible perd 15 % d'armure et de robustesse par niveau (10 à 18 s) et ses pièces d'armure s'usent toutes les 2 s. |
| **Lianes Étrangleuses** (Strangling Vines) | Des lianes escaladent l'ennemi visé : il ne peut plus marcher ni sauter (3,5 à 6 s) et elles le serrent chaque seconde. Dès le niveau 3, elles saisissent aussi ses voisins. |
| **Spores de Mousse** (Moss Spores) | Un tapis de mousse fleurie (3,5 blocs) s'étend là où tu vises : toutes les demi-secondes, les ennemis dessus sont blessés, empoisonnés et ralentis. |
| **Colonnade** (Colonnade) | Huit colonnes jaillissent en cercle autour de toi : les ennemis proches sont blessés et repoussés. |
| **Paratonnerre Antique** (Ancient Lightning Rod) | Une haute colonne couronnée d'un paratonnerre s'élève là où tu vises (9,5 à 17 s) : toutes les 1,5 s la foudre tombe dessus et saute sur l'ennemi le plus proche (8 blocs). |
| **Cloche Antique** (Ancient Bell) | Une grande cloche verdie tombe du ciel sur l'ennemi visé : écrasé et étourdi dessous, blessé et repoussé autour (5 blocs). |
| **Temple Englouti** (Sunken Temple, ultime) | Les ruines d'un temple s'élèvent autour de l'ennemi visé : huit colonnes de 6 blocs, reliées par des linteaux, l'enferment (ceux qui approchent du bord sont repoussés dedans) sous une pluie de gravats, puis **s'effondrent toutes vers l'intérieur** et ensevelissent tout. |

Livre : **Codex Rouillé** (plaques de cuivre vert-de-gris rivetées, rouille sur les bords, mousse sur le dos).
Focus de l'école : le **lingot de cuivre**.

### Magie des Murs

La magie du grand méchant. Faite de trois blocs seulement : **briques de pierre**, **briques de pierre moussues** et
**briques de pierre craquelées** ; tout le reste n'est que lumière par-dessus (le mortier qui rougeoit comme des
braises entre les briques, des runes gravées, le **sceau du maçon** qui s'embrase au sol à chaque incantation). Les
murs se **bâtissent brique par brique**, chaque bloc jaillissant du sol jusqu'à sa place. Le Mur Surgissant,
l'Oubliette, le Bastion et le rempart de la Forteresse sont faits de **vrais blocs** : solides, on ne les traverse pas
et les tirs s'y brisent. Ils ne se posent que dans l'air (ou l'herbe, la neige, l'eau...), jamais dans une
construction ni là où le lanceur n'a pas le droit de construire, et à la fin le sol redevient exactement comme avant
(même après un redémarrage du serveur). Un bloc cassé pendant le sort ne donne rien : il retombe en poussière.
**Les murs qui bougent sont solides eux aussi** (Mur Éclaté, Murs Broyeurs, Charge du Rempart, Grand Rempart, Donjon qui se
referme), de même que les tours de la Forteresse : ni joueur, ni créature, ni tir ne passe au travers, le lanceur non plus.
Un mur qui avance **pousse** ceux qui sont devant ; on peut monter dessus.

| Sort | Effet |
|---|---|
| **Volée de Briques** (Brick Volley) | Des briques s'arrachent du sol à hauteur d'épaules, flottent un instant puis partent l'une après l'autre sur l'ennemi visé (3 à 6 briques), frappent fort et éclatent. |
| **Mur Surgissant** (Rising Wall) | Un mur crénelé en vrais blocs se bâtit devant toi : 5 x 3, puis 4 de haut (niv. 3) et 7 de large (niv. 4), 8 à 13 s. |
| **Pluie de Briques** (Brick Rain) | Un sceau s'embrase sur l'endroit visé, un tourbillon de briques se forme au-dessus puis déverse 16 à 30 briques sur 4 blocs (la première pile au centre). |
| **Mur Éclaté** (Wall Burst) | Un mur se bâtit, son mortier chauffe à blanc, il tremble puis explose vers l'avant : cône de briques sur 8 blocs. |
| **Mortier** (Mortar) | Un bloc de briques lancé en cloche (jusqu'à 30 blocs), un sceau marque l'impact : éclate, blesse, ralentit et disperse sur 3,5 blocs. |
| **Murs Broyeurs** (Crushing Walls) | Deux murs se bâtissent de part et d'autre de l'ennemi visé et se referment sur lui de plus en plus vite, **face contre face** : broyé, étourdi, puis les murs volent en éclats. |
| **Oubliette** (Oubliette) | Une cellule close en vrais blocs (anneau puis couvercle, à la taille de la cible) se bâtit autour de l'ennemi visé : emmuré dans le noir 5 à 9 s. |
| **Charge du Rempart** (Rampart Charge) | Un grand mur crénelé se bâtit et charge droit devant (10 à 15 blocs) en labourant le sol, balaie les ennemis puis s'écrase et explose. |
| **Bastion** (Bastion) | Un donjon carré en vrais blocs se bâtit autour de toi en faisant le tour (murs crénelés à 3 blocs, une tour à chaque coin), 9,5 à 15,5 s : personne n'entre, aucun tir ne passe, et tu résistes aux dégâts. |
| **Forteresse du Tyran** (Tyrant's Fortress, ultime) | 2 s d'incantation, un grand sceau s'étend sous toi ; puis un rempart circulaire en vrais blocs (9 blocs de rayon) se bâtit tout autour de toi et huit tours surgissent le long, braseros allumés. Pendant 10 s, les tours pilonnent tous les ennemis à 26 blocs pendant que tu résistes aux coups ; puis toute la forteresse **explose vers l'extérieur**. |

Livre : **Codex des Remparts**. Focus : les trois briques de pierre.

### Magie des Pierres Précieuses

Cinq gemmes taillées, chacune avec sa nature : le **rubis** brûle (la lumière concentrée), le **lapis** scelle (le
ciel nocturne et ses étoiles d'or ; il n'a plus de sorts à lui, seulement sa place dans la Couronne), le **diamant** réfracte et endure, l'**améthyste** résonne, l'**émeraude**
soigne. Les gemmes sont de vrais solides taillés dessinés en verre translucide (brillant, taille émeraude, pointes de
cristal) dont les facettes s'allument tour à tour, avec un cœur lumineux et des éclats qui scintillent ; chaque sort
s'appelle avec le **sceau du joaillier** (le plan d'une pierre taillée) qui brûle au sol dans la couleur de sa gemme.
Le rubis et le diamant se combinent : un Rayon de Rubis visé à travers un Prisme de Diamant se divise en trois.

| Sort | Effet |
|---|---|
| **Rayon de Rubis** (Ruby Ray) | Maintenu : un rubis tourne devant la main et déverse un rayon rouge (24 blocs) qui traverse et brûle tout ce qui est sur sa ligne. À travers un Prisme de Diamant, il se divise en trois rayons qui cherchent les ennemis autour du prisme. |
| **Cœur Ardent** (Burning Heart) | Un rubis lancé se plante dans l'ennemi (ou le sol), bat trois fois en brûlant autour de lui, puis éclate en éclats en fusion (4,5 blocs). |
| **Éclats de rubis** (Ruby Shards) | Trois longs cristaux de rubis en éventail, une traînée de feu derrière chacun : chacun transperce deux ennemis en les enflammant, puis se brise. |
| **Nova de rubis** (Ruby Nova) | Un grand rubis s'élève au-dessus du lanceur et rassemble la lumière une seconde, puis lâche un anneau de 16 rayons sur le sol (9 blocs) : dégâts, feu, recul ; le rubis se brise. |
| **Météore de rubis** (Ruby Meteor) | Un rubis géant tombe en flammes du ciel sur le sceau visé 1,5 s plus tard (4,5 blocs, recul, feu) et laisse un bassin en fusion qui brûle 4 s, des cristaux de rubis dressés dans la chaleur. |
| **Prisme de Diamant** (Diamond Prism) | Un grand diamant flotte au-dessus de l'endroit visé et frappe chaque seconde jusqu'à trois ennemis de rayons arc-en-ciel ; il divise le Rayon de Rubis (deux prismes à la fois). |
| **Carapace de Diamant** (Diamond Shell) | Douze plaques de diamant autour du lanceur : chaque coup perd 60 % de sa force sur une plaque, qui file frapper l'agresseur ; à la fin le reste éclate sur les ennemis. |
| **Lance de diamant** (Diamond Lance) | Une pointe de diamant tirée plus vite que l'œil traverse tous les ennemis sur 22 blocs, un rayon arc-en-ciel derrière elle. |
| **Poussière de diamant** (Diamond Dust) | Un dôme de poussière de diamant scintillant (3,5 blocs, 4 s) taillade, aveugle et ralentit les ennemis dedans. |
| **Bastion de diamant** (Diamond Bastion) | Un grand amas de diamant jaillit juste devant le lanceur pour 12 s sous un dôme de lumière : Résistance II pour son camp, tirs ennemis détournés ; à la fin il éclate sur les ennemis autour. |
| **Résonance d'Améthyste** (Amethyst Resonance) | Des grappes d'améthyste jaillissent en cercle et sonnent trois fois : chaque onde blesse et étourdit les ennemis (8 blocs) et brise leurs tirs. |
| **Géode** (Geode) | Une géode (basalte, calcite, améthyste) se referme autour de l'ennemi visé, ouverte côté lanceur ; ses cristaux poussent vers l'intérieur et le transpercent, puis elle éclate. |
| **Pointes d'améthyste** (Amethyst Spikes) | Des grappes d'améthyste jaillissent l'une après l'autre sur 12 blocs devant le lanceur, de plus en plus grandes : dégâts et projection. |
| **Améthyste bourgeonnante** (Budding Amethyst) | Un bloc d'améthyste bourgeonnante grandit au point visé (bourgeons, grappes, grands cristaux) ; chaque étape résonne sur les ennemis autour (dégâts, ralentissement), puis il éclate sur eux (5 blocs). |
| **Carillon d'améthyste** (Amethyst Chimes) | Des cristaux d'améthyste pendent d'un anneau d'or au-dessus du lanceur 12 s : chaque seconde, une onde frappe jusqu'à 3 ennemis visibles (ralentis) et brise les tirs ennemis proches. |
| **Floraison d'Émeraude** (Emerald Bloom) | Une fleur d'émeraudes soigne chaque seconde le lanceur et ses alliés (8 blocs) et retire un mal à chacun ; à la fin, Régénération et Absorption. |
| **Lien de vie** (Lifeline) | Un rayon vert relie une émeraude sur la poitrine du lanceur au plus blessé de son camp (12 blocs) : il lui retire un mal, puis le soigne toutes les demi-secondes pendant 3 s. |
| **Égide d'émeraude** (Emerald Aegis) | Des plaques d'émeraude se referment en carapace autour du lanceur puis s'enfoncent en lui : Absorption (8 PV et plus) pour lui et son camp à 6 blocs pendant 15 s, et un peu de régénération. |
| **Arbre d'émeraude** (Emerald Tree) | Une émeraude lancée devient un arbre de cristal chargé de fruits d'émeraude : toutes les 2 s pendant 12 s, un fruit tombe et soigne le camp du lanceur autour (5 blocs). |
| **Épines d'émeraude** (Emerald Thorns) | Un fourré d'épines d'émeraude jaillit autour du lanceur (7 blocs) et empale les ennemis ; des flots de vie reviennent et le soignent de 40 % du mal fait. |
| **Couronne des Cinq Joyaux** (Crown of the Five Gems, ultime) | Un pentagramme et cinq grandes gemmes autour du lanceur : pendant 8 s le rubis brûle, le lapis scelle, le diamant protège, l'améthyste résonne, l'émeraude soigne ; puis elles fusionnent en une gemme prismatique qui **foudroie l'endroit visé** d'un rayon de toutes les couleurs. |

Livre : **Codex du Joaillier** (cuir violet, cinq gemmes serties). Focus : diamant, émeraude, éclat d'améthyste,
lapis-lazuli.

### Magie du Lotus

Le lotus qui sort pur de la vase : pétales tranchants, étang sacré, racines et graines, la lumière de son cœur. Les
fleurs sont des lotus en **blocs et en pixels**, comme le jeu : pétales pliés en deux, blancs à la base et roses à la pointe,
**bordés d'or**, un reflet qui les parcourt, étamines en cubes dorés, grandes feuilles rondes à encoche ; autour, mandalas roses
et or au sol, étoiles qui scintillent, colonnes de lumière carrées (`tools/lotus_assets.py`, `client/render/lotus/`). Livre : **Codex du Lotus**
(soie rose, un lotus sur une feuille de jade) ; focus : nénuphar, pétales roses, tulipe rose, pousse de cerisier.

| Sort | Effet |
|---|---|
| **Pétales tranchants** (Razor Petals, commun) | Cinq pétales en éventail, tournoyants, le bord en feu : chacun tranche le premier ennemi sur son chemin puis éclate en petits pétales. |
| **Bouton de lotus** (Lotus Bud, commun) | Un grand bouton jaillit autour de l'ennemi visé et le retient (la lumière filtre entre ses pétales), puis éclot d'un coup et le projette en l'air. |
| **Étang sacré** (Sacred Pond, peu commun) | Une eau claire couverte de feuilles et de fleurs de lotus autour du lanceur (5 blocs, 10 s) : elle soigne son camp chaque seconde et éteint ses flammes ; les ennemis y sont ralentis et affaiblis. |
| **Trône de lotus** (Lotus Throne, peu commun) | Un grand lotus s'ouvre sous les pieds du lanceur et le porte 10 s, un halo de lumière derrière sa tête : Résistance I, chute lente, soin ; un pétale part frapper l'ennemi le plus proche toutes les 1,5 s. |
| **Racines de la vase** (Roots of the Mire, rare) | Le sol visé devient une boue noire (4 blocs) où remuent les racines noueuses du lotus : les ennemis s'enlisent, sont attirés au centre et saisis toutes les 1,5 s. |
| **Cosse de graines** (Seed Pod, rare) | Une cosse de lotus flotte à l'épaule du lanceur 12 s et tire ses graines sur l'ennemi le plus proche ; un petit lotus éclot là où elles frappent. |
| **Mandala de lotus** (Lotus Mandala, épique) | Un vaste mandala de pétales se dessine en lumière au sol visé (7 blocs) ; ses trois anneaux s'embrasent l'un après l'autre, du cœur vers l'extérieur, frappant, soulevant et marquant ce qui s'y tient. |
| **Lanternes de lotus** (Lotus Lanterns, épique) | 5 à 7 lanternes en forme de lotus, une flamme dans chacune, s'élèvent puis dérivent chacune vers son ennemi et éclatent sur lui en une fleur de feu. |
| **Tempête de pétales** (Petal Storm, épique) | Un tourbillon de pétales enveloppe le lanceur 8 s (4,5 blocs) : les ennemis pris dedans sont tailladés toutes les demi-secondes, emportés et aveuglés. |
| **Lotus aux mille pétales** (Thousand-Petal Lotus, ultime) | Un étang de lumière s'ouvre et un immense lotus en sort, s'ouvrant anneau après anneau ; en pleine éclosion un pilier de lumière tombe à travers son cœur (10 blocs) : ennemis frappés, soulevés, ralentis et marqués, alliés soignés ; puis ses pétales tombent un à un sur les ennemis restants. |

### Magie de l'Aurore

Les aurores boréales : des rideaux de lumière qui pendent en plis ondulants, leurs rayons montant d'un ourlet vert
éclatant vers le turquoise, le bleu, le violet et le rose, des rubans de la même lumière, des étoiles qui scintillent et
des pointes de glace pâle. Livre : **Codex Boréal** (cuir bleu nuit peint d'une aurore au-dessus de pics enneigés, cadre
de filigrane d'argent, une étoile de glace en relief sur chaque plat, des fleurons de cristal au dos) ; focus : glace
bleue, glace compactée, poche d'encre luisante, boule de neige.

| Sort | Effet |
|---|---|
| **Lance boréale** (Aurora Lance, commun) | Une pique de lumière à pointe de glace, trois rubans d'aurore tournoyant derrière elle : elle traverse trois ennemis et les ralentit. |
| **Feux polaires** (Polar Wisps, commun) | 3 à 5 feux follets d'aurore s'élèvent, puis filent chacun vers son ennemi en traînant des rubans de couleur et éclatent en le marquant. |
| **Rideau boréal** (Borealis Curtain, peu commun) | Un rideau d'aurore de 12 blocs se déroule jusqu'au sol en travers du regard, pendant 8 s : il brûle, ralentit et marque les ennemis dedans et détourne les tirs. |
| **Envol boréal** (Aurora Glide, peu commun) | Le lanceur chevauche une vague d'aurore sur une douzaine de blocs ; les ennemis sur son chemin sont frappés, projetés et marqués. |
| **Manteau d'aurore** (Aurora Mantle, rare) | Des rideaux d'aurore enveloppent le lanceur 10 s (sous le niveau des yeux) : Résistance I, Vitesse I, tirs détournés, les ennemis proches brûlés et ralentis. |
| **Bénédiction boréale** (Boreal Blessing, rare) | Des rideaux d'aurore descendent du ciel autour du lanceur (8 blocs) : son camp est soigné, libéré d'un mal, régénéré et protégé. |
| **Spirale céleste** (Celestial Spiral, rare) | Une colonne tourbillonnante de rubans d'aurore au point visé attire, soulève et brûle les ennemis 6 s. |
| **Serpent d'aurore** (Aurora Serpent, épique) | Un serpent tissé d'aurore, à tête et nageoires de glace, tourne dans le ciel 10 s et plonge toutes les 2 s sur l'ennemi le plus proche. |
| **Halo polaire** (Polar Halo, épique) | Un grand halo d'aurore cerclé de glace s'ouvre au-dessus de la zone visée, des rideaux en pendant : des rayons de toutes les couleurs tombent sur les ennemis 6 s. |
| **Nuit boréale** (Boreal Night, ultime) | La nuit tombe sous un dôme d'étoiles (16 blocs) où ondule l'aurore ; quatre immenses rideaux balaient le terrain, puis toutes les lumières se rassemblent en un pilier qui frappe chaque ennemi et soigne le camp du lanceur. |

### Magie des Soins

Des soins qui ne touchent qu'un seul allié à la fois, chacun à sa façon : on vise un allié (sinon soi-même). Lumière verte
et dorée. À chaque soin : un **cercle de guérison** (feuilles et anneaux) s'allume au sol sous l'allié, des anneaux de
lumière montent autour de lui (réguliers tout autour), une colonne de lumière et des **pétales de lumière** qui montent
en spirale ; tout apparaît et disparaît en douceur et suit l'allié et le lanceur sans à-coups (le fil de vie est une
tresse de deux brins où courent des perles de lumière ; le feu follet laisse une traînée continue). Livre : **Codex de la Guérison** (cuir ivoire, un arbre de vie d'or aux feuilles vertes, un cœur d'émeraude) ;
focus : pomme d'or, tranche de pastèque scintillante, larme de ghast, baies sucrées.

| Sort | Effet |
|---|---|
| **Fil de vie** (Lifethread, commun) | Un fil de lumière dorée relie le lanceur à l'allié : il le soigne chaque demi-seconde pendant 6 s, tant qu'il reste à moins de 16 blocs. |
| **Suture** (commun) | Soigne d'autant plus que l'allié est blessé (jusqu'au double au bord de la mort). |
| **Soin en écho** (Echoing Mend, peu commun) | Un soin, puis deux échos 2 s et 4 s après, chacun moitié du précédent. |
| **Purge** (peu commun) | Retire tous les effets négatifs et soigne pour chacun retiré. |
| **Bourgeon de soin** (Mending Bud, rare) | Un bourgeon de lumière au-dessus de l'allié (20 s) qui éclot quand il passe sous la moitié de sa vie : grand soin et régénération. |
| **Feu follet gardien** (Guardian Wisp, rare) | Un feu follet tourne autour de l'allié et soigne la moitié de chaque blessure, un instant après. |
| **Pacte de sang** (Blood Pact, rare) | Le lanceur donne un peu de sa vie : l'allié est soigné de trois fois ce coût (jamais le dernier cœur). |
| **Rembobinage** (Rewind, épique) | La vie de l'allié revient au plus haut qu'elle a été dans les 5 dernières secondes. |
| **Cocon** (Cocoon, épique) | 3 s dans un cocon de lumière : aucun coup ne passe, l'allié guérit mais ne peut pas bouger. |
| **Seconde vie** (Second Life, ultime) | Une auréole d'or : si l'allié devait mourir pendant qu'elle brille, il se relève à mi-vie, purifié et protégé. |

### Magie des Pièges

Des pièges cachés au sol, à peine visibles, qui ne paralysent jamais : aucun étourdissement, aucun enracinement, seulement
des affaiblissements. Livre : **Codex du Trappeur** (cuir sombre cousu, une mâchoire de fer et un œil vert poison sur
chaque plat, fermoirs de laiton) ; focus : crochet, ficelle, œil d'araignée, œil d'araignée fermenté. La puissance des sorts
allonge les malédictions. Chaque piège a son **cercle magique**, rond, avec une figure à lui dedans : couronne de ronces, triangle de
faiblesse, étoile de lames, œil barré, mâchoire, carrés emboîtés, trois lobes gonflés, sangsue enroulée, croix, araignée.

| Sort | Effet |
|---|---|
| **Collet de ronces** (Bramble Snare, commun) | Poison et lenteur. |
| **Glyphe de faiblesse** (Hex Glyph, commun) | Faiblesse II et coups ralentis. |
| **Saigneur** (Bloodletter, peu commun) | Des pointes qui blessent, affaiblissent et ralentissent. |
| **Mine de suie** (Soot Mine, peu commun) | Un nuage noir : cécité et marque lumineuse sur tous les ennemis proches (3,5 blocs). |
| **Mâchoire de rouille** (Rust Jaw, rare) | Rouille et armure brisée. |
| **Piège à écho** (Echo Trap, rare) | Se déclenche 5 fois, sur chaque ennemi qui passe ; à chaque reprise du même ennemi, lenteur et faiblesse montent d'un cran (jusqu'à III). |
| **Porteur de peste** (Plague Carrier, rare) | Poison et faim ; pendant 8 s la victime transmet la peste aux ennemis proches. |
| **Piège sangsue** (Leech Trap, épique) | Flétrissement ; tant qu'il dure, le lanceur se soigne chaque seconde. |
| **Champ de mines** (Minefield, épique) | Sept mines autour du point visé, chacune une malédiction différente. |
| **Fil invisible** (Unseen Wire, commun) | Un fil tendu à la cheville (3,2 blocs) : le premier ennemi trébuche, ralenti et marqué un court moment. **Personne ne le voit, sauf celui qui l'a posé.** |
| **Dard silencieux** (Silent Dart, commun) | Un dard caché dans le sol : petits dégâts et 3 s de poison. **Personne ne le voit, sauf celui qui l'a posé.** |
| **Toile maudite** (Cursed Web, ultime) | Une toile de 10 blocs : toutes les 2 s, chaque ennemi dedans subit une nouvelle malédiction, à tour de rôle. |

### Magie de la Bourrasque (Gale)

Neuf sorts d'air si dense qu'il **déforme la lumière** : des lignes qui ondulent, claires sur sombres, à travers lesquelles le
monde semble trembler, d'un **violet léger**, et un fil blanc là où l'air tranche. Livre : **Codex of the Violet Gale** ;
focus : plume, membrane de phantom, bâton de breeze, charge de vent. Aucune invocation.

| Sort | Effet |
|---|---|
| **Air Slash** (tranche d'air, commun) | Une lame d'air part tout droit (≈ 21 blocs), inclinée au hasard, avec ses images rémanentes, et tranche tout ce qu'elle traverse. |
| **Air Sphere** (sphère d'air, peu commun) | Une boule d'air comprimé (coques d'air déformé tournant autour d'un cœur lumineux) éclate sur la première créature ou le premier mur : dégâts et projection sur 4 blocs. |
| **Sweeping Gale** (coup de pied au sol, commun) | Une vague de vent basse court au ras du sol sur 11 blocs, visant les jambes : dégâts, la cible est soulevée et ralentie. |
| **Cutting Dash** (dash tranchant, peu commun) | Le lanceur file **14 blocs** devant lui (1.12.0 : distance fixe, c'est le jeu du joueur qui le déplace ; avant, la vitesse venait du serveur et le sol la mangeait, le dash tombait court) dans un large sillage d'air déformé traversé de lames, et tranche tous ceux qu'il frôle (2,6 blocs). |
| **Crushing Gravity** (soumis à la gravité, rare) | L'air pèse sur une **grande zone** visée (8 blocs de rayon, ~6 s) : les ennemis dessous sont **cloués sur place**, sans **aucun dégât** (1.12.0) : courbés, forcés accroupis sous le poids (les joueurs aussi, et tout le monde les voit baissés ; les créatures sont écrasées, les humanoïdes penchés), incapables de bouger ou de sauter. Effet tout en lumière : sol fissuré de lumière, ondes de pression qui se referment, lentille lumineuse au-dessus d'où tombent des anneaux, un anneau qui presse chaque victime. |
| **Cor Leonis** (légendaire) | Mode « typhon humain » : pendant 10 à 16 s, des lames d'air tranchent sans fin autour du lanceur dans toutes les directions (4,5 blocs), dans un mur d'air tourbillonnant ; il court plus vite. *Cor Leonis* est le nom latin ancien de l'étoile Régulus. |
| **Air Pellets** (rafale de billes, peu commun, 1.12.0) | 14 petites billes d'air comprimé tirées à la suite, très vite, là où l'on regarde pendant qu'on tire (on peut viser en tirant) ; chacune frappe la première créature sur son chemin et éclate. |
| **Multi Air Slash** (multi-tranche, rare, 1.12.0) | Un éventail de 5 à 8 lames d'air lancées d'un coup, chacune inclinée à sa façon, qui se croisent et tranchent tout ce qu'elles traversent. |
| **Giga Air Slash** (giga-tranche, épique, 1.12.0) | Une seule lame d'air **géante** (11 blocs de large), lente, qui traverse tout, murs compris, sur ≈ 25 blocs ; elle tranche et repousse tous ceux qu'elle touche et laisse un sillon de lumière au sol. |

### Magie des Anneaux (Rings)

Sept sorts d'arts martiaux autour de **huit anneaux** de bronze sombre incrustés d'or, portés en bracelets sur les
avant-bras (on les voit apparaître sur les bras du lanceur quand il utilise ces sorts, puis disparaître), où court une
**ligne de feu**. **Chaque sort prend autant d'anneaux que sa place dans le livre** (le premier 1, le deuxième 2 … le septième 7),
et ils manquent aux avant-bras tant que le sort dure. Anneaux, chaînes, étincelles et cercles sont en **blocs et en pixels**
(`client/render/RingArt.java`, `tools/ring_assets.py`). Inspiré du combat aux anneaux des films d'arts martiaux, avec un design original (pas de
« Dix Anneaux », ni personnage, ni couleurs reprises). Livre : **Codex of the Eight Rings** ; focus : chaîne, pépite de
fer, pépite d'or. Aucune invocation.

| Sort | Effet |
|---|---|
| **Ring Throw** (lancer d'anneau, commun) | **1 anneau**, cerclé d'une lame de feu, part en tournoyant (16 blocs), frappe tout ce qu'il traverse, puis **revient dans la main** en frappant encore au retour. |
| **Ring Volley** (salve d'anneaux, peu commun) | **2 anneaux** partent ensemble, un de chaque bras, en se croisant, là où l'on regarde ; chacun **s'incurve vers l'ennemi le plus proche** de sa route, frappe et revient. |
| **Ring Lash** (fouet d'anneaux, peu commun) | **3 anneaux** sur une **chaîne ardente** fouettée en arc devant soi (7,5 blocs) : ceux qu'elle attrape sont frappés et **tirés vers le lanceur**. |
| **Ring Bulwark** (rempart d'anneaux, rare) | **4 anneaux** devenus de grands cerceaux tournent autour du lanceur (comme une sphère armillaire) pendant 6 à 9 s : les **projectiles** qui approchent sont abattus, les coups reçus sont réduits (Résistance II), et ceux qui s'approchent sont repoussés. |
| **Ring Strike** (frappe des anneaux, rare) | **5 anneaux** se dressent l'un derrière l'autre comme un canon ; le coup les traverse et envoie des **ondes de choc en cône** (9 blocs) qui frappent et projettent tout ce qu'elles touchent. |
| **Ring Ascent** (envol des anneaux, peu commun) | **6 anneaux** tournent sous les pieds comme un réacteur et **projettent le lanceur en l'air et vers l'avant** (pas de dégâts de chute) ; à l'atterrissage, une onde de choc (4,5 blocs). Comme le dash, c'est le jeu du joueur qui le lance (hauteur toujours la même). |
| **Ring Maelstrom** (maelström d'anneaux, légendaire) | **7 anneaux** deviennent **géants** et tournent en entonnoir au-dessus de l'endroit visé (6 blocs de rayon, 8 à 11 s) : ils aspirent tout ce qui est autour vers le centre et le broient, puis **s'écrasent ensemble au sol** dans une grande onde de choc. |

### Autres (Others)

L'école des petites magies : les sorts qui n'avaient pas assez de compagnons pour une école à eux sont rangés ici,
dans un seul livre, le **Codex of Others** (focus : verre teinté, vitre, œil de l'Ender, poudre d'os, bloc de mousse,
azalée fleurie, sporophore, charbon de bois, charbon, feu de camp des âmes). Dix sorts, aucune invocation : les quatre
sorts de **plantes**, les cinq sorts de **fumée** du Dispersement (fumée dessinée comme une peinture, pleine et
dentelée, bleu nuit, bleu roi et cyan, touches de rose ; chaque sort roule en plus des **nuages de fumée bleue**
autour de lui) et le **Couloir de lumière**, seul reste de l'Aberration.

| Sort | Effet |
|---|---|
| **Floraison d'épines** (Thorn Bloom, commun) | Un bouton sort du sol, s'ouvre en grande fleur et projette ses épines tout autour. |
| **Nuage de pollen** (Pollen Cloud, peu commun) | Un nuage de pollen doré : les ennemis éternuent, titubent et faiblissent ; vous et vos alliés dedans êtes soignés. |
| **Salve de graines** (Seed Volley, peu commun) | Un éventail de graines qui se plantent, germent en vesses-de-loup et éclatent en spores empoisonnées. |
| **Photosynthèse** (Photosynthesis, rare) | Un rayon de soleil tombe sur vous : vous et vos alliés proches êtes soignés chaque seconde, deux fois plus à ciel ouvert le jour. |
| **Wisp Shot** (tir de volute, commun) | Un nœud de fumée autour d'une flamme cyan part tout droit et éclate sur la première créature : dégâts, et tout ce qui est autour (2,6 blocs) est **aveuglé** (les créatures perdent leur cible). |
| **Smoke Step** (pas de fumée, peu commun) | Le lanceur éclate en fumée et **réapparaît plus loin** (10 blocs + 1 par niveau, s'arrête avant un mur), invisible un instant ; ceux qui sont à côté du départ ou de l'arrivée sont aveuglés et blessés. |
| **Smoke Nova** (nova de fumée, peu commun) | Un anneau de fumée jaillit autour du lanceur au ras du sol (6 blocs) : dégâts, projection et aveuglement ; une flamme cyan au centre. |
| **Smoke Cyclone** (cyclone de fumée, rare) | Un tourbillon de rubans et de volutes au-dessus de l'endroit visé (4,5 blocs, 7 à 10 s) aspire et soulève ceux qui sont autour, les aveugle et les broie. |
| **Dispersal Form** (forme dispersée, légendaire) | Le lanceur **devient fumée** (8 à 12,5 s) : une **grande brume** se répand autour de lui (près de 5 blocs de rayon, 3 de haut) et le suit, et il **disparaît dedans** (son corps n'est plus dessiné, Epic Fight compris) ; les nuages du bord se déchirent et s'en vont, d'autres reviennent ; difficile à voir et à blesser (Résistance III, invisibilité), plus rapide ; ceux qui le touchent sont aveuglés et blessés. Vue par ses propres yeux, la brume reste au ras du sol pour qu'il voie où il va. |
| **Light Corridor** (couloir de lumière, peu commun) | Le lanceur fonce (16 blocs) dans un tunnel de traînées de lumière de toutes les couleurs, vers une porte de lumière blanche, et frappe tout le long. C'est le jeu du joueur qui le déplace : distance toujours la même. |
### Poings Spectraux (Spirit Fists)

Sept sorts de **mains fantomatiques géantes** : une eau claire et lumineuse **à travers laquelle on voit**, parcourue de
courants, de longs doigts griffus plus sombres au bout, un avant-bras qui **part en lambeaux**. Elles jaillissent de
**portails violets tourbillonnants** (d'après les images de référence données : formes, modèles et couleurs originaux). Livre : **Codex of
the Spirit Fists** ; focus : émeraude, éclat d'améthyste, perle de l'Ender. Aucune invocation.

| Sort | Effet |
|---|---|
| **Spirit Jab** (direct spectral, commun) | Un poing jaillit d'un portail à l'épaule et frappe droit devant (12 blocs) : la première créature touchée est blessée et projetée. |
| **Portal Barrage** (barrage de portails, peu commun) | Des portails s'ouvrent tout autour de l'endroit visé (24 blocs) et **six poings** en sortent l'un après l'autre pour frapper ceux qui s'y trouvent. |
| **Upheaval Gate** (porte du soulèvement, peu commun) | Un portail s'ouvre au sol visé et un poing en jaillit en **uppercut** (2,6 blocs) : dégâts, et ceux qui sont dessus sont projetés en l'air. |
| **Crushing Palm** (paume écrasante, peu commun) | Une **main ouverte** s'abat d'un portail au-dessus de l'endroit visé (3,5 blocs) : dégâts et **lenteur** 4 s. |
| **Jade Grasp** (étreinte de jade, rare) | Une main monte d'un portail sous la créature visée et **se referme sur elle** : tenue sur place 3 s et plus (serrée de temps en temps), puis **écrasée**. |
| **Guardian Fists** (poings gardiens, rare) | **Deux poings** flottent aux épaules du lanceur (12 s et plus) et frappent tour à tour qui s'approche à moins de 6 blocs. |
| **Colossus Descent** (descente du colosse, légendaire) | Un **poing colossal** tombe d'un immense portail dans le ciel sur l'endroit visé : onde de choc sur 7 blocs, cristaux qui jaillissent du sol, tout est projeté. |

### Magie Polluée (Polluted)

Du **mana rouge corrompu** : de vrais **nuages de fumée rouge sang**, doux et épais, que traversent de grands **éclairs
rouges** qui les illuminent de l'intérieur. Quatre sorts, **tous de zone**, chacun sa spécialité. Ils sont faits
pour **dévaster**, et **pas du tout pour se battre en groupe** : la fumée **n'épargne que son lanceur**. Alliés,
coéquipiers (même dans une équipe sans tir ami) et créatures du lanceur la respirent et sont frappés comme les autres
(seuls les joueurs en créatif ou en spectateur y échappent). L'infobulle de chaque sort le rappelle en rouge.

**Respirer la fumée** (toutes les demi-secondes pour qui est dedans) : **cécité** immédiate (les quatre sorts), **poison** (les morts-vivants, que le poison
n'atteint pas, sont **desséchés** à la place), **nausée** dès qu'on y est resté une seconde, puis **lenteur** si l'on y
reste trop : I après 3 s, II après 6 s, III après 10 s. Trois secondes hors de la fumée et le compte repart de zéro.

| Sort | Spécialité | Effet |
|---|---|---|
| **Red Miasma** (miasme rouge, peu commun) | la zone qui dure | Un nuage de fumée rouge sang s'étend là où l'on vise (24 blocs) et y reste (rayon 4,5 à 6,5 blocs, 9 à 13 s) : tous ceux qui sont dedans la respirent, et toutes les 1,5 s un éclair rouge en sort et frappe l'un d'eux (4 à 8 dégâts). Poison II à partir du niveau 4. |
| **Contagion** (rare) | ce qui se propage | Un jet de fumée rouge s'accroche à la créature regardée (24 blocs ; amie ou ennemie) et la mord chaque seconde (2 à 6 dégâts). Chaque seconde, il **saute à tous ceux qui s'approchent à moins de 3,5 blocs** d'un contaminé, puis d'eux aux suivants (jusqu'à 12), des éclairs de l'un à l'autre ; 7 à 11 s. Le lanceur n'est jamais pris. Sans créature en vue, le sort ne part pas (message sur la barre d'action). |
| **Crimson Storm** (tempête écarlate, épique) | le corps à corps | Le lanceur devient l'**œil d'une tempête** : trois bras de nuages tourbillonnent autour de lui (6 blocs, 6 à 8 s, il le suit), des croissants d'éclairs rouges tournent dedans, et toutes les 0,6 s des éclairs frappent les **4 plus proches**, quels qu'ils soient (5 à 9 dégâts), et les repoussent. Tous ceux qui sont dedans respirent la fumée. |
| **Scarlet Collapse** (effondrement écarlate, légendaire) | la dévastation | Une graine de mana rouge tombe là où l'on vise (28 blocs) ; un anneau de fumée au sol montre jusqu'où elle frappera (9 à 11 blocs). Pendant **3 s** elle **attire** la fumée et tout le monde vers elle, puis elle **éclate** : 16 à 24 dégâts au centre (moitié au bord), projetés au loin, cécité, poison II, nausée 12 s, lenteur II 5 s ; un miasme reste là où elle a éclaté (6 s). |

Livre : **Codex of Polluted Mana** (cuir noir et cramoisi, ferrures de fer noirci, un éclair rouge qui tombe d'un nuage de
fumée sur les couvertures, un rubis au cœur ; 8 emplacements) ; focus : redstone, bloc de redstone, œil d'araignée
fermenté, verrue du Nether. Aucune invocation. Fumée, icônes, livre et anneau dessinés pour l'addon
(`tools/pollution_assets.py`, `tools/smog_kit.py` pour les nuages).

### Griffes du Fléau (Plague Claws)

Des **griffes d'énergie rouge sang**, bordées d'un **vert toxique lumineux**, courbées, acérées et déformées, qui laissent
des **traînées d'énergie** derrière elles et tournent en cercles (d'après la planche de référence donnée : formes et
couleurs originales). Style brutal, sauvage et surnaturel. Leurs blessures **empoisonnent**. Livre : **Codex of the
Plague Claws** (cuir rouge sang, ferrures de bronze noirci, trois griffures vertes en travers des couvertures, une gemme
verte ; 8 emplacements) ; focus : os, œil d'araignée, boule de slime, patte de lapin. Aucune invocation.

| Sort | Effet |
|---|---|
| **Predator's Rake** (griffure du prédateur, commun) | Trois griffes écarlates et vertes jaillissent des doigts du lanceur et lacèrent en arcs courbés tout ce qui est devant lui (cône de 5,5 blocs) : dégâts, léger recul, poison 3 s. |
| **Circular Rend** (déchirement circulaire, peu commun) | 4 à 6 griffes apparaissent autour du lanceur et tournent à grande vitesse (7 à 11 s, elles le suivent) : un cercle de lames qui frappe et **repousse** quiconque s'approche à moins de 3,6 blocs (au plus une fois par demi-seconde chacun). |
| **Judgment Claw** (griffe du jugement, rare) | Une **immense griffe spectrale** apparaît dans les airs au-dessus de l'endroit visé (28 blocs), y reste un instant (marque au sol), puis **s'abat** (1,4 s après) : explosion rouge et verte sur 5 à 6 blocs, dégâts (moins au bord), projetés en l'air, poison II 4 s. |
| **Rain of Lacerations** (pluie de lacérations, rare) | 7 à 11 petites griffes se rassemblent en éventail derrière le lanceur, puis sont **projetées l'une après l'autre** vers les ennemis les plus proches (18 blocs ; droit devant s'il n'y en a pas), chacune sur sa **trajectoire courbe** imprévisible ; chacune frappe le premier ennemi qu'elle touche. |
| **Void Claws** (griffes du néant, légendaire) | Le lanceur rassemble sa magie : **cinq griffes gigantesques** apparaissent autour de lui, reliées à ses mains par des fils d'énergie, puis **convergent** d'un coup vers l'endroit visé (26 blocs) et y libèrent une **gigantesque décharge** (2 s après le lancement) : 7 à 8 blocs, gros dégâts (moitié au bord), projetés au loin, poison II 6 s. |

Griffes, traînées, anneaux et icônes dessinés pour l'addon (`tools/claw_assets.py`).

### Obsidienne du Désastre (Disaster Obsidian)

De l'**obsidienne volcanique** : noir profond, violet sombre, une lueur **magenta** qui monte de ses racines, en **pics
acérés** et en **formations à facettes**, **opaques et presque noires comme la vraie obsidienne** (un léger reflet violet sur
leurs arêtes), qui sortent du sol et y rentrent (jamais en fondu : c'est de la pierre). Style brutal, minéral, destructeur et majestueux (d'après la planche de référence donnée : formes et couleurs
originales). Livre : **Codex of Disaster Obsidian** (couvertures de verre noir-violet, ferrures de fer, un amas de pics
éclairé de magenta, une gemme magenta ; 8 emplacements) ; focus : obsidienne, obsidienne pleureuse, éclat d'améthyste,
crème de magma. Aucune invocation.

| Sort | Effet |
|---|---|
| **Obsidian Eruption** (éruption d'obsidienne, peu commun) | Des pics d'obsidienne **jaillissent du sol** sous la cible (24 blocs) en un amas de pointes (rayon 2,75 à 3,75 blocs), des éclats volent : dégâts, **projetés en l'air**, lenteur II 3 s. Les pics restent 3 s puis rentrent dans le sol. |
| **Dark Bastion** (bastion obscur, rare) | Une **forteresse de pics** s'élève autour du lanceur (16 pics penchés vers l'extérieur, un anneau intérieur, 4 grandes flèches ; 3,4 blocs, 8 à 12 s) : le lanceur et ses alliés dedans ont **Résistance II**, ce qu'on lance dessus **s'arrête** au bord, et les ennemis aux pics sont blessés (une fois par seconde) et **repoussés**. |
| **Circle of Torment** (cercle de supplice, épique) | Des pics sortent **en cercle** autour du lanceur (7 blocs), puis **se referment** vers le centre en 2 s en entraînant les ennemis pris dedans (ils ne peuvent pas sortir), jusqu'à former une **cage de cristal** (pointes qui se rejoignent au-dessus) : ceux qui y sont enfermés sont ralentis (IV) et **mordus chaque seconde**, 4 à 6 s. Le lanceur n'est pas retenu. |
| **Cataclysm Lance** (lance du cataclysme, légendaire) | Le lanceur rassemble l'obsidienne en une **gigantesque lance d'obsidienne** devant lui (0,8 s, des pics plus petits se resserrent autour), puis la **projette** droit devant (jusqu'à 50 blocs) : au premier obstacle ou ennemi, elle **éclate en fragments** (rayon 5 à 6 blocs) : gros dégâts (moitié au bord), projetés au loin. |

Obsidienne, anneaux et icônes dessinés pour l'addon (`tools/obsidian_assets.py`).

### Arithmancie (Arithmancy)

Une magie **mathématique**, **or sur noir** : cercles, polygones, bandes de symboles et d'équations (π, Σ, ∞, ∫,
e^iπ+1=0…) tracés dans les airs, dessinés trait par trait (d'après la planche donnée : formes et couleurs originales).
Livre : **Codex of Arithmancy** (couvertures noires, ferrures dorées, un diagramme doré de cercles et de polygones ;
8 emplacements) ; focus : horloge, boussole, lingot d'or, éclat d'améthyste. Aucune invocation.

**L'opérateur** change la **structure** des sorts. Touche **R** (réglable dans les contrôles) : **×** → **÷** → **√** ;
il s'affiche à côté de la barre d'objets et en grand quand il change. La touche ne marche **que si le Codex
d'Arithmancie est équipé** (emplacement du grimoire) **ou en main** ; sans lui (ou depuis un parchemin), les sorts se
lancent dans leur forme de base, sans opérateur. **×** coûte 80 % de mana en plus, **÷** 40 % de moins, **√** 25 % de
plus (s'il manque du mana pour l'opérateur, le sort part sans lui). Gardé avec le joueur (revient à × après une mort).

| Sort | Effet | × multiplication | ÷ division | √ racine carrée |
|---|---|---|---|---|
| **Singularity** (singularité, peu commun) | Un **cercle mathématique** se dessine dans les airs autour de la cible (24 blocs) ; une **singularité** lumineuse se comprime en son centre et **attire** les ennemis (0,6 s), puis se **libère** en une onde : dégâts et projection tout autour (rayon 3,3 à 4,8 blocs). | **3 singularités** côte à côte (80 % des dégâts chacune) | **7 petites** dispersées (40 %, rayon moitié) | **une seule**, petite (rayon 60 %) mais **×2,2** dégâts, attraction plus forte |
| **Euclid's Theorem** (théorème d'Euclide, rare) | Une immense **figure géométrique** (dôme de triangles, anneaux, polygones au sol) forme une **barrière** qui **suit** le lanceur (8 à 15,5 s) : elle **encaisse les coups** à sa place et arrête les projectiles ennemis ; elle **s'adapte** : chaque coup d'un type déjà reçu lui coûte moins (−18 % par coup, jusqu'à −65 %). Elle se brise quand elle est usée. | **2 couches**, deux fois plus solide | une **petite barrière** sur le lanceur et sur **chaque allié** à 10 blocs (6 au plus), 45 % chacune | **serrée** autour du lanceur, **×2,2** plus solide, **renvoie** les projectiles |
| **Infinity** (infini, épique ; 1,5 s d'incantation) | Un **gigantesque cercle** se déploie dans le ciel au-dessus de la cible (40 blocs), symboles et équations tournant autour ; des **points d'énergie** frappent l'un après l'autre (14 à 22), de plus en plus près d'un même point, puis une **grande décharge** lumineuse tombe là (rayon 6 à 8). | **2× plus d'impacts**, plus rapides, décharge plus forte | impacts **2× plus étalés**, plus faibles, **sans décharge** | **aucun impact** : toute l'énergie en **une décharge colossale** (×7,5) sur un petit point |

Quatre sorts **plus légers** (peu de mana, petits dégâts ; l'opérateur ne les change pas) :

| Sort | Effet |
|---|---|
| **Tangent** (commun) | Une **ligne droite** depuis la main (22 blocs) ; sur un mur elle **repart à l'angle où elle est arrivée** (2 fois au plus). Le premier ennemi touché prend un petit coup, +25 % par mur touché. |
| **Perimeter** (commun) | Un **carré** au sol (4,2 à 5 blocs) dont les côtés se **referment** (0,8 s) : petit coup et Lenteur II (2 s) pour qui est resté dedans. |
| **Prime Numbers** (peu commun) | Les coups du lanceur sur la cible sont **comptés** : le 2e, le 3e, le 5e et le 7e font plus mal. |
| **Remainder** (peu commun) | Pendant 5 à 7 s, la vie perdue est **additionnée** ; à la fin, 35 % en revient (plafonné). |

**La prédiction** (trait unique de l'école) : avec le **Codex d'Arithmancie** équipé ou en main, l'arithmancien **calcule les coups** avant
qu'ils n'arrivent et s'écarte. Seulement les coups venus **de devant**, et plus il y a de monde en face, plus le calcul est dur :
**40 %** face à un ennemi, 16 % face à deux, 10 % face à trois, 7 % face à quatre. Un coup prédit prend 6 de mana, et il faut une seconde
pour calculer le suivant.

Traits, bandes de symboles, icônes et codex dessinés pour l'addon (`tools/arithmancy_assets.py`).

### Chronomancie (Chronomancy)

La magie du **temps**, toute dessinée comme **Time Loop** : **anneaux dorés de soixante graduations** balayés de lumière orange,
aiguilles crème, horloges flottantes, perles d'ambre, et ce que le temps retient qui scintille (formes et couleurs originales). Symbole :
un cadran entouré de cercles concentriques. Livre : **Codex of Chronomancy** (couvertures de bronze, un cadran doré en
cercles concentriques, une gemme d'ambre ; 8 emplacements) ; focus : horloge, lingot de cuivre, pépite d'or, fiole
vide. Aucune invocation.

| Sort | Effet |
|---|---|
| **Chronos** (ralentissement, peu commun) | Un **cadran temporel** se dessine au sol sous la cible (24 blocs ; rayon 4,4 à 6,4 blocs, 7 à 12 s) : un grand anneau doré, un plus petit qui tourne à l'envers, une horloge presque arrêtée au-dessus. Dedans, le temps s'écoule bien plus lentement : les ennemis ont **Lenteur IV** et **Fatigue III** (réactions lentes), leur élan est freiné, les **projectiles** ennemis qui le traversent **ralentissent**. |
| **Tempus** (accélération, rare) | Le lanceur **accélère son propre temps** (8 à 16 s) : **Vitesse** II à IV, **Célérité II**, saut, **coups plus rapides** (+60 % de vitesse d'attaque) ; un cadran rapide sous ses pieds, des engrenages qui tournent autour de lui. **À ses yeux, le monde semble presque immobile** : son écran se teinte de bleu pâle, assombri aux bords, les chiffres d'une grande horloge tournent lentement autour. |
| **Ruptura** (faille chronologique, rare) | Une **faille temporelle** se déchire devant le lanceur (0,7 s, des éclats d'horloges en jaillissent), puis libère une **vague** d'énergie et de chiffres qui file droit devant (20 à 28 blocs). Les ennemis touchés subissent des dégâts et sont pris dans une **boucle temporelle** : pendant 3 s, ils sont **ramenés là où la vague les a frappés**, encore et encore (toutes les 0,75 s). |
| **Vestigium** (rémanence, épique) | Le lanceur laisse derrière lui des **rémanences temporelles** (3 à 5, 7,5 à 12 s) : des **silhouettes pâles** de lui-même qui **rejouent ses gestes** avec un temps de retard (sa démarche, ses coups). Les monstres qui le visaient **perdent sa trace** et partent vers l'endroit où il était (toutes les 1,5 s). |
| **Time Loop** (boucle, rare) | L'ennemi visé (24 blocs) est pris dans une **boucle de 3 secondes** : à chaque tour (3 à 5), il est ramené là où il était, et 60 % des coups reçus le frappent à nouveau. (Vient du Cosmos.) |

Icônes et codex dessinés pour l'addon (`tools/chronomancy_assets.py`).

**`/arcanes marchesurleau`** (staff) : l'eau porte le joueur comme un sol (comme la lave pour un arpenteur) ; accroupi, il y entre
normalement. Seul : bascule pour soi ; `/arcanes marchesurleau <joueurs> [oui|non]` pour d'autres.

**`/arcanes pardonrunes [joueurs]`** (staff) : lève les prix des runes d'Alchimie (les 10 minutes sans magie du Dôme Arcanique, la
cécité de la Pierre Philosophale, le vide du Portail du Jugement). Seul : pour soi.

**Meule** : la lame est maintenant posée sur la meule, le long de sa jante, et va et vient pendant qu'on appuie.

### Terre et Roche (Earth and Stone)

Treize sorts de pierre, d'après la fiche donnée. Tout ce qui sort du sol porte **les textures de Minecraft** (granit, ardoise,
basalte, obsidienne, or brut, minerais…), donc celles du pack de ressources du joueur ; les blocs soulevés
sont ceux du terrain. Livre : **Codex of Earth and Stone** ; focus : granit, boule d'argile, ardoise des abîmes, silex.
Aucun sort ne modifie le terrain, sauf la lance, qui casse le verre, les feuilles et la glace si la casse est permise.

| Sort | Effet |
|---|---|
| **Seismic Strike** (peu commun) | Un coup au sol : la terre se **fend** devant le lanceur (14 à 21 blocs), les blocs se soulèvent l'un après l'autre et projettent ceux qui s'y tiennent (ralentis 2,5 s). L'onde perd de sa force en avançant : 65 % de dégâts en moins au bout. |
| **Granite Bastion** (rare) | Des plaques de granit se referment sur les bras, les jambes et le torse, 24 à 44 s. Relancer près de roches ajoute une **couche** (3 au plus) : chacune donne +6 d'armure, +2 de robustesse et 25 % de résistance au recul, mais ralentit de 9 %. Relancer accroupi laisse tout tomber. |
| **Schist Lance** (rare) | Des dalles s'assemblent en une **grande lance** au-dessus de l'épaule, puis elle part (48 blocs) et traverse jusqu'à 6 blocs fragiles (verre, feuilles, glace). Relancer avant l'impact la **brise en 7 éclats** (30 % des dégâts chacun). |
| **Telluric Prison** (rare) | Des piliers de roche jaillissent et se referment en **cage** sur la cible (5 à 8 s) : elle ne peut ni bouger ni sauter, mais peut encore lancer des sorts. Accroupi : un **enclos** de 4,5 blocs de rayon pour plusieurs ennemis. À la fin, la prison s'écroule sur ceux qui y sont. Un boss n'est que ralenti. |
| **Obsidian Dance** (épique) | **8 éclats d'obsidienne** tournent autour du lanceur, 16 à 26 s. Relancer envoie 3 éclats sur l'ennemi regardé, ou un sur chacun des ennemis proches ; accroupi, ils se fondent en une **grande lame** qui balaie devant lui (150 % des dégâts, 6,5 blocs). |
| **Colossus Stride** (épique) | Bras et jambes de basalte, veines d'or sous la peau, 24 à 40 s : coups plus forts, armure +4, marches montées sans sauter. **Atterrir fait trembler le sol** (d'autant plus que la chute est haute). Immobile, on **s'ancre** : au bout de 3 s, plus rien ne fait reculer. Relancer pour y mettre fin. |
| **Titan's Judgment** (ultime, légendaire) | Le sol craque et une **main de pierre géante** aux veines d'or en sort, puis **s'abat** sur les ennemis (rayon de 6 à 10 blocs). Plus il y a de roche et de terre dessous, plus elle est grande et forte (de 60 à 150 % des dégâts). Le lanceur en sort épuisé 12 s : mana, sorts et gestes ralentis. |
| **Burrow** (rare) | Le lanceur **plonge dans le sol** (terre ou roche) et y court deux fois plus vite, hors d'atteinte, 5 à 9 s : on ne voit de lui qu'une **butte de vrais blocs** qui se soulève sur son chemin. Relancer ou frapper : il **jaillit** et projette en l'air ceux qui sont là (3,6 blocs). |
| **Uproot** (rare) | Un **morceau du terrain** (15 blocs, ceux qui sont là) est arraché et flotte au-dessus de sa tête. Relancer le **lance** où il regarde : il se brise sur les ennemis (4,2 blocs). Le sol redevient intact. |
| **Quicksand** (peu commun) | Le sol visé devient un **tourbillon de sable** (3,9 à 5,4 blocs, 6,7 à 10 s). Ceux qui y marchent s'y **enfoncent** peu à peu : ralentis, puis retenus, et blessés d'autant plus qu'ils sont profonds. |
| **Petrify** (épique) | La pierre grimpe des pieds à la tête de l'ennemi visé (18 blocs) : une **statue de lui-même** en pierre de Minecraft, 3,5 à 5,5 s, qui se fissure avec le temps. Le premier coup la **brise** et compte 75 % de plus. Un boss n'est que ralenti. |
| **Rockslide** (rare) | **6 rochers** sortent de terre côte à côte et **roulent** (18 à 28 blocs), descendent et montent les marches, et renversent tout sur leur passage. |
| **Rising Pillar** (peu commun) | Un **pilier de blocs du terrain** jaillit sous l'ennemi regardé et l'envoie dans le ciel ; accroupi (ou sans ennemi), il jaillit **sous le lanceur** et le propulse. 3 à la suite. |

Avec Epic Fight, les plaques du bastion et du colosse suivent les bras et les jambes qu'il anime. Icônes, codex, veines de la
peau et sons : `tools/terra_assets.py`.

### Vide (Void, l'école de l'Éclipse)

INSPIRÉ de l'idée d'une obscurité vivante et des images données (formes, textures et sons originaux ; aucun nom ni logo
repris). La matière de l'école est un **noir absolu** qui ne prend aucune lumière, dont les bords partent en fumée ; ni
étoile ni nébuleuse, seulement un filet de lumière froide ici et là et de petits yeux blancs dans le noir. Livre : **Eclipse
Codex** ; focus : œil de l'Ender, obsidienne pleureuse, éclat d'écho, teinture noire.

**Une magie pour le staff et les événements.** Elle est volontairement **surpuissante**. Ses parchemins ne se fabriquent pas et
ne se trouvent pas, et un joueur ordinaire qui en reçoit un ne peut pas s'en servir : le Vide ne lui répond pas. Peuvent
l'utiliser les opérateurs (niveau 2), le propriétaire d'un monde solo, les créatures à qui on l'a donnée, et ceux que le
staff désigne :

| Commande (opérateur) | Effet |
|---|---|
| `/arcanes void donner <joueurs>` | Le Vide leur répond désormais, même après leur mort. |
| `/arcanes void retirer <joueurs>` | Il ne leur répond plus. |
| `/arcanes void liste` | Ceux à qui il répond, parmi les joueurs connectés. |
| `/arcanes void peur <joueurs> <secondes>` | Ils ont peur (voir plus bas), sans que personne lance rien ; `0` pour arrêter. |

**La peur.** Près de quelqu'un qui use du Vide, tous les autres joueurs ont peur : **la lumière baisse** depuis les bords, les
couleurs partent, ils entendent **leur cœur**, plus vite à mesure qu'il approche, et de temps en temps **une ombre floue passe
au bord de l'écran**. Le lanceur ne voit pas cela. Les ombres et les battements suivent l'option « Effets de distorsion » du jeu.
Les créatures ordinaires (moins de 100 de vie) s'enfuient devant The Other et Total Eclipse.

| Sort | Effet |
|---|---|
| **Black Rift** | Le monde se **déchire** là où vise le lanceur (26 blocs) : une entaille noire, debout, 4,5 à 6,5 s. Elle **aspire** les ennemis (7 blocs), mord ceux qui la touchent et **avale les projectiles** qui passent près d'elle. Relancer le sort pour **en ressortir** : elle se referme d'un coup sur tous ceux qui sont autour (4,5 blocs), 20 % plus fort par projectile avalé (jusqu'à 5). |
| **Erasure** | L'air se fend jusqu'à l'ennemi visé (24 blocs) et un pilier de noir l'**écrase dans sa propre ombre** : hors du monde 2,8 à 4,3 s, il ne peut ni agir ni être touché. Plus il est blessé, plus le coup est lourd (jusqu'à ×3) ; sous 20 % de sa vie, il ne se relève pas (sauf un boss). |
| **World in Hand** | L'ennemi visé (14 blocs) est **enfermé, minuscule, dans une boule de noir** au-dessus de la paume, 4 à 8 s. Relancer le sort la **jette** : elle éclate à l'impact (4 blocs). Pas sur les boss. |
| **Devouring Tendrils** (maintenu) | **Huit gros membres noirs**, crochus, sortent d'une flaque de noir **derrière** le lanceur, passent au-dessus de ses épaules et frappent où il regarde (30 blocs), chacun à son rythme. Ils **s'enroulent** autour de 8 ennemis au plus, les promènent au gré du regard et les **fracassent au sol** quand on relâche. |
| **Total Eclipse** (ultime) | Un **soleil noir** couvre l'autre dans le ciel, avec sa couronne ; le monde n'a plus de couleur (39 à 51 blocs, 27 à 39 s). Toutes les 2,8 s, **l'ombre de chaque ennemi se lève derrière lui et le frappe**. Puis la **totalité** : plus rien que des yeux blancs dans le noir, personne ne peut bouger, et un coup dont peu se relèvent (400 %). Relancer : la totalité tout de suite. |

**Le vide pur** (8 sorts, même école, même livre). INSPIRÉ des images données (une silhouette d'un noir total, deux points
blancs pour les yeux, une cape déchirée, une main tendue, des ombres floues ; aucun nom ni emblème repris). Formes dures, noir
absolu, et une fumée fine comme de l'encre dans l'eau.

| Sort | Effet |
|---|---|
| **Black Halo** (ultime) | Un **soleil noir** hérissé de pointes se tient dans le dos du lanceur, 20 à 30 s. Toutes les 0,9 s, une de ses pointes traverse l'ennemi le plus proche devant lui (18 blocs). Relancer (5 fois) le **lance** à plat : un disque de 2,7 blocs de rayon file à 24 blocs, coupe tout, et revient en coupant encore. |
| **The Other** (ultime) | Le lanceur **ne change pas**. Derrière lui se tient sa propre forme, noire, plus grande, en cape, deux points blancs pour les yeux (35 à 55 s). Qui il frappe, **elle le frappe aussi**. Relancer : elle passe devant lui, **tend la main**, et jusqu'à 8 ennemis regardés (22 blocs) sont soulevés par la gorge, sans pouvoir rien faire. Relancer encore : elle ferme le poing, ils sont **fracassés au sol** (180 %). |
| **Passing Shadow** | Un pas, et le lanceur est ailleurs (15 à 23 blocs), **à travers** ceux qui étaient sur le chemin ; ses **ombres floues** y passent encore. Quatre autres pas peuvent suivre aussitôt. Quand il s'arrête, **toutes ses ombres frappent en même temps** ceux qu'il a traversés ; 50 % plus fort avec l'Abyssal Longsword en main. |
| **Severance** | Un trait est tiré à travers le monde, sans un bruit ; puis **le monde se défait le long du trait** : l'image elle-même est coupée en deux et glisse. Tout ce que le plan traverse est coupé (18 à 28 blocs), **à travers les murs**, et le terrain en garde la cicatrice quelques secondes. Relancer : 2 coupes de plus, chacune d'un autre biais, la dernière à 150 %. |
| **Monolith** | Une **dalle de néant** de 11 blocs de haut tombe droit du ciel (28 blocs). Tant qu'elle est debout (9 à 13 s), aucun ennemi à moins de 9 blocs ne peut **lancer de sort**. Relancer la fait **basculer** là où regarde le lanceur : 160 % des dégâts à ceux qui sont dessous. |
| **Black Rain** | Un **trou parfaitement rond** s'ouvre dans le ciel et des centaines d'**aiguilles** noires en tombent tout droit (4,6 à 7,6 s) ; elles restent plantées. Chacune qui traverse un ennemi le cloue un peu plus sur place. |
| **Nowhere** | Le lanceur **n'est plus là** (3,6 à 6 s) : ni vu, ni touché, plus rapide. À ses yeux le monde devient une **feuille pâle et vide** où ne restent que les vivants, en noir. Seule son ombre au sol le trahit. Relancer (ou frapper) : il reprend sa place et rejette ceux qui s'y trouvent (4,5 blocs). |
| **Swallowed Light** | Un **disque noir parfait** devant la main (6,7 à 10 s) avale les tirs et 80 % des coups venus de devant. Relancer **rend tout** d'un coup, en un rayon noir et droit de 40 blocs (jusqu'à 450 % des dégâts). |

Sur l'image (`client/render/umbra/VoidSight`, shader `void_sight`) : près du vide, **les couleurs s'en vont** ; aux coups les plus
lourds, le monde entier devient pâle un instant et seul le noir reste. Ces instants sont espacés, et ils n'ont pas lieu si l'option
du jeu « Masquer les flashs d'éclairs » est active.

**L'ombre** (4 sorts, même école, même livre). ORIGINAL, d'après les idées choisies.

| Sort | Effet |
|---|---|
| **Shadow Pool** | Le lanceur **se répand au sol** : une flaque noire d'où sort **sa propre silhouette qui rampe**, deux yeux blancs dans la tête, vue de derrière. Il va un peu plus vite qu'à pied, **grimpe aux murs**, passe dans les trous d'un bloc et sous les gens, et rien ne le touche (8 à 14 s). **Aucun dégât** : ceux sous qui il passe sont ralentis, la **traînée** noire colle les pieds (5 s), et ceux qui sont là quand il se relève sont seulement écartés (4,2 blocs). Relancer, ou clic gauche, pour se relever. |
| **Harrow** | Il est sur l'ennemi visé (28 blocs) avant qu'on l'ait vu bouger, à moitié noir, les yeux blancs, **une cape déchirée dans le dos**. Il le prend **à la gorge** et vole là où il regarde (2,6 à 4,2 s) en le **traînant au sol, à travers les autres, le long des murs** ; le sol se hérisse derrière eux. Relancer (ou à la fin) : il le **jette au ciel**, l'attend en haut, et **l'enfonce dans la terre** au milieu d'une couronne de pointes (300 %, la moitié à 5,5 blocs). |
| **Possession** | Le lanceur rampe dans l'**ombre** d'un ennemi (22 blocs) et entre en lui (9,5 à 15,5 s). Il **voit par ses yeux** : à sa hauteur, avec **sa main** devant lui (et sa vue à lui : une araignée, un creeper ou un enderman ne voient pas comme nous). F5 pour regarder le corps de dehors. L'ennemi a les **yeux blancs** ; son corps marche au pas du lanceur et **frappe** (clic gauche), ses amis les premiers. Ce qu'on fait au corps, c'est l'ennemi qui le subit. Seul indice : l'ombre à ses pieds est celle du lanceur. Relancer : il en ressort **par le dos** (160 %). |
| **Undying** | Pendant 70 à 110 s, l'ombre du lanceur veille, les yeux ouverts, et lève parfois les mains toute seule. **S'il est tué, il ne meurt pas** : son ombre **se dresse à sa place** et regarde le tueur pendant qu'il fond dans le sol, une flaque que rien ne touche (et qui ne blesse personne). Il se relève plus loin avec 60 % de sa vie, plus fort pendant 15 s. Une seule fois. Pas contre le vide du monde ni `/kill`. |

**Le reflet** (1 sort, même école, même livre). ORIGINAL, d'après le cahier des charges donné.

| Sort | Effet |
|---|---|
| **Black Doppelgänger** | Un **double noir** sort du corps du lanceur et fait ce qu'il fait au même instant : il marche, frappe, s'accroupit, tient le même objet, ouvre portes et leviers devant lui. Il a un corps et de la vie (35 à 55 s). Relancer le **libère** : il se bat seul et rapporte les objets au sol. Relancer encore : on **échange sa place** avec lui. |

**Abyssal Longsword** (objet, onglet créatif) : une épée longue, à deux mains, **qui ne s'use pas** : 24 de dégâts, 1,5 bloc d'allonge en plus. Clic droit, pour ceux à qui le Vide répond : une **coupure** à travers le monde (16 blocs, toutes les 2,5 s). Vrai modèle 3D : lame de vide aux bords fumants, traînée violette qui jaillit de la garde et se perd avant la pointe, garde de métal vert-de-gris creusée de trous et armée de deux cornes, poignée torsadée hérissée d'épines, cristal noir dans une griffe au pommeau. *Modèle original, INSPIRÉ de l'image fournie (`AbyssalBlade`, shader `umbra_blade`).*

Textures et sons : `tools/umbra_assets.py` ; matières (vide, métal, jais, lueur) : `shaders/core/`.

### École Arcane Steampunk

INSPIRÉE du cahier des charges et de l'image donnés (un bras d'émail violet et d'or ciselé) ; modèles, textures et sons
originaux. Laiton, cuivre, or et émail violet, rouages qui tournent vraiment, runes et cristaux allumés. Livre :
**Gearwright's Codex** ; focus : horloge, lingot de cuivre, éclat d'améthyste, piston.

| Sort | Effet |
|---|---|
| **Arcane Prosthesis** (renfort, transformation) | Le bras devient une **prothèse d'or, de cuivre et de bronze**, construite en blocs comme les modèles du jeu ; une **énergie rose** circule dans ses rainures, de l'épaule au bout des doigts, plus vive quand il travaille : +4 dégâts, minage 60 % plus rapide. Relancer le sort pour la **replier**. Main vide, **clic droit** : un panneau de rouages transforme la main (clic, ou touches 1 à 4) ; **clic gauche** : l'utiliser (6 mana). **Canon** : on l'arme (posture complète, 1,5 s, lent pendant ce temps), puis il tire seul un laser qui traverse et brûle (40 blocs) ; **12 s** de recharge. **Lampadaire** : éclaire vraiment tout autour (lumière 15) ; clic gauche sur une entité : la lanterne **se brise sur elle et la met en feu**, et se répare en 8 s. **Pince** : attrape une entité à 16 blocs et la tient (5 s) devant soi, un autre clic la lance, le tout **sans dégâts** ; un joueur attrapé peut **se libérer** en appuyant dans l'ordre sur 7 touches de déplacement (ZQSD, ou les siennes) ; ramène aussi les objets, actionne leviers, boutons et portes, et tire vers un boss. **Ressort** : repousse, sans dégâts ; contre un mur ou le sol, c'est le lanceur qui est projeté. |
| **Galvanic Leg** (mobilité, corps à corps) | La jambe droite devient une **prothèse d'or, de cuivre et de bronze**, en blocs comme celle du bras : la même énergie rose court dans ses rainures jusqu'aux griffes du pied, et ses éclairs sont roses aussi. **Rebond** : aucune chute ne blesse, on repart vers le haut (saut maintenu : plus haut ; accroupi : pas de rebond) et l'atterrissage secoue les ennemis proches. **Saut** : accroupi + saut = grand bond de 7,5 blocs ; un second saut en l'air. **Coup de pied salto** (touche X, 5 mana) : salto arrière qui envoie l'ennemi en l'air, ou plongeon avant si l'on est déjà en l'air. **Dash éclair** (touche C, 8 mana) : un pas de foudre de 9 blocs dans la direction où l'on se déplace, à travers les ennemis, arrêté par les murs. Relancer le sort pour la replier. Touches réglables dans les options. |
| **Clockwork Aegis** (défense) | Un **bouclier de rouages** devant le lanceur arrête coups et projectiles venus de face ; chacun le remonte. Relancer, ou le remonter à fond, **lâche trois scies**, plus fortes de tout ce qu'il a encaissé. |
| **Runic Circuit** (zone, à distance) | On plante jusqu'à **trois pylônes** (un par lancer, à 24 blocs du premier au plus). Chacun **foudroie** chaque seconde l'ennemi le plus proche de lui (9 blocs), et un second à côté de celui-là, et les ralentit. |
| **Gearwright's Harness** (corps à corps) | **Quatre bras** dans le dos, faits de segments carrés d'émail violet et d'or (INSPIRÉ d'une vidéo donnée par l'utilisateur) : longs, articulés, à tes ordres. **Clic gauche** : un bras part à 8 blocs et envoie valser ce qu'il touche. **Clic droit** : un bras **attrape** jusqu'à 16 blocs et tient sa prise devant soi, **sans dégâts** (clic gauche : la lancer ; clic droit : la lâcher ; un joueur peut se libérer en ZQSD). **Clic molette** : les bras te **surélèvent** ; on va là où on regarde, au-dessus du sol, le long des murs, d'une paroi à l'autre (sauter : monter, s'accroupir : descendre), et un nouveau clic repose à terre. **Relancer le sort** : un livre s'ouvre devant les yeux (huit pages écrites et dessinées, le mana revient) ; **encore une fois** : tout se range. Les bras **renvoient seuls les projectiles**. Chaque geste remonte le harnais : jusqu'à +30 % de vitesse d'attaque et +20 % de vitesse. Un objet qui sert au clic droit (bloc, nourriture, arc, bâton de sorts) garde son usage. |
| **Cogwalk** (utilitaire) | Des **roues dentées** se lèvent sous les pieds : on marche dans les airs. Sauter pour monter, s'accroupir pour descendre, relancer pour arrêter (on redescend en douceur). |
| **The Great Machine** (ultime) | Le sol s'ouvre sur une **machine immense** (9 blocs) autour d'un cristal : ses roues entraînent et broient, ses six pistons projettent en l'air ; à la fin son cœur s'emballe et elle **explose**. |

Sous **Epic Fight**, en mode combat, la prothèse et la jambe galvanique **remplacent le vrai membre** sur le corps qu'il anime : elles suivent
son épaule, son coude et son genou, coups compris, et l'armure ne recouvre plus le membre absent.
Textures et sons : `tools/steam_assets.py` ; matière : `shaders/core/steam_metal`. La prothèse, la jambe et les bras du harnais sont faits de blocs droits, leurs pixels sur une seule petite planche (`textures/entity/steam/blocks.png`, `client/render/steam/Skin`).

### Les grimoires (modèles 3D)

Les **36 livres de sorts** ont la même forme simple et rectangulaire : une couverture de cuir de la couleur de l'école, quatre
coins de métal, un dos rond à nerfs et **un seul emblème** au centre (soleil d'or, rouage, œil, crâne, aimant, flocon…).
Dessins **ORIGINAUX**. Les modèles (OBJ) sont écrits par `tools/tomes.py` (les livres) et `tools/tome_forge.py` (l'atelier) ;
l'icône de l'inventaire est une vue du livre lui-même.
Pour en changer un : modifier son dessin dans `tomes.py`, puis `python3 tomes.py nom_du_livre`.

### Bracelet du staff (*Overseer's Bracer*)

Un **petit boîtier** porté à l'avant-bras gauche (emplacement *bracelet* de Curios), que **seul le staff** peut mettre et ouvrir. Modèle **ORIGINAL**,
INSPIRÉ des deux images données par l'utilisateur. **Clic droit main vide** (dans le vide, ou accroupi devant un bloc) : pas d'écran, **trois petits volets de
lumière** se déplient au-dessus du bras et se cliquent directement ; les autres joueurs les voient aussi. Volets : outils du staff, joueurs (aller, amener,
fouiller, soigner, geler, écrire), soi-même, monde (heure, météo). Chaque bouton passe par une commande : le serveur vérifie les droits.

### Hologrammes (`/arcanes hologramme`)

Pour les maîtres du jeu : des hologrammes flottants, gardés avec le monde et réglés dans un **menu avec aperçu en direct**. Aucune
entité n'est ajoutée au monde : chaque client dessine ceux de sa dimension.

- **Contenu** : texte sur plusieurs lignes et **plusieurs pages**, objet ou bloc (y compris celui tenu en main), créature, joueur avec son skin.
- **Aspect** : taille, opacité, couleur, distance de vue, fond, visible à travers les murs, face au joueur / fixe / qui tourne, flottement.
- **Projection** : lumière d'une seule couleur, lignes de balayage, scintillement, et un **faisceau** qui part du sol.
- **Animations** du texte : machine à écrire, arc-en-ciel, pulsation. Codes `&a`, `&l`, `&#FF8800` ; variables `{joueur}`, `{joueurs}`, `{heure}`, `{jour}`, `{reel}`.
- **Commande au clic droit**, exécutée avec les droits d'un bloc de commande.
- Commandes : `/arcanes hologramme` (menu), `creer <nom> [texte|ligne 2]`, `modifier`, `texte`, `deplacer`, `copier`, `afficher`, `tp`, `supprimer`, `liste`.

### École Téléportation (Teleportation)

Sept sorts, dessins et sons **ORIGINAUX**, INSPIRÉS des quatre images données par l'utilisateur (la silhouette tranchée par un éclair, les
portails déchirés violets et bleus, les corps éjectés d'un portail, le bras qui en sort). Livre : *Codex of Elsewhere*.

| Sort | Effet |
|---|---|
| **Severed Step** (Pas Tranché) | Un éclair te **coupe en deux** : une moitié est encore là, l'autre déjà où tu regardais. Blesse les ennemis aux deux endroits. Un second pas est possible dans les 3 secondes. |
| **Twin Rifts** (Failles Jumelles) | Deux **portails déchirés** reliés : joueurs, créatures et projectiles entrent par l'un et ressortent par l'autre avec leur élan. |
| **Cast Out** (Expulsion) | Un portail avale les ennemis autour de toi et les **recrache au loin**, suivi d'une bourrasque qui repousse aussi les flèches. |
| **Reaching Hand** (Main Tendue) | Ton **bras passe dans un petit portail**, ressort à côté d'un ennemi (28 blocs) et le ramène à tes pieds, étourdi. |
| **Exchange** (Échange) | Toi et ta cible prenez la **place l'un de l'autre**. |
| **Endless Drop** (Chute sans Fin) | Un portail sous ses pieds, un autre au-dessus : l'ennemi **tombe du ciel trois fois**, puis le sol se referme. |
| **Point of Return** (Point de Retour) | **La moitié de toi reste sur place** ; relance le sort (20 s) pour y revenir. |

### Shader packs (Iris)

Avec un shader pack, tout le mod se voit comme sans (`client/render/pack/PackDraws`). Iris n'affiche pas ce qu'un mod dessine avec ses propres shaders, et chaque pack range les
effets transparents où il veut : ces dessins-là attendent donc que l'image du pack soit finie, puis sont posés dessus avec les mêmes textures. Les objets pleins restent éclairés et
ombrés par le pack. Limite : un effet derrière de l'eau ou une vitre peut être caché. Photos sous plusieurs packs : workflow « Shader packs » (`.github/workflows/iris.yml`).

### Appropriation of the Nexus (école Others)

Un sort qui n'attaque pas (ORIGINAL, écrit d'après la trame « Le Reflet » du serveur) : une **cinématique de 2 minutes** jouée par le joueur qui le lance, avec son propre skin, **à
l'endroit où il est**. Aucun dégât ; rien ne change dans le monde : tout est dessiné par chaque client. Tout ce qui vient du Nexus est noir, blanc ou gris.

| Temps | Ce qui se passe |
| --- | --- |
| 0:00 | Un garde du Bureau s'avance vers le Nexus en lançant la pièce des Tokens. L'illusion tombe : c'est le joueur. |
| 0:15 | Le Nexus descend vers lui et bat de plus en plus vite. Dans le cristal, son reflet bouge avant lui. |
| 0:26 | Il tend le bras, hésite à un centimètre, touche (vu par ses yeux) : toutes les lumières s'éteignent, la pièce reste figée en l'air. |
| 0:32 | Le cristal se fissure depuis sa main et le projette. De chaque fissure sort une chaîne, une par une : poignets, chevilles, torse. |
| 0:48 | La gravité lâche. Il se débat, casse une chaîne (au ralenti) ; deux autres le reprennent. |
| 1:01 | Le noir passe du cristal vers lui par les chaînes : il baisse dans le Nexus et monte sur son corps. Il le repousse, le noir remonte. Son reflet lui parle ; cinq doubles, dont un défaillant. |
| 1:18 | Le cœur du Nexus sort du cristal vide et devient la sphère au-dessus de lui. Le double défaillant vient l'aider ; la sphère l'avale en premier, puis les autres. |
| 1:24 | Le dernier double redescend de la sphère la tête en bas, front contre front, et entre en lui. |
| 1:31 | Plus de musique, seulement un cœur. Il est entièrement noir, sans yeux ; le cœur du Nexus tombe dans sa poitrine. |
| 1:35 | Sept souvenirs le frappent, un quart de seconde chacun, avec un sursaut de lui entre deux (`Visions.java`) : le couloir sans fin du Bureau, le laboratoire, un miroir, ses doubles, son reflet, les gardes avec son visage, et lui face à lui-même. |
| 1:41 | Le sol, la réplique (voix enregistrée), deux fins murs noirs qui se referment jusqu'à n'être qu'une ligne : plus personne, et les débris du Nexus partent dans la même fumée. |
| 1:56 | La pièce tombe. Tout se met à trembler ; un vide s'ouvre sous elle, l'avale et se referme. Dans le noir, on l'entend lancée et rattrapée. |

- **Tous les joueurs à moins de 50 blocs** voient le film avec sa caméra. Maintenir **Accroupi** pour en sortir.
- De 0:48 à 1:41, les joueurs à moins de 50 blocs ont **Saut V** et **Chute lente**.
- De vrais blocs du sol se lèvent en laissant leur trou, et reviennent chacun à sa place quand il retombe. C'est seulement ce que voit chaque client : le serveur n'enlève aucun bloc.
- Textes à l'écran : vert = le joueur, vert-gris en italique = son reflet, gris et noir illisible = le Nexus, qui murmure sans arrêt.
- Pendant le film, ceux qu'il tient ne peuvent ni blesser ni être blessés.
- L'image suit la vitesse du jeu (aucune image par image fixe). Le minutage est dans `client/render/nexus/Film.java` ; la bande-son (`tools/nexus_assets.py`) est coupée sur les mêmes
  instants. Les voix sont dans `tools/voices/` : après en avoir ajouté une, relancer `write_sounds()`.

### Magie de glace : le Silence Blanc (White Silence)

Neuf sorts (ORIGINAL). *« Le froid n'existe pas : il n'y a que de la chaleur que quelqu'un a prise. »* Direction artistique : **l'orfèvre du froid**. Tout est
bâti sur l'hexagone, comme la vraie glace : cristaux à six pans taillés comme des gemmes, flocons en filigrane d'argent, dôme géodésique, grande vague à
griffes d'écume. Cœur saphir, corps glacier, arêtes de givre blanc, un reflet lilas. Livre : *Codex of the White Silence*.

Ce qui relie les sorts, ce sont les **paliers de froid** : *transi* (−10 % de vitesse), *givré* (−20 %, sorts plus lents à revenir), *cassant* (plus
aucun ralentissement, mais le prochain coup **d'arme** fait +30 % et remet à zéro). Un palier fond toutes les 5 s, tous d'un coup près d'un feu.

| Sort | Ce qu'il fait |
| --- | --- |
| **Heat Debt** | Tire la chaleur d'un ennemi dans une braise ; relancer la donne : elle réchauffe un allié (+15 % de vitesse d'attaque) ou frappe un ennemi déjà froid. |
| **Hexagonal Seed** | Un cristal dans le dos d'un ennemi. Tes alliés et toi le voyez **à travers les murs**, et chaque facette lui fait subir +3 % de vos dégâts. Il pousse seul (1,5 s par facette) et à chaque coup donné ou reçu. Relancer le **récolte** : dégâts, froid, 8 de mana et un demi-cœur rendus par facette ; à six, il éclôt (ennemi tenu 1,5 s, aiguilles autour). Si le porteur meurt, il saute sur le suivant. |
| **Blue Vault** | Une coupole qui durcit à chaque coup (jusqu'à −64 %), mais qu'un seul énorme coup brise. Si elle tient, elle devient un bouclier. |
| **Whiteout** | Une brume où les ennemis ne voient pas à plus de 4 blocs, ne lisent aucun nom et ne visent personne ; les alliés y voient les corps en silhouettes. |
| **Arrested Tide** | Une vague figée qui suit le regard pendant le lancer : un vrai relief sur lequel on marche. Deux fois plus chère loin de l'eau. |
| **Silver Wake** | Une route de glace qui naît sous les pieds, même au-dessus du vide ; plus c'est droit, plus ça va vite. Les alliés peuvent la suivre. |
| **Intimate Rime** | Du verglas sous les semelles d'un seul ennemi : ni ralenti ni bloqué, mais imprécis. |
| **Supercooling** | Une zone presque invisible : au premier coup, le gel saute d'ennemi en ennemi (3 blocs au plus entre deux). |
| **The Great Silence** *(ultime)* | Un flocon de soixante blocs : les sons meurent, les projectiles s'arrêtent, chaque action refroidit, puis tout se brise. |

### École Cauchemar (Nightmare)

École **INSPIRÉE** du cahier des charges de l'utilisateur ; textures, effets de lumière, modèles et sons **ORIGINAUX**. Neuf
sorts et leur *Codex of Black Sleep* (8 emplacements, +10 % de puissance Cauchemar).

| Sort | Ce qu'il fait |
|---|---|
| **Crimson Fang Dance** (Danse des Crocs Pourpres) | Un **cor de guerre**, puis deux lames de **sang solidifié** le long des avant-bras : six grands coups au rythme des **tambours**, qui laissent des rubans écarlates et **plantent des armes de sang** au sol (épées, lances, haches, étendards déchirés). Les deux lames fusionnent enfin en une **faux géante** qui fauche tout le champ de bataille (9 blocs). |
| **Devouring Nothingness** (Néant Dévorant) | Une sphère de **noir absolu** lancée où l'on regarde. Elle s'ouvre : attire, ralentit, aveugle, **avale les projectiles** et **grossit** avec ce qu'elle prend ; pleine, elle implose et éclate. Les couleurs quittent l'endroit. |
| **Abyss of a Thousand Shadows** (Abîme des Mille Ombres) | Le sol devient un **gouffre sans fond** : ceux qui y mettent le pied sont **étourdis** et on les voit **tomber dedans**, avant d'être rejetés. C'est une illusion d'optique : aucun bloc n'est touché, un seul effet calcule la profondeur. Relancer **concentre** l'abîme sous une cible, qui tombe sans arrêt ; relancer encore l'étale. |
| **Requiem of the Departed** (Requiem des Défunts) | Brume grise, **cloches spectrales**, cercle funéraire au sol. Plus on y reste, plus on est faible, lent et privé de mana ; la **dernière cloche** repousse tout le monde. |
| **Embrace of Despair** (Étreinte du Désespoir) | Une onde qui ôte le courage : coups affaiblis, pas hésitants, créatures qui se détournent. **Plus la cible est en colère, plus elle est touchée** ; les plus puissantes résistent. Ne blesse pas. |
| **Sketch of the Impossible** (Esquisse de l'Impossible) | Un dessin de lumière qui **devient réel** : trois épées, un bouclier (de face), une plateforme ou un mur (vrais blocs temporaires). **Accroupi + lancer** pour choisir ; plus c'est complexe, plus cela coûte de mana. |
| **Oneiric World** (Monde Onirique) | **Seules les cibles** voient un autre décor : labyrinthe, couloir sans fin ou îles à la dérive (accroupi + lancer pour choisir). Aucun bloc ne bouge ; on perce peu à peu l'illusion. Les créatures s'y perdent. |
| **All-Seeing Gaze** (Regard Omniscient) | Jusqu'à cent **yeux** autour du mage, chacun regardant ailleurs. Ils montrent **au seul lanceur** ce qui est caché : créatures derrière les murs ou invisibles, coffres, générateurs, pièges. Plus d'yeux, plus loin ; trop d'yeux donnent la nausée. |
| **Thousand Gazes: the Seer's Sentence** (Mille Regards) | Des yeux partout autour d'une cible, qui **apprennent ses mouvements** : le lanceur voit où elle va être et quand elle est vulnérable ; ses coups portent plus fort, et certains des siens sont prévus. |

### École Magnétomancie (Asta Selfort)

École **INSPIRÉE** du cahier des charges de l'utilisateur et de son image d'ambiance (cramoisi sombre, poutrelles d'acier
en l'air) ; textures, sons et modèles **ORIGINAUX**. Acier riveté, ferraille, poutrelles rouillées et **vraies lignes de
champ** : boucles d'aimant, limaille de fer au sol, anneaux qui repoussent.

**Ce qui est métallique** : fer, or, cuivre et netherite (objets, outils, armures, wagonnets, flèches, golems de fer). Un
ennemi est tiré ou repoussé **d'autant plus fort qu'il porte de métal** ; sans métal, rien ne lui arrive. Les coups de fer
de l'école **magnétisent** (*Magnetized*) : la cible compte alors comme si elle en portait. On peut ajouter des objets et des
créatures d'autres mods avec les tags `arcanes_oublies:metallic` (`tags/item` et `tags/entity_type`).

| Sort | Ce qu'il fait |
|---|---|
| **Magnetic Pull** | Tout le métal alentour **vient au lanceur** : objets dans ses mains, wagonnets, ennemis en armure traînés à ses pieds. Ce qui vole frappe qui se trouve sur le chemin. |
| **Repulsion** | Tout le métal devant lui est **rejeté** ; projeté contre un mur, un ennemi a mal une seconde fois. Les flèches repartent où l'on regarde. |
| **Iron Orbit** | Les **vrais objets** en métal au sol (ou de la ferraille s'il n'y en a pas) tournent autour du lanceur, frappent qui approche et arrêtent les flèches. Relancer les envoie où l'on regarde ; ils reviennent. À la fin, **tout est rendu**. |
| **Shrapnel** | Un cône d'**éclats** qui restent plantés. Relancer les rappelle à travers qui se tient entre deux. |
| **Iron Assembly** | Des plaques s'assemblent sur le corps : **armure temporaire** par-dessus la sienne. Relancer les fait toutes voler autour de soi. |
| **Magnetic Chains** | Cinq **chaînes** sortent du sol et tiennent la cible : ni marcher, ni sauter, ni voler. Relancer la **hisse** jusqu'au lanceur. |
| **Iron Wall** | Des plaques arrivent de partout et forment un **mur de vrais blocs**, qui s'en va à la fin. Relancer **projette le mur entier** devant soi. |
| **Magnetic Flight** | On **vole** librement, ferraille et poutrelles autour de soi. Relancer (5 fois) propulse où l'on regarde. Atterrissage en douceur. |

Textures et sons : `tools/magnet_assets.py`.

### Pièges

Douze **blocs-pièges** au style médiéval (onglet créatif du mod, ou craft) ; ils ne touchent ni les spectateurs ni les
joueurs en créatif (pour poser et tester tranquillement, passer en survie).

| Piège | Ce qu'il fait (dégâts par défaut, 2 = 1 cœur) |
|---|---|
| **Floor Spikes** (pics au sol) | Marché dessus, des pics de fer jaillissent de la plaque un instant plus tard (6), puis redescendent. |
| **Bear Trap** (piège à mâchoires) | Les mâchoires se referment sur la jambe (8) et la tiennent 4 s ; clic droit pour le rouvrir avant. |
| **Caltrops** (chausse-trapes) | Pique et ralentit qui marche dessus, chaque seconde (2). |
| **Nail Board** (planche à clous) | Pareil, en planche de bois cloutée (3). |
| **Saw Trap** (lame tournante) | Une vieille lame de scie tourne dans un cadre de chêne et entaille qui s'y tient, deux fois par seconde (3). |
| **Fire Vent** (bouche de feu) | Marché dessus, elle siffle puis crache une colonne de flammes 2 s : enflamme (2 par coup). |
| **Gas Vent** (évent à gaz) | Marché dessus, il souffle un nuage de poison (ou des effets réglés dessus). |
| **Snare** (collet) | Le nœud coulant se resserre sur le pied et le tient 3 s (1). |
| **Wall Spikes** (pieux muraux) | Planche de chêne cerclée de fer hérissée de pointes : blesse et repousse qui s'y jette (4). |
| **Tar Pit** (fosse à goudron) | Englue et ralentit fortement qui y patauge (0). |
| **Powder Keg Trap** (poudrière) | Un tonnelet de poudre sous une planche : la planche s'enfonce, la mèche s'allume, et ça saute 1 s plus tard (sans casser les blocs) + 4. |
| **Dart Trap** (gargouille) | Une gargouille de pierre crache des fléchettes sur qui passe devant elle, jusqu'à 10 blocs (4). |

**`/arcanes piege`** (ou `/arcanes piège`, staff) en tenant un piège : un écran pour régler **ses dégâts** (vide = ceux du piège) et
**jusqu'à 8 effets**, chacun avec sa **chance (%)**, son **niveau** et sa **durée** : tous les effets néfastes du jeu et des
mods (poison, wither, lenteur, faiblesse, cécité, nausée, faim…), plus enflammer, geler, foudre et repousser ; le bouton
« Tous les effets » montre aussi les effets positifs. Aucun effet = le piège ne fait que ses dégâts. Le réglage reste sur
le piège une fois posé et revient avec lui quand on le casse ; il s'affiche sous son nom. En commandes :
`/arcanes piege info`, `/arcanes piege degats <n>`, `/arcanes piege defaut`, `/arcanes piege effet <effet> [chance] [niveau] [secondes]`,
`/arcanes piege special <feu|gel|foudre|recul> [chance] [puissance] [secondes]`, `/arcanes piege vider`. Les fléchettes de la gargouille
portent les effets réglés dessus ; l'évent à gaz les met dans son nuage.

### Créature : le Gobelin

Un monstre au dessin original (ni repris d'un autre jeu ni d'un autre mod) : petit (1,35 bloc), voûté, peau olive
mousseuse, yeux ambre qui luisent dans le noir, très longues oreilles, nez crochu et deux petites défenses, gilet de cuir
avec une bandoulière de couteaux de lancer, pagne usé, avant-bras bandés, dague ébréchée dans la main droite. 22 points
de vie, 2 d'armure, rapide. Il apparaît la nuit (ou dans le noir) en petits groupes de 1 à 3 dans les forêts, les taïgas
et les marais, et attaque les joueurs, les villageois et les golems de fer. Œuf d'apparition dans l'onglet créatif du
mod ; butin : pépites de fer, cuir, et parfois une émeraude.

C'est un tirailleur : il ne reste jamais planté devant sa proie. Quand un coup de dague est prêt, il fonce ; quand
seuls ses couteaux le sont, il garde ses distances et lance ; quand rien n'est prêt, il recule et tourne autour. Chaque
attaque a une **préparation visible** (on voit venir le coup), le coup, puis un temps de **récupération** (une
ouverture), et son propre temps de recharge. **Un coup reçu pendant une préparation l'interrompt.** Ses attaques
réutilisent les techniques physiques des joueurs :

| Attaque | Distance | Ce qu'elle fait |
| --- | --- | --- |
| Coup de dague | au contact | un coup rapide (dégâts d'attaque du gobelin) |
| Estocades (Dagger Stabs) | au contact | trois coups de dague, le dernier à la gorge, plus fort |
| Lancer de couteau (Knife Throw) | 4 à 16 blocs | un couteau tiré par-dessus l'épaule |
| Éventail (Knife Fan) | 3 à 10 blocs | cinq couteaux en éventail sur 60° |
| Couteau clouant (Knife Pin) | 4 à 12 blocs | lancé bas à la main, il cloue la cible sur place (surtout contre une proie qui court) |
| Contournement (Dagger Flank) | 2 à 5 blocs | il file derrière sa proie et la poignarde dans le dos (bonus de dégâts) |
| Esquive (Evade) | quand on le serre | un bond de 6 blocs en arrière, plus souvent quand il est blessé |

En difficulté Difficile, ses techniques passent au niveau 2. Les couteaux et les coups d'un gobelin traversent les
autres gobelins sans les blesser ; frapper un gobelin alerte ceux d'à côté.

Animations (images clés) : repos (respiration, oreilles qui tressaillent, mâchoire qui claque), marche dandinante,
course penchée, une préparation et un coup pour chaque attaque, sursaut quand il est touché, et une chute sur le dos
quand il meurt (il reste allongé 1,5 s avant de disparaître). Sons : des sons de Minecraft rejoués plus aigus
(bavardage, cris, ricanement, grognement, couteau qu'on dégaine), avec sous-titres.

### Créature : Ozmek

Un grand guerrier tribal à la peau bleue (2,1 blocs), peintures de guerre blanches, longues oreilles pointues,
cheveux noirs en bataille et queue de cheval, collier d'os à crocs, jupe noire bordée de fourrure, poignets et tibias
bandés, pieds nus. Dessin original, inspiré des images de référence fournies (rien n'est copié). Il **n'apparaît pas
dans le monde** : seulement avec son œuf (onglet créatif du mod), pour le jeu de rôle. Il est **calme** (debout
détendu, les bras le long du corps) tant qu'on ne le frappe pas ; frappé, il **lève sa garde** et se défend (les Ozmek
autour viennent aussi), puis la rabaisse un moment après la fin du combat.

34 points de vie, 4 d'armure, rapide (0,33), 4 de dégâts. Il se bat à mains nues, en garde (poings levés), et
tourne autour de sa proie entre deux attaques. Chaque attaque a une préparation visible, le coup, puis une
récupération ; un coup reçu pendant une préparation l'annule.

| Attaque | Distance | Ce qu'elle fait |
| --- | --- | --- |
| Direct | contact | un direct du droit rapide |
| Enchaînement (Punch Flurry) | contact | sept coups de poing gauche-droite puis un uppercut |
| Coup puissant (Punch) | contact | un crochet armé de loin |
| Pirouette | contact | il tourne sur un pied, la jambe balaie **tout autour de lui** et repousse (plus souvent s'il est encerclé) |
| Salto | 2,5 à 8 blocs | il bondit en salto avant et **retombe talon en avant** sur sa proie |
| Salto arrière (Evade) | quand on le serre | un saut périlleux arrière de 6 blocs, plus souvent quand il est blessé |
| Glissade (Dash) | 4,5 à 10 blocs | il fond sur sa proie |

Animations : garde (relâchée quand il sprinte), marche (hanches qui roulent, buste qui tourne à l'opposé, tête
stable), marche arrière, pas chassés à gauche et à droite (quand il tourne autour de sa proie), course, pose en l'air
(saut, chute), et le jeu choisit et mélange tout seul ces pas selon la direction où il bouge. Une préparation et un
coup pour chaque attaque, sursaut quand il est touché, chute sur le dos à la mort (il reste allongé 1,7 s). Sa queue
de cheval, sa jupe, ses plumes et ses oreilles suivent ses mouvements (elles traînent derrière quand il avance,
partent sur le côté quand il esquive, se soulèvent quand il tombe, et sont projetées dans les saltos et la pirouette).

### Créatures : les Umbrelins

Deux créatures d'ombre violette, dessins originaux inspirés des images de référence fournies (rien n'est copié). Elles
**n'apparaissent pas dans le monde** : seulement avec leur œuf (onglet créatif du mod). Elles attaquent les joueurs à
vue (réglable dans `/arcanes creature`, comme tout le reste). Les deux sont **lentes**, **solides** et **esquivent souvent** : un coup qui les vise
ne trouve souvent qu'une traînée d'ombre, car elles glissent d'un ou deux pas sur le côté. Leur armure encaisse les
coups pendant leurs préparations (un coup reçu ne les interrompt pas). Les Umbrelins se battent ensemble : leurs coups
ne se touchent pas entre eux.

**Umbrelin Combattant** : un chevalier d'ombre en armure noire à lames superposées, casque à grille et couronne de
pointes, cape et tabards en lambeaux, flammes violettes aux épaules, avec une longue glaive à lame lumineuse.
70 points de vie, 12 d'armure (4 de robustesse), lent (0,2), 7 de dégâts, 35 % d'esquive.

| Attaque | Distance | Ce qu'elle fait |
| --- | --- | --- |
| Estoc | contact (3 blocs) | un coup de glaive droit devant |
| Fauche | contact | un large balayage de la lame devant lui (touche tout ce qui est devant) |
| Fracas | contact | la glaive abattue sur le sol : choc qui soulève ce qui se trouve là |
| Bond | 3 à 8 blocs | un long bond vers sa proie, glaive en avant |
| Lances runiques | 3 à 10 blocs | la hampe frappée au sol fait jaillir une ligne de lances de runes vers sa proie |

**Umbrelin Protecteur** : un spectre encapuchonné qui flotte au-dessus du sol (pas de dégâts de chute), une lame de
flamme violette en croissant le long de chaque avant-bras, des mains à griffes, une fumée d'ombre qui monte de ses
épaules. **Plus fort que le Combattant** :
110 points de vie, 14 d'armure (6 de robustesse), lent (0,18), 9 de dégâts, 45 % d'esquive.

| Attaque | Distance | Ce qu'elle fait |
| --- | --- | --- |
| Moisson | contact | les deux lames abattues en croix devant lui |
| Tourbillon | contact | il tourne deux fois sur lui-même, lames tendues (touche **tout autour**) |
| Étreinte | 3 à 12 blocs | une main d'ombre saisit sa proie à distance (lenteur) et la **tire vers lui** |
| Rempart | quand il est blessé ou frappé | un bouclier d'ombre (absorption, résistance) sur lui et les Umbrelins proches |
| Nova | contact (4,5 blocs) | une explosion de flammes violettes tout autour (repousse, faiblesse) |

Animations (images clés) : garde, posture au calme hors combat, marche lourde (le Combattant) ou glissade penchée (le
Protecteur), marche arrière, pas de côté, course, pose en l'air, une préparation et un coup pour chaque attaque, une
pose d'incantation (s'ils lancent des sorts réglés dans `/arcanes creature`), l'esquive, un sursaut, et la mort (le Combattant
tombe à genoux puis face contre terre ; le Protecteur s'effondre dans sa robe), puis le corps s'affaisse et
se dissout en fumée d'ombre. Cape, tabards et robe suivent leurs
mouvements ; leurs flammes, runes et lames brillent dans le noir.

### /arcanes creature : l'éditeur des créatures (staff)

`/arcanes creature` (ou `/arcanes créature`, réservé aux opérateurs) ouvre un éditeur pour **toutes les créatures** : celles du mod
(**Gobelin, Ozmek, Umbrelin Combattant, Umbrelin Protecteur**, en tête de liste) et **toutes celles du jeu et des mods
installés** (zombie, vache, villageois, les créatures d'autres mods…). Les réglages valent pour **toutes les créatures
de l'espèce, tout de suite** (et celles qui apparaîtront ensuite) ; ils sont enregistrés dans
`config/arcanes_oublies/creatures.json` sur le serveur. « Par défaut » rend à l'espèce sa conception d'origine. Une
espèce réglée est marquée ◆ dans la liste.

Pour les créatures du jeu et des autres mods, on règle les **stats**, l'**hostilité**, les **joueurs épargnés**, le
**nom**, les **effets**, l'**équipement** et le **butin** (les onglets Attaques et Sorts, l'esquive et le mode de combat
sont propres aux créatures du mod). « Attaque à vue » donne la chasse aux joueurs aux créatures qui savent frapper
(un zombie, un loup, un golem) ; une créature qui ne frappe pas (une vache) ne le peut pas.

- **À gauche** : une **recherche** et la liste des créatures (molette pour la faire défiler), puis **toutes les animations** de celle choisie (garde, au calme, marche,
  marche arrière, pas de côté, course, en l'air, chaque préparation et chaque attaque, incantation, esquive, touché,
  mort). Cliquer une animation la joue en boucle dans l'aperçu.
- **Au milieu** : la créature en 3D qui joue l'animation choisie (glisser pour la tourner, molette pour zoomer).
- **Stats** : vie, armure, robustesse, vitesse, dégâts, recul infligé, résistance au recul, distance de détection,
  taille ; esquive (%) ; hostilité (par défaut, attaque à vue, se défend seulement, ne se bat jamais) ; mode de
  combat ; nom affiché ; **épargne** : les pseudos des joueurs (séparés par des virgules) que l'espèce n'attaque jamais
  et ne blesse pas, quelle que soit son hostilité. Une case vide garde la valeur d'origine (affichée en gris).
- **Attaques** : chaque attaque peut être **coupée**, et on règle sa recharge, sa préparation et sa récupération (en
  secondes), la distance où elle sert (min et max, en blocs) et sa fréquence (poids).
- **Sorts** : n'importe quel sort d'Iron's Spells (ceux du mod compris), avec son niveau, son **rôle** (attaque,
  défense, déplacement, soutien), sa recharge et sa portée. L'IA choisit quand lancer chaque sort : soutien quand elle
  est blessée, défense quand on la frappe ou la serre, attaque sur sa proie à portée et en vue, déplacement pour se
  rapprocher ; sinon elle utilise ses propres attaques. Un sort fait pour les joueurs qui ne marche pas sur une
  créature est simplement abandonné.
- **Effets** : les effets laissés par ses coups (durée, niveau, chance) et des effets permanents.
- **Équipement** : ce qu'elle tient et porte (main droite, main gauche, tête, torse, jambes, pieds), le nombre et la
  chance de le lâcher ; le bouton ✋ prend l'objet que vous tenez.
- **Butin** : **des objets pris dans ton inventaire** (« + Depuis mon inventaire ») : ils tombent **tels quels** (nom,
  lore, enchantements, toutes leurs données), avec le **% de chance** et le **nombre** (min et max) que tu règles, en
  plus du butin normal ou à sa place.

**Mode « Mob normal »** : la créature n'utilise plus ses attaques ni ses animations d'attaque ; elle se bat au corps à
corps comme un monstre ordinaire, avec l'objet qu'elle tient. Limites : les modèles des créatures ne dessinent pas les
objets tenus, et **les attaques d'Epic Fight ne s'appliquent pas à ces créatures** (Epic Fight ne sait pas animer
leurs modèles sur mesure). Ce mode ne les rend donc pas compatibles avec les armes d'Epic Fight.

### Téléphones (mod à part)

Les téléphones ne font plus partie d'Eclipse : ils sont dans le mod séparé **Téléphones d'Époque & RP**
(dossier `era-phones/`, son propre `.jar`), avec les commandes de jeu de rôle.

### Lecteur de musique

Un lecteur de musique en jeu, ouvert avec la touche **M** (modifiable dans les commandes, catégorie Eclipse).
**Réservé au staff** depuis la 1.16.6 : seuls les opérateurs (niveau 2, réglage `musiquePermission` de la config du
serveur, partie `roleplay`) l'ouvrent et font entendre leur musique ; pour les autres, la touche M affiche « réservé au
staff ». Tout le monde entend la musique du staff qui est à portée.

- **Ta musique** : dépose tes fichiers **MP3, OGG ou WAV** dans le dossier `arcanes_music` du jeu (à côté de `saves` et
  `mods` ; le bouton dossier du lecteur l'ouvre, les sous-dossiers sont lus aussi), puis clique sur Actualiser. Le titre
  et l'artiste écrits dans le fichier (tags ID3, commentaires Vorbis) sont affichés, sinon le nom du fichier. Une valse
  originale, « Valse des Arcanes », et une chanson de Noël originale, « Noël des Arcanes », sont fournies avec l'addon.
- **Le son reste là où tu l'as lancé** : la musique joue depuis l'endroit où tu étais en la lançant et **n'en bouge
  plus**, même si tu t'éloignes, meurs ou changes de monde ; elle s'entend de plus en plus fort en s'approchant de cet
  endroit. Le bouton **épingle** du lecteur dit à combien de blocs elle est posée et, d'un clic, l'amène là où tu es sans
  la couper. Tu choisis sa **portée** (8, 16, 32, 48, 64, 96, 128, 192 ou **256 blocs**, 96 au départ, ou « Moi » pour
  être seul à l'entendre) et son **volume**. En multijoueur, les joueurs à portée de cet endroit l'entendent, et tout
  s'arrête quand tu quittes le serveur : le fichier leur est transmis par le serveur
  (24 Mo au plus) ; le volume « Disques » des options règle ce que chacun entend. Depuis la 1.16.7, le fichier passe par
  petits morceaux, chacun attendant que le précédent soit arrivé, et pas plus vite que `musiqueDebit` (config du
  serveur, partie `roleplay`, en Kio/s, 2048 par défaut) : la musique ne fait plus laguer le jeu quand elle est envoyée.
- **Lecture** : lecture/pause, précédent, suivant, barre de progression cliquable et glissable, aléatoire, répétition
  (aucune, tout, ce titre). La musique continue quand le lecteur est fermé, une note s'affiche en haut à droite quand
  un titre commence, et la musique du jeu s'efface pendant ce temps.
- **Favoris et playlists** : l'étoile d'un titre le met dans les favoris ; les playlists se créent avec +, se remplissent
  avec le + de chaque titre, se vident avec la croix et se suppriment avec la corbeille. Recherche par titre ou artiste.
  Le tout est gardé dans `config/arcanes_oublies-music.json`.
- **L'écran** : une fenêtre bleu nuit cadrée d'or (une lyre en haut, des volutes aux coins), un disque qui tourne sous
  son bras de lecture, des barres qui dansent sur la musique.

Décodage MP3 : JLayer (javazoom, LGPL), embarqué dans le jar de l'addon.

### Rituels (sorts de groupe)

Ce n'est pas une école : des rituels à plusieurs, lents et spectaculaires. Ils se font avec la **Craie rituelle**
(calcite + poudre d'os + éclat d'améthyste, sans forme ; elle trace 32 cercles).

1. **Choisir le rituel** : accroupi + clic dans le vide avec la craie.
2. **Tracer le cercle** : clic sur le sol. Le cercle se dessine à la craie en 3 secondes ; celui qui le trace mène le
   rituel.
3. **Tenir les points** : chaque participant s'agenouille (accroupi) sur un point du cercle. Quand tous les points
   sont tenus, l'incantation commence.
4. **L'incantation**, très lente (20 à 60 secondes) : les douze runes s'allument une à une, des rayons montent de
   chaque participant vers le centre, un pilier de lumière monte dans le ciel, puis un anneau de runes s'ouvre
   au-dessus et tourne de plus en plus vite. Chaque participant donne 75 de mana au fil de l'incantation.
5. **La rupture** : si un point reste vide plus de 2 secondes (quelqu'un se relève ou part) ou si quelqu'un n'a plus
   de mana, le rituel est rompu : le cercle vire au rouge et explose sur les participants.

Les joueurs agenouillés dans le cercle mais hors des points forment le **chœur** : +20 % de puissance chacun (jusqu'à
deux fois plus fort). Pour une scène RP, le staff peut donner le tag `arcanes_oublies_ritualist` à un PNJ
(`/tag <pnj> add arcanes_oublies_ritualist`) pour qu'il tienne un point à la place d'un joueur.

| Rituel | Participants | Incantation | Effet |
|---|---|---|---|
| **Météore guidé** | 2 | 30 s | Un météore tombe lentement du ciel là où regarde le meneur (64 blocs) : explosion de feu sur les créatures hostiles (aucun bloc cassé). |
| **Dôme de protection** | 2 | 40 s | Un dôme de lumière de 16 blocs pendant 5 min : les créatures hostiles ne peuvent pas entrer, leurs tirs se brisent dessus, les joueurs dessous résistent aux dégâts. |
| **Appel de la tempête** | 2 | 30 s | Un orage d'une minute au-dessus du lieu (24 blocs) : la foudre frappe une créature hostile toutes les 1,5 s. |
| **Portail** | 2 | 20 s | Un portail d'une minute vers l'ancre marquée avec la craie du meneur (accroupi + clic sur le sol, même dans une autre dimension), et son jumeau pour revenir. |
| **Bénédiction des anciens** | 2 | 45 s | Chaque joueur à 24 blocs est soigné, purifié et renforcé 5 min (Régénération, Absorption, Résistance, Force). |
| **Éveil du colosse** | 2 | 60 s | Un colosse géant (golem 2,5 fois plus grand, 300 PV) s'éveille et combat pour le groupe pendant 3 min. |

Les rituels n'épargnent que leurs participants et ne visent que les créatures hostiles : ils ne blessent jamais les
autres joueurs.

Les sons sont des sons de Minecraft combinés. Les textures sont dessinées par `tools/gen_assets.py`
(`tools/explosion_assets.py` pour l'Explosion, `tools/book_assets.py` pour le Livre, `tools/errethys_assets.py`
pour Errethys, `tools/physical_assets.py` et `tools/physical_weapon_icons.py` pour Caractéristique Physique,
`tools/rune_assets.py` pour la Magie Runique, `tools/glyph_assets.py`
pour la Magie de Glyphe, `tools/token_assets.py` pour la Magie des Jetons à partir de `tools/models/soul_token.bbmodel`,
`tools/verdigris_assets.py` pour la Magie de Mousse, Cuivre et Rouille, `tools/wall_assets.py` pour la Magie des Murs, `tools/gem_assets.py` pour la Magie des Pierres Précieuses).

## Temps d'incantation minimum

Tout sort lancé par un joueur prend au moins **1 seconde** : ceux d'Iron's Spells, ceux de ce mod et ceux de tous les
addons. Un sort instantané est chargé une seconde (barre d'incantation et posture de charge d'Iron's) puis part avec son
propre geste ; un sort à charger plus court qu'une seconde est allongé à une seconde. Les sorts canalisés, les relances
d'un sort (renvoyer ses invocations, second lancer…) et les sorts des monstres ne changent pas. Réglable dans la config
serveur (`world/serverconfig/arcanes_oublies-server.toml`, `spells.minCastTicks`, en ticks : 20 = 1 s, 0 = désactivé).
Le temps d'incantation réglé pour un sort dans l'éditeur de sorts passe avant tout cela, sorts instantanés compris : un
sort instantané réglé à 40 ticks se charge 2 s, réglé à 0 il redevient instantané.

## Récupérer le mod

Chaque push lance le workflow GitHub Actions **Build & Test** :
- il compile le mod et lance des tests sur un serveur sans écran (chaque sort fait ce qu'il doit) ;
- il lance un vrai client Minecraft sans écran qui lance chaque sort devant la caméra (détecte les crashs d'affichage) ;
- il publie le `.jar` dans l'artefact **eclipse-jar** de l'exécution.

## Installer

Dans le dossier `mods` (client et serveur), à côté de :

- NeoForge 21.1.221 ou plus récent (Minecraft 1.21.1)
- Iron's Spells 'n Spellbooks 1.21.1-3.16 ou plus récent
- ses dépendances : Iron's Lib, Curios, GeckoLib, Player Animator

## Développer

- Le code est dans `src/main/java/com/waylays/arcanes`.
- Textures, modèles d'objets et animations des techniques : modifier `tools/gen_assets.py` (ou `explosion_assets.py`,
  `book_assets.py`, `errethys_assets.py`, `physical_assets.py`, `boss_assets.py`, `rune_assets.py`, `glyph_assets.py`,
  `token_assets.py`) puis lancer
  `python3 tools/gen_assets.py` (Pillow).
  Une texture faite à la main peut aussi remplacer directement le PNG du même nom.
- Animations des techniques : `tools/physical_animations.py`, écrites avec le petit squelette de `tools/anim_rig.py`
  (hanches, buste, bras qui suivent les épaules, main gauche qui saisit les armes à deux mains, une clé par tick).
  `python3 tools/anim_preview.py <fichier.json> <animation> <sortie.png>` dessine une animation tick par tick (de
  profil, de trois quarts et de dessus) comme Player Animator la joue, pour la vérifier avant de lancer le jeu.

## Jeu de rôle et outils des maîtres du jeu (venus d'Époque RP)

**Les commandes du staff commencent par `/arcanes`** (`/arcanes horreur …`, `/arcanes ecran …`), sauf celles dont on se sert tout le temps, qui
se tapent seules : `/warp`, `/warplist`, `/setwarp`, `/vitesse`, `/hp`, `/ec`, `/invsee`, `/ficheedit`, `/narration`, `/narrationalone`, `/narrationchat`,
`/narrationchatalone`, `/setconséquence`, `/setitemconséquence`, `/seteffetconséquence`. Celles des joueurs (`/me`, `/chuchoter`, `/fiche`…) ne changent pas.
Les hologrammes et déclencheurs réglés avec les anciens noms marchent toujours.

Ces commandes étaient dans Époque RP ; elles sont maintenant ici (et plus là-bas). Les mondes déjà joués gardent les
noms des personnages, les tailles, PV et vitesses et les déclencheurs. Simple Voice Chat est
facultatif (il sert à `/arcanes voix` et à la voix de `/arcanes voir`). Avec Époque RP installé aussi, les déclencheurs de zone
peuvent couper le courant (`panne`, `clignote`), casser une lampe torche (`lampe`) et envoyer un SMS (`sms`) ; sans
lui, ces actions ne font rien.

**Qui peut quoi** : les commandes de jeu de rôle (`/me`, `/try`, `/roll`, `/chuchoter`, `/crier`, `/hrp`, `/local`,
`/global`, `/setname`, `/rp`, `/taille` seul pour voir sa taille, `/porter lacher`) sont
à tout le monde. Toutes les autres (narrations, `/arcanes horreur`, `/arcanes peur`, `/arcanes ecrire`, `/arcanes declencheur`, `/arcanes voix`, `/arcanes ecran`,
`/arcanes arme`, `/arcanes taille <joueurs>`, `/vitesse`, `/hp`, `/arcanes porter <porteur> <porté>`, `/arcanes voir`, `/arcanes pseudos`, `/warp`, `/warplist`,
`/arcanes warpgrp`, `/setwarp`, `/arcanes delwarp`, `/arcanes back`, `/invsee`, `/ec`, `/arcanes vitessefly`, `/arcanes repair`, `/arcanes meule`, `/arcanes piege`, `/arcanes marchesurleau`, `/arcanes pardonrunes`, `/arcanes sorts`,
`/arcanes metiers`, `/arcanes qui`, `/arcanes nom`) et le lecteur de musique sont au staff : il faut être **opérateur** (`/op`,
niveau 2). Dans `serverconfig/arcanes_oublies-roleplay-server.toml` (partie `roleplay`), les réglages `voirPermission`,
`horreurPermission`, `warpPermission`, `setwarpPermission`, `backPermission`, `invseePermission`, `repairPermission`,
`voixPermission`, `ecranPermission` et `musiquePermission` vont de 2 à 4 : on peut réserver un outil aux opérateurs de
niveau 3 ou 4, pas l'ouvrir aux joueurs (une valeur plus basse est remise à 2 au démarrage).

### Narration

| Commande | Effet |
| --- | --- |
| `/narration [portée] <texte>` | Narration sur l'écran seulement (bandes noires de cinéma, texte qui s'écrit), rien dans le chat. Sans portée : tout le serveur ; avec une portée (`/narration 30 La pluie redouble.`) : les joueurs à 30 blocs ou moins. Le maître du jeu qui ne la voit pas sur son propre écran lit combien de joueurs l'ont reçue au-dessus de sa barre d'objets. |
| `/narrationalone <joueurs> <texte>` | La même chose (à l'écran seulement) pour un seul joueur (ou ceux choisis). |
| `/narrationchat [portée] <texte>` | Narration seulement dans le chat (rien à l'écran), sous la forme **`✦ [NARRATION] : texte`** (doré et parchemin), à tous ou dans la portée. |
| `/narrationchatalone <joueurs> <texte>` | Pareil, pour un ou quelques joueurs. |

### Outils d'événement

Des outils faits pour un grand événement d'horreur en ville, pensés pour un maître du jeu **seul**.

| Chose | Comment ça marche |
|---|---|
| `/me ferme les yeux` | Dans un `/me`, « ferme les yeux » (ou « ferme ses yeux », « closes his eyes »…) ferme les yeux du joueur sur son écran : les paupières descendent, tout est noir pendant 6 s, puis elles se rouvrent avec un clignement. Les maîtres du jeu reçoivent « X ferme les yeux » dans le chat. |

### Déclencheurs de zone : `/arcanes declencheur`

Une zone invisible ; quand un joueur y entre, ce qui a été prévu lui arrive tout seul. Les joueurs en créatif ou en spectateur ne déclenchent rien (le maître du jeu peut construire tranquille). Gardé avec le monde.

1. `/arcanes declencheur pos1` puis `/arcanes declencheur pos2` : les deux coins (là où tu es, ou `pos1 x y z`).
2. `/arcanes declencheur creer <nom>` : la zone (affichée en poussière rouge pendant 10 s).
3. `/arcanes declencheur action <nom> ...`, autant de fois que voulu, dans l'ordre :
   - `son <son>` (derrière le joueur), `yeux` (ses yeux se ferment un instant), `lampe` (sa lampe torche casse) ;
   - `brouillard | coupure | sang | peur | tremblement | flotter [secondes]` ;
   - `murmure <texte>`, `narration <texte>` ;
   - `panne <rayon> <secondes>` ou `clignote <rayon> <secondes>` (le quartier autour de la zone) ;
   - `sms <numéro|inconnu> <texte>` (sur le téléphone qu'il porte) ;
   - `commande <commande>` (n'importe quelle commande ; `{joueur}` = son pseudo, `@s` = lui) ;
   - `attendre <secondes>` : une pause avant la suite.
4. `/arcanes declencheur mode <nom> une_fois | chaque_joueur | toujours [secondes entre deux]` (par défaut : une seule fois).
5. `/arcanes declencheur tester <nom> [joueur]`, `liste`, `info <nom>`, `montrer [secondes]` (voir les zones : leurs contours en lignes, rouges si actives, jaunes sinon, à 96 blocs ; `montrer 0` les cache), `actif <nom> true|false`, `reset <nom>` (pour qu'il se relance), `vider <nom>`, `supprimer <nom>`.

Exemple : `/arcanes declencheur action ruelle son rire`, `/arcanes declencheur action ruelle attendre 3`, `/arcanes declencheur action ruelle peur 10`.

**Important :** les joueurs en **créatif** ou spectateur ne déclenchent rien (pour que le staff puisse circuler). Pour essayer une zone toi-même : `/arcanes declencheur moi` (tu la déclenches même en créatif ; à nouveau pour arrêter), ou `/arcanes declencheur tester <nom>`, ou passe en survie. En mode `une_fois`, la zone ne part qu'une fois : `reset <nom>` pour la réarmer. Quand une zone part, le staff le voit au-dessus de sa barre (« Déclencheur X lancé par Y »).

Touche **N** (à changer dans les contrôles) : le volume de la musique des déclencheurs pour ce joueur, 100 %, 75 %,
50 %, 25 % ou coupée, gardé sur son ordinateur.

### Taille des joueurs : `/taille`

`/arcanes taille <joueurs> <cm>` (de 50 à 400 cm, 180 = normal), `/arcanes taille <joueurs> normale`, `/taille` (sa propre taille, pour tout le monde). Tout suit la taille : le corps dessiné, la hitbox, la hauteur des yeux (donc ce qu'on voit), la caméra à la 3e personne, la portée des mains, la marche qu'on peut monter, un peu la vitesse et le saut, la chute sans se blesser. Gardé même après la mort et la déconnexion. Permission : comme `/arcanes horreur`.

Avec **Epic Fight** : le corps qu'il dessine suit la taille (1.16.3), ses coups aussi, et depuis la 1.16.4 le corps qu'il
dessine **en première personne** aussi (avant, un joueur rapetissé avait la caméra au niveau du torse d'un corps de
taille normale).

### Outils du staff

### Atelier d'armes : `/arcanes arme`
Tiens un objet (épée, hache, armure, n'importe quoi) et tape `/arcanes arme`. L'atelier s'ouvre : l'objet en haut, six onglets, et à droite l'**aperçu** de l'objet tel qu'il sera (nom, lore, enchantements, stats, effets), mis à jour pendant que tu écris. Il ne modifie **que l'objet que tu tiens en main**.
- **Général** : son nom, incassable, brillance. Pastilles de couleur : un clic ajoute le code (`&c` rouge, `&6` or…), plus `&l` gras, `&o` italique, `&n` souligné, `&r` normal. **Durabilité** : restante et maximum (le bouton *Max* la remplit) ; un objet sans durabilité en reçoit une si on lui met un maximum (il ne s'empile plus). Cases vides : on n'y touche pas.
- **Lore** : une grande zone de texte, jusqu'à **16 lignes** (Entrée pour changer de ligne), avec les mêmes pastilles de couleur.
- **Stats** : plus de cases fixes : une liste de lignes, **n'importe quelle statistique du jeu ou d'un mod** (clic sur son nom : la liste de toutes, avec recherche), sa **valeur**, son **calcul** (`+` ajoute la valeur, `×B` multiplie la base, `×T` le total : 0,1 = +10 %) et **où l'objet la donne** (main, main gauche, tête, torse, jambes, pieds, armure, partout…). Les stats déjà sur l'objet sont reprises.
- **Enchant.** : n'importe quel **enchantement** (du jeu ou d'un mod), à **n'importe quel niveau jusqu'à 255** (un livre enchanté les garde comme livre).
- **NBT** : les **données de l'objet en main** en texte (SNBT, ses composants : nom, enchantements, stats, tout) à modifier librement ; **« Appliquer le NBT »** les remplace (et seulement elles : les autres onglets ne sont pas enregistrés par ce bouton) ; si le texte est faux, l'objet n'est pas touché et le message dit pourquoi. **« Recharger »** remet le texte de l'objet.
- **Effets %** : jusqu'à 8 lignes. Pour chacune :
  - **Quand** : *Frappe* (quand celui qui le tient tape) ou *Défense* (quand celui qui le porte ou le tient est touché) ;
  - **l'effet** : clic dessus ouvre la liste de **tous les effets du jeu et de tous les mods installés**, avec leur icône, qu'on fait défiler à la molette, et une **barre de recherche** (Entrée prend le premier). En tête, les actions de l'atelier : enflamme, foudre, recul, vol de vie, dégâts ±, épines, soin, gel ;
  - **Sur** : *Autre* (celui qu'on frappe, ou celui qui nous frappe) ou *Soi* ;
  - la **chance en %**, la **force** (niveau de l'effet, ou points, ou % pour le vol de vie), les **secondes**.
  - Sous l'objet : « ✦ 5 % en frappant → l'autre : Poison II (5 s) ».

### Warps

| Commande | Effet |
| --- | --- |
| `/warp <nom>` | Aller au warp (les majuscules ne comptent pas : `Taverne`, `taverne`, `TAVERNE`). Maîtres du jeu (`warpPermission`, 2). |
| `/warp <nom> <joueurs>` | Envoie ces joueurs au warp (un pseudo ou un sélecteur : `@a`, `@a[distance=..10]`…). Maîtres du jeu (`setwarpPermission`). |
| `/warplist` | La liste des warps ; un clic sur un nom y emmène. Maîtres du jeu (`warpPermission`). |
| `/arcanes warpgrp <portée> <nom>` | Envoie au warp **tous les joueurs** à moins de *portée* blocs de toi (toi compris) : `/arcanes warpgrp 15 taverne`. Maîtres du jeu. |
| `/arcanes back [joueurs]` | Ramène le joueur là où il était **avant sa dernière téléportation** (`/tp`, warp, `/arcanes warpgrp`, `/arcanes back` : deux `/arcanes back` font l'aller-retour). Gardé même après une mort ou une déconnexion. Maîtres du jeu (`backPermission`, 2). |
| `/setwarp <nom>` | Crée le warp là où tu es (même direction du regard), ou le déplace. Maîtres du jeu (`setwarpPermission`, 2). |
| `/arcanes delwarp <nom>` | Supprime le warp. Maîtres du jeu. |

Les warps sont gardés avec le monde, dans toutes les dimensions.

### Métiers : la meule

Clic droit sur une **meule** avec une arme (ou tout objet qui a une durabilité) abîmée : le mini-jeu d'affûtage
s'ouvre. Maintiens le clic gauche (ou Espace) pour appuyer et garde la **pression dans la bande verte**, qui se déplace ;
trop léger, rien ne se passe, trop fort, la lame chauffe et, si elle bleuit, c'est raté.

- réussite critique : **+200** de durabilité ; réussite : **+100** ; échec : **−50** (l'arme ne se casse jamais) ;
- chaque arme ne peut repasser à la meule que **12 heures** (temps réel) après, avec un message en jeu de rôle ;
- une arme sans usure ne lance pas le mini-jeu.

Ce sont les réglages de départ : le staff les change dans `/arcanes metiers`, entrée **Meule**, carte **Mini-jeu de la
meule** (1.16.3) : difficulté (bande de pression plus étroite et plus rapide), seuil de réussite critique, seuil d'échec,
durabilité rendue (critique, réussite), durabilité perdue (échec), attente avant de revenir (en heures, 0 : aussitôt), et
un bouton **▶ Essayer** qui lance le mini-jeu tel qu'il est réglé (rien n'est réparé). Enregistré dans `metiers.json`.

Maîtres du jeu (`repairPermission`) : `/arcanes meule interdire` (tous les objets du type tenu en main),
`/arcanes meule interdire objet` (cet objet tel qu'il est fait : mêmes stats, voir plus bas), `/arcanes meule autoriser [objet]`,
`/arcanes meule liste`, `/arcanes meule reset` (l'objet tenu peut repasser tout de suite). Une arme interdite affiche « *Cette arme ne semble pas réparable.* ».

Minage sans pioche : « *Il semble qu'une pioche soit nécessaire pour récupérer ce minerai…* ».

### Métiers : stations

Les stations (table de craft, forge, alambic…) n'ont plus de bouton « Utilisation classique » : on ne s'en sert que par
les recettes du métier. Les cartes de recettes sont plus compactes (jusqu'à six visibles d'un coup).

### Métiers : qui peut les exercer (`/arcanes metier`)

Un métier **réservé** ne s'exerce que par les joueurs à qui on l'a donné ; les autres voient « Tu n'as pas accès au métier
… ». Par défaut, **les stations sont réservées** (artisanat, forge, alchimie, menuiserie, médecine, cuisine) et **les
gisements ouverts à tous** (minage, cueillette, récolte de terre) ; chaque métier se règle dans l'éditeur
(`/arcanes metiers`, carte **Règles**, « Réservé aux joueurs qui ont ce métier »). Un maître du jeu en créatif exerce tout.

| Commande | Qui | Effet |
|---|---|---|
| `/arcanes metier <métier> <joueurs> <true\|false>` | Staff (op 2) | Donne (`true`) ou retire (`false`) un métier : son identifiant, proposé par Tab (`forge`, `alchimie`, `medecine`, `cuisine`, `artisanat`, `menuiserie`…), ou son nom entre guillemets (`"Médecine"`), ou `tous`. Marche aussi pour un joueur hors ligne déjà venu. Le joueur est prévenu s'il est connecté. Gardé avec le monde. |
| `/arcanes metier list` | Staff (op 2) | La liste des joueurs avec leurs métiers, et les métiers réservés que personne n'a encore. |

### Métiers : dossiers de recettes

Dans l'éditeur des métiers (`/arcanes metiers`), les recettes d'une station (artisanat, forge, alchimie, menuiserie,
médecine…) se rangent dans des dossiers : « + Dossier » en crée un, un clic l'ouvre ou le ferme, ✎ le renomme (ou le
supprime), ▲ ▼ le déplacent, ✕ le supprime (ses recettes sortent du dossier). Sur la fiche d'une recette, « Dossier : … »
la range ailleurs et ▲ ▼ la déplacent dans son dossier. Seul le staff les modifie ; les joueurs **voient** les dossiers à la
station : d'abord les recettes hors dossier, puis chaque dossier (son nom, son nombre de recettes), qu'un clic ouvre ou
ferme. Sur une station de six recettes ou moins, les dossiers sont ouverts au départ ; au-delà, fermés.

Chaque recette peut aussi avoir **son propre mini-jeu** (« Mini-jeu : … » sur sa fiche), pour qu'il colle à ce qui est
fabriqué : par exemple une potion distillée à la table de soins. Par défaut, c'est celui de la station.

**Ingrédients modifiés** : un ingrédient ajouté depuis l'objet tenu en main garde son nom, sa description et ses stats : la
recette ne prend alors **que cet objet-là**, pas n'importe lequel du même type (le bouton « N'importe » revient au type
simple). Dans l'éditeur comme dans la liste des recettes du joueur, il est montré tel qu'il est, marqué d'une étoile
violette, et sa description complète s'affiche au survol. Son usure ne compte pas.

### La Pierre à Polir

`whetstone`, 20 utilisations. Pierre en **main secondaire**, arme, outil ou armure usé en **main principale**, clic droit :
le mini-jeu de la meule se lance, n'importe où. Elle rend moins que la meule (100 en réussite critique, 50 en réussite, un
échec retire 25) ; l'attente de 12 heures et les objets refusés sont les mêmes que pour la meule. Tout se règle dans
`/arcanes metiers`, entrée **Pierre à polir** (difficulté, seuils, durabilité rendue et perdue, attente, usure de la pierre).

### Les feux de camp

Poser un feu de camp en **survie** lance un mini-jeu : **frotter le bois** (souris de gauche à droite, ou ← → l'une après
l'autre) à la bonne allure jusqu'à la braise, puis **souffler dessus** trois fois (maintenir, lâcher dans le vert). Réussi, le
feu est posé, allumé ; raté, il reste dans le sac. En créatif, il se pose directement.

À **moins de 5 blocs** d'un feu de camp allumé, un joueur blessé récupère **1 cœur toutes les 12 secondes**. Mini-jeu,
difficulté, cœurs, temps et distance se règlent dans `/arcanes metiers`, entrée **Feu de camp**.

### Métiers : la meule dans l'éditeur

Pas de recette pour réparer : on fait clic droit sur une meule avec l'arme ou l'armure usée en main, et le mini-jeu se
lance dessus. La liste des objets que la meule refuse se gère dans `/arcanes metiers`, entrée **Meule** (groupe
« Réparation »), en deux listes :

- **Types d'objets** : « + » ajoute le type tenu en main (ou un identifiant) ; *tous* les exemplaires sont refusés (toutes
  les dagues en fer).
- **Objets précis (mêmes stats seulement)** : « + » ajoute l'objet tenu en main **tel qu'il est fait** : ses stats (dégâts,
  vitesse, armure…), son modèle, ses données. Seuls les objets faits pareil sont refusés : une dague à 8 de dégâts et 1 de
  vitesse est bloquée, une dague en fer ordinaire (ou à 5 de vitesse) reste réparable. L'usure, le nom donné à l'enclume,
  les enchantements, la teinte et l'ornement n'y changent rien : la dague bloquée le reste même renommée ou enchantée. La
  carte affiche le nom et les stats de chaque objet ; un clic le retire.

Un clic sur un objet le retire. Les commandes restent : `/arcanes meule interdire` (le type d'objet tenu), `/arcanes meule interdire <id>`,
`/arcanes meule interdire objet` (l'objet tenu, tel qu'il est fait), `/arcanes meule autoriser …`, `/arcanes meule liste`. Le joueur lit « Cette
arme ne semble pas réparable. »

### Métiers : les mini-jeux

Chaque mini-jeu se joue dans une fenêtre au **style Minecraft** : la fenêtre est faite du matériau du métier (briques
de deepslate pour le minage, planches pour la cueillette, l'artisanat et la menuiserie, briques de pierre noire pour la
forge, carreaux de deepslate pour l'alchimie, pierre taillée pour la meule, bouleau pour la médecine), et derrière la zone
de jeu il y a **le lieu du métier**, construit avec les vraies textures de blocs du jeu (il suit donc le pack de
ressources) : une grotte avec ses minerais, ses torches et une mare de lave ; un champ sous le ciel avec des arbres, des
fleurs et la terre labourée ; un atelier de chêne avec sa fenêtre, ses bibliothèques et l'établi ; une forge en briques
avec son foyer de lave, le haut fourneau et l'enclume ; une cave d'alchimiste avec ses lanternes des âmes, l'alambic et
le chaudron ; l'atelier de la meule ; une scierie avec ses tas de bûches ; une infirmerie de quartz et de bouleau ; un
chantier de fouille dans un champ ; une cuisine de briques avec son fumoir, son feu de camp, ses tonneaux et sa marmite. Les
torches, la lave et les fourneaux éclairent les blocs autour d'eux, et leur lumière vacille. Les pièces du jeu sont
posées sur des plaques sombres bordées de violet comme les infobulles du jeu, les barres sont biseautées comme la barre
d'expérience, les cases comme celles de l'inventaire.

| Métier | Le jeu | Ce qu'on voit |
| --- | --- | --- |
| Minage | Frapper (clic ou Espace) quand le curseur passe sur le filon. | Une bande de pierre, le filon en minerai de fer (son cœur doré = parfait), la pioche qui frappe au-dessus. |
| Cueillette | Cueillir chaque plante (clic ou 1 à 5) quand sa barre est dans le vert. | Du blé qui pousse sur la terre labourée, doré une fois mûr, qui brunit avant de tomber ; ce qu'il donne flotte au-dessus. |
| Artisanat | Taper les flèches dans l'ordre avant la fin du temps. | Les flèches dans des cases d'établi, puis la flèche d'artisanat et l'objet fabriqué. |
| Forge | Frapper une fois à chaque battement, quand le métal rougit dans le vert. | Le métal qui chauffe dans la barre ; sur l'enclume, la pièce et le marteau, tenu par le manche, qui se lève puis frappe la pièce de sa tête. |
| Alchimie : distillation | Garder le feu dans le vert (haut et bas, ou molette), et tenir le robinet (clic ou Espace) : ouvert pour le cœur de la distillation, clair et brillant, fermé pour la tête et la queue, troubles. On les voit venir dans le serpentin. | Un alambic de cuivre sur son foyer de briques, coupé sur ce qui bout dedans, le col de cygne, le serpentin de verre dans son bac d'eau froide, le robinet à levier d'or, la fiole qui se remplit. |
| Alchimie : mortier et pilon | Piler (lever la souris, puis abattre le pilon : ni trop mou, ni trop fort), puis moudre en tournant la souris en rond à bonne allure, un ingrédient après l'autre. | Un mortier de pierre vu en coupe, les morceaux de l'ingrédient qui se brisent et sautent, la poudre de sa couleur qui monte et s'affine, les fissures si on frappe trop fort. |
| Alchimie : dosage | Verser la poudre (clic maintenu, de plus en plus vite ; ce qui est en l'air tombe encore), relâcher et laisser le fléau se poser dans le vert ; clic droit pour reprendre une pincée. | Une balance de cuivre, ses poids d'or et de fer, le fléau qui oscille, l'aiguille sur son cadran, la poudre qui fait un tas. |
| Meule | Garder la pression dans la bande (clic ou Espace maintenu). | La jauge de pression, l'aiguisement qui remonte, la chaleur de la lame ; la lame posée sur la meule, pointe sur la pierre, et ses étincelles. |
| Menuiserie | Pousser du bon côté (flèche, Q / D ou bouton de la souris) quand la barre est dans le vert. | La planche entre les deux cases, la scie qui va et vient. |
| Médecine | Verser (clic ou Espace maintenu) et relâcher au trait vert, trois doses. | Trois fioles de verre, la bouteille qui verse un filet rouge dans celle qu'on remplit. |
| Récolte de terre | Déplacer le tamis (souris, ou ← → / Q D) sous la bonne terre jetée en l'air, loin des cailloux ; trop de cailloux déchirent le tamis. | Un chantier de fouille sous le ciel (argile, gravier, terre) ; la pelle qui lance chaque pelletée, les mottes et les cailloux qui tournent en l'air, le tamis qui tremble quand un caillou le frappe. |
| Cuisine : mijoter | Garder la souris sur la marque de la louche qui tourne dans la marmite (elle change de sens et de vitesse) ; laissé seul, le plat accroche et brûle. | La marmite vue d'en haut : le plat qui passe de la couleur de ses ingrédients au brun cuit (noir s'il brûle), les bulles, la vapeur (fumée s'il brûle), les ingrédients emportés par la louche. |
| Cuisine : chauffe | Maintenir (clic ou Espace) pour attiser le feu au soufflet, relâcher pour qu'il retombe : garder la chaleur dans la bande verte du thermomètre, qui bouge (« Plus de feu ! », « Moins de feu ! ») ; courants d'air et flambées dérèglent le feu ; trop chaud trop longtemps, le plat brûle. | Le four de pierre et de brique, ses flammes aussi hautes qu'il chauffe (cœur blanc quand il ronfle), les braises, les étincelles du soufflet, la marmite dessus qui fume (ou noircit), le thermomètre. |
| Cuisine : découpe | Clic ou Espace : abattre le couteau, qui va et vient, quand il passe sur un trait pointillé de l'ingrédient. Cinq coups à côté et l'ingrédient est en charpie ; puis l'ingrédient suivant, plus vite. | La planche à découper, l'ingrédient qui se sépare en tranches, le couteau de fer et de chêne noir. |
| Cuisine : mélange | Souris : passer le fouet sur les grumeaux que font les ingrédients en tombant, assez vite pour les casser, pas trop pour que la pâte ne passe pas par-dessus bord. | Un saladier de bois vu de dessus, la pâte qui tourne et s'éclaircit, le fouet. |
| Cuisine : dressage | Le bon de commande montre ce qu'il faut poser et dans quel ordre, puis se retourne : prendre les ingrédients à gauche (clic, ou 1 à 8) dans cet ordre. Trois commandes, de plus en plus longues ; une erreur remontre le bon un instant, cinq et l'assiette est renvoyée. | Une planche nue où l'assiette se compose, les ingrédients dans les cases du jeu, le bon de commande. |
| Cueillette : pivoine | Cueillir (clic, ou 1 à 5) chaque pivoine quand elle est grande ouverte : pas en bouton, pas fanée. Une abeille s'y pose parfois : attendre qu'elle parte (trois piqûres et il faut fuir). | Cinq pivoines dans un champ, qui bourgeonnent, s'ouvrent et fanent, les abeilles du jeu. |
| Soin : couture | L'Aiguille : pour chaque point, maintenir le clic sur le carré doré, suivre le pointillé, lâcher sur le vert. La douleur monte, et plus à chaque erreur. | Un bras sur le lit de l'infirmerie, le fil qui passe point après point. La plaie ne bouge pas et rien n'en coule, pour les personnes que la vue du sang met mal à l'aise. |
| Soin : bandage | Le Bandage : la souris porte le rouleau, on monte devant le bras et on redescend derrière. La vitesse fait la tension : la garder dans le vert (trop lâche, le sang traverse ; trop fort, ça se déchire). | Le même bras, les tours de bandage qui le couvrent, le sang qui les traverse. |

Les règles, la difficulté et les récompenses n'ont pas changé : seul l'aspect est nouveau. La station (table de craft,
forge, alambic…) montre le même lieu, assombri, derrière son titre.

La **menuiserie** se fait sur le tailleur de pierre (la « scie » ; recettes de départ : planches de chêne, porte en chêne,
tonneau), la **médecine** sur la **Table de soins**, un bloc du mod (une table à tréteaux de chêne sombre sous une nappe violette,
un livre ouvert, un encrier et sa plume, deux bougies allumées, des livres, une potion rouge et un rouleau de bandage ;
INSPIRÉ d'une image fournie par l'utilisateur, dessin de l'addon ; recettes de départ :
cataplasme de soin, élixir de régénération, antidote au miel). Un serveur qui avait déjà son fichier des métiers reçoit
ces deux métiers en plus au démarrage, sans rien perdre du reste.

**Récolte de terre** (sur l'**argile** et la **terre racinée**, à la pelle : la pelle en bois la rend plus dure, la
netherite plus facile) : de l'argile ; parfait, plus d'argile, du silex et parfois des pépites d'or ; le gisement
s'épuise en terre après deux récoltes. **Cuisine** (sur le **fumoir**, qui devient la station du cuisinier) : ragoût de
champignons (*mijoter* ; parfait : « Ragoût du chef »), soupe de betterave et brochettes (*chauffe* ; parfait : deux
fois plus, ou « Brochette du chef »). Comme toujours, tout se règle dans `/arcanes metiers`, et chaque recette peut
avoir son propre mini-jeu. Un serveur qui avait déjà son fichier reçoit ces deux métiers en plus au démarrage.

La cuisine a aussi une recette pour chacun de ses trois autres mini-jeux : pastèque en tranches (*découpe*), pâte à
gâteau (*mélange* ; parfait : un gâteau, sinon des biscuits), assiette du chef (*dressage*). **Cueillette de la pivoine**
(sur la **pivoine**, main nue) : une pivoine, deux ou trois si c'est parfait, et parfois des pétales ; elle repousse au
bout de dix minutes, entière. Un serveur qui avait déjà son fichier reçoit ce métier et ces trois recettes au démarrage.

L'alchimiste a aussi une recette pour chacun de ses deux autres mini-jeux : poudres fines (*mortier et pilon*) et potion de
force (*dosage* ; parfait : elle dure plus longtemps). Un serveur qui avait déjà son fichier reçoit ces deux recettes au
démarrage.

L'**Alambic** est un petit alambic de cuivre poli sur une planche de bois : la cuve ronde sur son trépied, son brûleur
allumé, le col, le tuyau et sa vanne de laiton, le condenseur (INSPIRÉ d'une image fournie par l'utilisateur, dessin de
l'addon ; modèle et texture : `tools/alembic_art.py`).

### Système médical : les conséquences

Après un combat ou un accident, le staff donne au personnage des **conséquences**, et décide quels objets les soignent
(des potions en priorité, mais n'importe quel objet).

| Commande | Qui | Ce qu'elle fait |
| --- | --- | --- |
| `/setconséquence <joueur>` | Staff (op 2) | Ouvre le tableau des conséquences du personnage (même hors ligne) : chaque ligne sa conséquence en couleur, sa note, la date et qui l'a donnée ; ✎ change la note, ✕ la retire. En bas, les conséquences : on en choisit une, on écrit une note si besoin (où, comment, à quel point…), puis **Ajouter**. Le joueur reçoit un message. |
| `/setitemconséquence` | Staff (op 2) | Ouvre la liste des objets de soin : les conséquences à gauche (avec combien d'objets soignent chacune), à droite les objets de celle choisie. **+ Ajouter l'objet en main** ajoute l'objet tenu **tel qu'il est fait** : son nom, sa description et ses stats comptent (objets faits avec `/arcanes arme` ou ItemEdit), pas sa quantité ni son usure. Un clic sur un objet le retire. |
| `/seteffetconséquence` | Staff (op 2) | Ouvre la liste des **effets des conséquences** : les conséquences à gauche (avec combien d'effets chacune donne), à droite les effets de celle choisie (son niveau, sa durée ; ✕ le retire). En bas : **Choisir un effet…** (tous les effets du jeu et des mods, avec une recherche), son **niveau** (I à X, boutons - et +), sa **durée en secondes**, puis **+ Ajouter**. Voir plus bas comment ils s'appliquent. |
| `/conséquence` | Tout le monde | Montre au joueur **ses propres** conséquences, et seulement les siennes. |

Les conséquences : Brûlure, Fracture, Dommages internes, Hémorragie, Organe touché, Membre coupé, Intoxication,
Plaies superficielles, Infection, Paralysie, Hémorragie grave. Les commandes marchent aussi sans accent (`/setconsequence`,
`/setitemconsequence`, `/seteffetconsequence`, `/consequence`).

**Effets des conséquences** (`/seteffetconséquence`) : quand un joueur reçoit une conséquence, il reçoit ses effets.
Ceux de départ (à changer comme on veut) :

| Conséquence | Effets |
| --- | --- |
| Brûlure | Weakness I |
| Fracture | Bone Fracture II (l'effet de ce nom d'un autre mod, comme Born in Chaos, s'il est installé ; sinon celui de l'addon : 10 % de vitesse, de force et de vitesse d'attaque en moins par niveau) |
| Dommages internes | Slowness I |
| Hémorragie | au bout de 30 s Nausea I, de 2 min Slowness II, de 3 min 30 Blindness I, de 8 min Slowness V et une nouvelle conséquence, **Hémorragie grave** : « Tu t'effondres, la perte de sang est bien trop importante » |
| Hémorragie grave | Slowness V |
| Organe touché | Mining Fatigue III, Darkness I |
| Membre coupé | Weakness I, Slowness I |
| Intoxication | au bout de 30 s Poison I, de 5 min Wither I |
| Plaies superficielles, Infection | rien |
| Paralysie | Slowness V, Mining Fatigue III |

Un monde qui avait déjà ses propres effets les voit remplacés **une fois** par ceux-ci (les anciens sont écrits dans le
journal du serveur). La case **Au bout de** retarde un effet : il commence quand le joueur porte la conséquence depuis ce
nombre de secondes. Ce temps ne compte que quand il est connecté, et repart de zéro après une mort.

**Effets d'écran** (à choisir dans `/seteffetconséquence`, ou avec `/effect`) : ils ne font rien d'autre que se voir sur
l'écran du joueur qui les a, plus forts à chaque niveau (I, II, III), et arrivent et partent en douceur. **Spotted Vision**
(des taches sombres irrégulières, bord plus pâle, qui dérivent et palpitent devant les yeux) ; **Purple Veins**, **Red
Veins** et **Green Veins** (des veines qui gagnent l'écran depuis ses bords, une ombre le long, qui battent) ; **Blurred
Vision** (le flou du jeu, qui respire) ; **Crystals** (cristaux et givre qui poussent depuis les coins et les bords, des
reflets qui courent dessus) ; **Sweat** (des gouttes et des coulures sur les bords, quelques gouttes qui descendent
l'écran) ; **Stains** (des taches au bord plus sombre, avec des éclaboussures, surtout vers les bords). Dessins faits pour
l'addon (`tools/screen_fx_assets.py`).
- **Durée 0** : l'effet dure **tant que le joueur porte la conséquence**. Il est vérifié chaque seconde : il revient
  s'il est retiré (lait, mort), et part quand la conséquence est soignée ou retirée. Si deux conséquences donnent le même
  effet, le plus haut niveau compte. Une conséquence donnée à un joueur hors ligne lui donne ses effets dès qu'il se
  connecte.
- **Durée de plus de 0** : l'effet est donné **une fois**, pour ce nombre de secondes, au moment où la conséquence est
  donnée (à un joueur en ligne).
- Aucun effet donné depuis un écran (conséquences, armes de `/arcanes arme`, pièges de `/arcanes piege`, déclencheurs, créatures de
  `/arcanes creature`) ne fait de particules : seulement son icône.
- Ajouter un effet déjà présent (même effet, même façon : durable ou à la durée) change son niveau et sa durée au lieu
  de l'ajouter deux fois. 12 effets au plus par conséquence. Un effet que le joueur a d'ailleurs (une potion), plus fort
  ou aussi fort et plus long, n'est pas touché.

**Soigner** : un objet de soin soigne **une** conséquence de son type (la plus ancienne), et s'use (un de la pile) :
- une potion bue ou un aliment mangé soigne celui qui le prend (exemple : la potion de soin ajoutée à « Hémorragie »
  annule une hémorragie quand on la boit) ;
- un autre objet soigne d'un clic droit celui qui le tient (exemple : un papier renommé « Bandage » avec ItemEdit) ;
- un clic droit sur un autre joueur avec l'objet le soigne, lui.

**L'Aiguille et le Bandage** (`needle`, `bandage`, dans l'onglet de l'addon) sont déjà parmi les objets de soin : l'Aiguille
soigne les **plaies superficielles**, le Bandage l'**hémorragie** (et l'hémorragie grave, avec un second bandage). Ils ne
soignent pas d'un simple clic, il faut réussir leur mini-jeu : **clic gauche** en main pour se soigner soi-même, **clic
droit sur une personne** pour la soigner, elle. Réussi, la conséquence est soignée et l'objet s'use ; raté, rien n'est
soigné et le bandage reste. L'Aiguille sert **5 fois** (chaque couture l'use, réussie ou non).

Le **Scalpel** (`scalpel`, **15 utilisations**) soigne les **dommages internes** : clic droit pour soi, clic droit sur une
personne pour elle. Mais il faut ouvrir pour soigner : la personne soignée reçoit aussitôt une **plaie superficielle**
(« Ouverture au scalpel »), à **recoudre avec l'Aiguille**. La **Béquille** et la **Seringue** (`crutch`, `syringe`) sont des
objets du même ensemble, sans effet par eux-mêmes : le staff choisit ce qu'ils soignent dans `/setitemconséquence`.

Le joueur soigné (et celui qui soigne) reçoit un message. Les conséquences n'ont pas d'effet en jeu par elles-mêmes :
elles servent au jeu de rôle, comme une fiche de blessures. Tout est gardé dans la sauvegarde du monde.

### `/arcanes attributs <joueur>`

Ouvre la liste de **tous les attributs** du joueur (ceux du jeu, d'Iron's Spells, la puissance et la résistance de chaque école,
ceux des autres mods), avec une recherche : on tape la nouvelle valeur (Entrée ou ✔), la flèche remet la valeur normale. Les
attributs changés sont en doré, en haut de la liste. Gardé après la mort. Sans écran : `/arcanes attributs <joueur> <attribut>
<valeur>` ou `defaut`.

### `/invsee` et `/arcanes repair`

- `/invsee <joueur>` : ouvre l'inventaire du joueur (en ligne) dans un coffre. Lignes 1 à 3 : son sac ; ligne 4 : sa
  barre d'objets ; ligne 5 : casque, plastron, jambières, bottes, main gauche. On peut prendre et mettre des objets :
  son inventaire change tout de suite. `invseePermission` (2).
- `/arcanes repair full` : la durabilité de l'objet en main remise au maximum ; `/arcanes repair <n>` : remise à *n* (de 1 au maximum de
  l'objet). `repairPermission` (2).
- `/ec` : ouvre **ton coffre de l'Ender**, où que tu sois ; `/ec <joueur>` : celui d'un autre joueur (en ligne), à
  regarder et modifier. `ecPermission` (2 par défaut ; 0 pour que tout le monde ait `/ec`) et `ecOthersPermission` (2).
- `/arcanes vitessefly <fois>` : ta **vitesse de vol** (1 = normale, de 0 à 10 ; `/arcanes vitessefly normale`) ;
  `/arcanes vitessefly <joueurs> <fois>` pour d'autres. Elle ne donne pas le vol, seulement sa vitesse (créatif, spectateur ou
  autre). `vitesseflyPermission` (2).

### Porter quelqu'un
Accroupi + clic droit main vide sur un joueur : il est tout de suite porté dans les bras (sans demande), allongé, devant le porteur, qui marche plus lentement. Pour le **lâcher** : accroupi + clic droit, n'importe où (dans le vide, sur un bloc ou sur une créature) et quoi qu'on tienne en main (le clic n'ouvre rien et ne pose rien), ou `/porter lacher`. Le porté descend en s'accroupissant. Staff : `/arcanes porter <porteur> <porté>`.

### `/vitesse` et `/hp`
`/vitesse <joueurs> <fois>` (1 = normal, 0.5 = moitié, 2 = double) ou `normale`. `/hp <joueurs> <points>` (20 = normal = 10 cœurs) ou `normal`. Gardés après la mort et la déconnexion. Les **effets** qu'un joueur a quand il meurt (donnés par `/effect` ou autrement) lui sont rendus quand il réapparaît, avec le temps qui leur restait.

### `/arcanes peur <joueurs> [secondes]`
La peur, pour ces joueurs seuls (30 s par défaut, 600 au plus) : la vue se brouille, les bords de l'écran s'assombrissent
au rythme d'un cœur qui bat, de plus en plus vite. (La jauge de peur, qui montait toute seule dans le noir, a été retirée
en 1.16.7.)

### Commandes de jeu de rôle

| Commande | Effet |
| --- | --- |
| `/setname Prénom Nom` | Le nom du personnage remplace le pseudo partout (au-dessus de la tête, liste des joueurs, tout ce qui est dit). **N'importe quels caractères** (lettres, accents, chiffres, signes, autres alphabets), jusqu'à 48 ; le premier mot est le prénom, le reste le nom (un seul mot suffit). |
| *(chat normal)* | **Hors personnage (HRP)** depuis la 1.16.4 : `[HRP] pseudo : …`, à tout le monde ; après `/local`, seulement autour de toi (25 blocs). Pour jouer ton personnage : `/me`, `/chuchoter`, `/crier`. |
| `/local [message]` | Hors personnage, autour de toi (25 blocs, `localRange`). Seul : ton chat normal passe en local (gardé à la reconnexion). |
| `/global [message]` | Hors personnage, à tout le monde. Seul : ton chat normal repasse à tout le monde. |
| `/me [portée] action` | Action en violet italique, dans le chat (rien au-dessus de la tête). 25 blocs par défaut. |
| `/roll [portée] [100]` | « Bill Denbrough a lancé un dé sur 100 : 42 » (dé sur 100 par défaut ; aussi `1d20`, `2d6`…). Avec une portée : `/roll 30 1d20`. |
| `/rollmetier` · `/rollcompetence` · `/rollmagie` | Le même dé que `/roll` (mêmes arguments), annoncé sur le thème choisi : « ⚒ [Métier] Bill Denbrough a lancé un dé sur 100 : 42 » (⚒ cuivré pour le métier, ⚔ bleu pour la compétence, ✧ violet pour la magie). Aucun système derrière : rien n'est lu ni changé sur la fiche. |
| `/helpop message` | Appelle le staff à l'aide, hors RP : chaque opérateur en ligne reçoit le message avec un petit son (nom du personnage et pseudo ; au survol, la position ; un clic propose `/tp`). Noté aussi dans le journal du serveur. Un appel toutes les 20 s. |
| `/try [portée] action` | Tente quelque chose : réussite ou échec. |
| `/chuchoter [portée] message` | 4 blocs ; un peu plus loin on voit seulement que quelqu'un chuchote. |
| `/crier [portée] message` | 48 blocs. |
| `/hrp [portée] message` | Hors personnage, à tout le monde (ou dans la portée) ; seul endroit où le pseudo apparaît. |

La **portée** est un nombre de blocs mis avant le texte : `/me 40 lève la main` est vu à 40 blocs (200 au plus,
`maxRange`). Un texte qui commence par un nombre est donc lu comme une portée (`/me 3 pommes…` : écrire `/me trois pommes…`).
| `/arcanes voir joueur` · `/arcanes voir tous` · `/arcanes voir personne` | N'être **vu et entendu que** par ce(s) joueur(s) : pour les autres le personnage n'existe plus (ni dessiné, ni entendu, ni touchable), ses paroles ne leur parviennent pas, et avec Simple Voice Chat sa voix non plus. Réservé aux maîtres du jeu par défaut (`voirPermission`). |
| `/arcanes pseudos cacher` · `/arcanes pseudos afficher` | Les pseudos au-dessus des têtes sont **cachés par défaut** ; `/arcanes pseudos afficher` les réaffiche (et `/arcanes pseudos cacher` les recache), pour tout le monde : passe par une équipe du tableau des scores (« nom jamais visible »), que le jeu de base respecte sur chaque client, avec ou sans le mod (Essential compris, qui s'accroche au nom du jeu). Les joueurs sont alors dans l'équipe `eraphones_rp` (un joueur ne peut être que dans une équipe). Maîtres du jeu. |
| `/rp` · `/arcanes qui` · `/arcanes nom joueur Prénom Nom` | Aide ; pour les maîtres du jeu : qui joue qui, nommer un personnage. |

Réglages serveur (`serverconfig/arcanes_oublies-roleplay-server.toml`) : chat normal en parole RP (`chatIsSpeech`, comme
avant la 1.16.4 ; non par défaut), portée de `/local` (`localRange`), portées (chat normal en parole RP, `/me`, `/roll` et `/try`,
chuchotement, cri, portée maximale choisie par un joueur), permissions des outils du staff (de 2 à 4, voir « Qui peut
quoi »), noms au-dessus des têtes, bulles au-dessus des têtes (désactivées par défaut).

### `/arcanes horreur` : ce que seules les victimes voient et entendent

`joueurs` accepte un pseudo ou un sélecteur (`@a`, `@a[distance=..15]`…). Rien n'apparaît dans le chat des victimes.

| Commande | Effet |
| --- | --- |
| `/arcanes horreur son <joueurs> <son> [ici]` | Un son qu'eux seuls entendent, placé autour d'eux (ou là où se tient le maître du jeu avec `ici`) : `pas` (des pas qui approchent dans leur dos), `toc` (on frappe), `porte` (une porte qui grince), `rire`, `enfants` (des rires d'enfants), `murmures`, `souffle` (une respiration dans la nuque), `coeur` (un cœur qui s'accélère), `cri`, `manege` (une boîte à musique qui se dérègle), `glas` (une cloche au loin), `gouttes`. |
| `/arcanes horreur murmure <joueurs> <texte>` | Des mots chuchotés dans leur tête : ils s'écrivent lettre par lettre au milieu de l'écran, en rouge, en tremblant. |
| `/arcanes horreur brouillard <joueurs> [secondes]` | Un brouillard épais se referme autour d'eux (60 s par défaut). |
| `/arcanes horreur coupure <joueurs> [secondes]` | La lumière vacille puis s'éteint ; un éclair de lumière de temps en temps ; elle revient en clignotant. |
| `/arcanes horreur sang <joueurs> [secondes]` | Un peu de sang au bord de la vue : un voile rouge qui bat comme un cœur, quelques coulures lentes, une éclaboussure dans un coin. |
| `/arcanes horreur flotter <joueurs> [secondes]` | Ils s'élèvent lentement et flottent (6 s par défaut), puis redescendent doucement, sans dégâts. |
| `/arcanes horreur vertige <joueurs> [secondes]` | Le monde tangue autour d'eux. |
| `/arcanes horreur tremblement <joueurs> [secondes]` | Le sol tremble et gronde. |
| `/arcanes horreur stop <joueurs>` | Arrête tout pour eux (sons à venir, visions, vertige ; ceux qui flottent redescendent doucement). |

### `/arcanes créaturedivine` : quelque chose de divin approche

| Commande | Effet |
| --- | --- |
| `/arcanes créaturedivine [secondes] [distance] [visibilite]` | Autour de l'endroit où elle est lancée, le ciel se ferme **d'un coup** sous un plafond de nuages sombres qui tourne lentement autour d'un œil noir (le soleil disparaît), la lumière tombe, un **brouillard** se referme, des **bandes noires** montent en haut et en bas de l'écran (sous la barre d'action), et le **Requiem of the Departed** retentit, encore et encore, de plus en plus grave. Par défaut 60 s, 100 blocs autour, 40 blocs de visibilité. Qui entre dans la zone le subit pour le temps qui reste, qui en sort le quitte. |
| `/arcanes créaturedivine stop` | Le ciel se rouvre (à lancer dans la zone). |

S'écrit aussi sans accent (`/arcanes creaturedivine`). Permission : `horreurPermission`.

### `/arcanes lootbox` : des coffres qui se remplissent tout seuls

La **Loot Box** (onglet créatif d'Eclipse) est un coffre Minecraft normal que le staff pose où il veut. Les joueurs l'ouvrent et prennent ce qu'il y a dedans ;
ils ne peuvent ni la casser, ni y ranger quoi que ce soit. Un petit point rouge flotte au-dessus tant qu'il y a quelque chose à prendre.

| Commande | Effet |
| --- | --- |
| `/arcanes lootbox edit` | Ouvre le réglage de la loot box regardée (ou de la plus proche à moins de 4 blocs). S'accroupir et faire un clic droit dessus fait pareil. |
| `/arcanes lootbox list` | Toutes les loot box du monde, les plus proches d'abord : nom, position, état, et deux boutons, **Aller** (téléportation) et **Modifier**. |

Dans le réglage : un clic sur un objet de ton inventaire l'ajoute **tel quel** (nom, enchantements, NBT) ; pour chacun, un **nombre** et une **chance**
de 0 à 100 % (chaque objet est tiré séparément). La **recharge** se règle en secondes, minutes, heures ou jours (0 : jamais) et se compte
à partir de la première ouverture, même serveur éteint ; ce qui restait dedans est alors remplacé. **Copier** et **Coller** reprennent une liste d'une loot box à l'autre.
Tout est enregistré au fur et à mesure.

### `/arcanes ecran` : la couleur de l'écran

Un filtre de couleur sur l'écran des joueurs choisis : eux seuls le voient, et la barre d'action, le chat et les menus
restent normaux. Il apparaît et disparaît en fondu (environ une seconde), et passe en fondu d'un filtre à l'autre.

| Commande | Effet |
| --- | --- |
| `/arcanes ecran <joueurs> <filtre> [force] [secondes]` | Filtres : `noir_et_blanc`, `sepia` (vieux souvenir), `rouge` (rage, sang), `bleu`, `vert`, `violet`, `or` (lumière dorée), `nuit` (sombre et bleuté, bords assombris), `negatif`, `sombre`, `delave` (couleurs fanées), `sature` (couleurs vives). Force de 1 à 100 (100 par défaut). Sans durée, le filtre reste jusqu'à `/arcanes ecran <joueurs> aucun`, même après une reconnexion ou une mort ; avec une durée en secondes, il s'en va tout seul. |
| `/arcanes ecran <joueurs> couleur <RRGGBB> [force] [secondes]` | Une teinte au choix, en hexadécimal : `FF8800` (orange), `3366FF` (bleu), `00FFAA` (vert d'eau)… |
| `/arcanes ecran <joueurs> aveugle [force] [secondes]` | **Écran aveugle** : le monde devient tout noir. Chaque son (pas, coups, cris, portes, un bloc qui tombe…) envoie une **onde** qui part de l'endroit du son ; là où elle passe, les **contours** s'allument un instant en traits bleu pâle (les arêtes des blocs, la silhouette des créatures et des joueurs), puis retombent dans le noir. Ses propres pas éclairent un peu autour de ses pieds, un mob qui grogne se trahit, ce qui ne fait pas de bruit reste invisible. La **Canne blanche** (un objet : onglet créatif, ou `/give <joueur> arcanes_oublies:cane`) : **clic droit** = un **coup de canne** au sol, entendu par ceux autour, qui envoie une onde bien plus loin (une fois par seconde). La main n'est plus dessinée ; la barre d'action et le chat restent visibles, et F1 n'enlève pas l'effet. La musique, la pluie, l'ambiance et les sons des menus n'envoient pas d'onde. |
| `/arcanes ecran <joueurs> chaleur [force] [secondes]` | **Chaleur corporelle** (vision thermique) : le monde passe en bleus sombres et froids, et chaque être vivant à moins de 48 blocs brille de sa chaleur, en couleurs de caméra thermique (violet, rouge, orange, jaune, blanc) : le torse plus chaud que les pieds et la tête, une petite respiration. Les morts-vivants sont froids (à peine une ombre violette), les créatures de feu ou en flammes presque blanches, les joueurs un peu plus chauds que les animaux. Plus une créature est loin, plus elle est sombre. Les murs cachent la chaleur ; l'ombre et le nom des créatures ne sont pas dessinés, la main non plus. |
| `/arcanes ecran <joueurs> chaleur_aveugle [force] [secondes]` | **Aveugle + chaleur** : l'écran aveugle ci-dessus (noir, les sons dessinent les contours en bleu froid, la canne marche), et la chaleur des êtres vivants se voit dans le noir. |
| `/arcanes ecran <joueurs> stop` (ou `aucun`) | Rend l'écran normal (filtre de couleur, écran aveugle ou chaleur). |
| `/arcanes ecran stop` | Rend son propre écran normal. |
| `/arcanes ecran` | Rappel de la commande et la liste des filtres. |

Exemples : `/arcanes ecran @a noir_et_blanc` (un souvenir en noir et blanc pour tout le monde), `/arcanes ecran Thomas rouge 60 10`
(un voile rouge à 60 % pendant 10 s), `/arcanes ecran Thomas aveugle` (Thomas devient aveugle et se guide aux sons, jusqu'à
`/arcanes ecran Thomas stop`), `/arcanes ecran Thomas aveugle 70` (le monde à peine visible, les ondes par-dessus). Avec un shader pack
(Iris…) actif, ces effets d'écran peuvent ne pas s'afficher. Permission : `ecranPermission` dans la config du serveur (2, les maîtres du jeu, par
défaut).

### `/arcanes voix` : changer de voix (Simple Voice Chat)

Avec Simple Voice Chat sur le serveur (version 2.5.27 ou plus récente, de décembre 2024), la voix du micro est
transformée **sur le serveur**, avant que quiconque l'entende : les joueurs n'ont rien à installer de plus, et la voix
changée passe aussi par `/arcanes voir` et par le téléphone. Avec une version plus ancienne, la voix reste normale.

| Commande | Effet |
| --- | --- |
| `/arcanes voix` | La liste des voix et la tienne. |
| `/arcanes voix <voix> [joueurs]` | Prendre une voix (ou la donner à des joueurs : un personnage possédé…). La hauteur et le timbre (la forme de la bouche et de la gorge) sont changés séparément : une voix grave garde une vraie bouche au lieu de sonner « ralentie ». `masque` (voix d'homme beaucoup trop grave, rauque, métallique, façon appel masqué), `demon` (deux gorges énormes, salle de pierre), `clown` (aiguë et chantante, un grognement caché dessous), `possede` (tes mots chantés par un accord sombre, vocodeur), `legion` (plusieurs voix à la fois), `robot` (une note bourdonnante qui parle), `geant`, `grave`, `enfant`, `spectre` (un souffle sans gorge), `egouts` (tunnel de béton), `radio`, `glitch` (voix qui se dérègle : saute, bégaie, se désagrège). |
| `/arcanes voix dose <10-100> [joueurs]` | Dose de l'effet en pourcentage (le reste est la vraie voix). 100 par défaut. |
| `/arcanes voix normale [joueurs]` | Retrouver sa voix. |
| `/arcanes voix ecoute` | S'entendre soi-même avec la voix changée, pour l'essayer (encore une fois pour arrêter). |

Les voix durent jusqu'au redémarrage du serveur. Permissions : `horreurPermission` et `voixPermission` (2 par défaut)
dans `serverconfig/arcanes_oublies-roleplay-server.toml`.

## L'addon « Eclipse : Addon », fusionné dans le mod

Les magies et les créatures de l'addon du serveur (version 4.0.0) font maintenant partie du mod, avec l'accord de son créateur. **Retirez l'ancien
fichier de l'addon du dossier `mods`** : le jeu refuse de démarrer avec les deux.

- `/eveil`, ses menus, ses touches et ses autres commandes marchent comme avant. Les mondes et les réglages faits avec l'addon continuent
  (les objets, les blocs et les créatures gardent leurs noms `eclipse_magies:` et `eclipse_creatures:`).
- **Page des sorts** : ses 11 écoles (Pollux, Phantasma, Causalité, Transfiguration, Foudre noire, Lune d'argent, Magma, Encre, Amour, Objets
  éveillés, Mycélius) suivent celles du mod, avec leurs grimoires **refaits dans le même style que les autres**.
- Ces grimoires sont **vides, à remplir soi-même** à la table d'inscription (12 emplacements). Ceux qu'on avait déjà gardent leurs sorts et gagnent
  des places libres.
- **Page « objets et artefacts »** : stations, soin, outils du staff, armes, artefacts, anneaux, sacoches, pièges et blocs, ceux des deux mods ensemble.
- **Page « créatures »** : le spawneur et les œufs de toutes les créatures.

- **Mycéliens** : spores, bouffées et tapis de mycélium redessinés en pixels nets (`tools/mycelian_assets.py`, ORIGINAL) ; une bouffée gonfle, se déchire
  et relâche ses spores.
- **Phalyndre** : ses scènes se voient en entier, même quand le serveur a une petite distance de vue. Qui est trop loin de son arène garde ses propres yeux.
- **Brise-Ciel et Séléné** ont leurs coups à elles dans Epic Fight. Essayé en jeu avec Epic Fight 21.18.0, Dawn Day 21.17.1.3.2 (qui demande NeoForge
  21.1.265 ou plus), ParCool 4.0.2.0 et Epic X ParCool 21.1.0. Les créatures sont vérifiées avec Embeddium 1.0.15.

Le build prend l'addon tel quel dans `addon/` (voir `mergedAddon` dans `build.gradle`) ; `merge/MergedAddon` le démarre.
Les prises de voix qu'il utilise sont citées dans `CREDITS_eclipse_creatures.txt`, dans le jar.

## Incanter avec Epic Fight

En mode combat d'Epic Fight, les **incantations d'Iron's Spells** (et tous les gestes de ce mod) se voient : les bras du corps qu'il dessine
prennent la pose du lanceur, pendant que ses jambes et son buste continuent de bouger comme en combat. Rien à régler.

## Custom NPCs avec Epic Fight

Si **Epic Fight** et **Custom NPCs** (NeoForge 1.21.1) sont installés avec Eclipse, les PNJ humains de
Custom NPCs (types `customnpc`, `customnpc64x32`, `customnpcalex`, `customnpcclassic`) prennent le corps d'Epic Fight :

- **démarche** : attente, marche, course, chute, mort et réactions aux coups d'Epic Fight, avec la tenue des armes à
  deux mains (épée à deux mains, lance, épée longue, tachi, uchigatana) ;
- **attaques** : l'IA de Custom NPCs décide toujours qui le PNJ attaque, comment il se déplace et quand il frappe (tout
  ce qui est réglé dans ses menus reste valable). Quand il frappe, son coup Minecraft est supprimé (ni dégâts, ni geste
  du bras) et l'animation d'attaque Epic Fight de son arme se joue (enchaînement de coups). Le seul coup porté est celui
  de l'animation : c'est un coup Epic Fight, avec la force de mêlée et les effets réglés dans Custom NPCs, et il ne
  touche que l'ennemi du PNJ. Si la lame passe à côté, le coup est quand même donné, une seule fois, à la fin de
  l'animation (jamais en plus du coup de l'animation) ;
- **apparence** : le corps suit la skin (bras normaux, bras fins « Alex », anciennes skins 64×32 et « classic ») avec sa
  seconde couche (chapeau, veste, manches, jambes du pantalon) ; une partie cachée dans le menu du modèle reste cachée,
  avec la couche qui la recouvre, comme dans Custom NPCs ; le chapeau en 3D de Custom NPCs devient la couche de chapeau
  plate, qui suit les mouvements de la tête ; la taille réglée dans Custom NPCs est gardée, et l'arme et l'armure
  s'affichent ;
- **PNJ déguisés en mob** (menu du modèle de Custom NPCs) : en zombie, husk, noyé, zombie-villageois, illageois
  (vindicateur, pillard, évocateur, illusionniste) ou sorcière, le PNJ est dessiné avec le corps Epic Fight de ce mob,
  donc avec sa vraie texture, ses animations et son arme. Déguisé en un autre mob (animal, araignée, squelette,
  piglin…), il garde le rendu normal de Custom NPCs, avec son arme.

- **réglage par PNJ** : dans le menu d'édition du PNJ (houe NPC), un bouton **« Combat Epic Fight : Oui / Non »** à côté
  du panneau de Custom NPCs. « Non » : le PNJ se bat comme dans Custom NPCs (coup et geste Minecraft classiques, rendu de
  Custom NPCs). Réservé aux opérateurs et aux joueurs en créatif. Le choix est gardé avec le PNJ (c'est le tag
  `arcanes_sans_epicfight`, qu'on peut aussi poser avec `/tag`).

Un PNJ qu'Epic Fight ne peut pas animer (déguisé en animal, araignée, squelette, piglin…, ou avec « Basic Limited
Renderer ») se bat toujours comme dans Custom NPCs : ainsi aucun coup n'est porté sans animation visible. Le corps
Epic Fight d'un PNJ humain est choisi d'après la taille de sa skin (une skin 64×32 prend le corps à l'ancienne mise en
page, quel que soit le type de PNJ).

Rien n'est à installer en plus : c'est un pack de données intégré à Arcanes, activé tout seul. Sans l'un des deux mods,
rien ne change.

Limites connues : avec l'option **« Basic Limited Renderer »** de Custom NPCs, le PNJ déguisé est dessiné par Custom NPCs
sans les animations d'Epic Fight, et il se bat comme dans Custom NPCs (son arme s'affiche) ; laisse-la désactivée pour
avoir les animations. Les parties
ajoutées dans Custom NPCs (oreilles, queue, ailes, tailles de membres) ne s'affichent pas sur le corps Epic Fight.

## Les gestes, pour tous les sorts

Les gestes de lancement du mod servent aussi aux **sorts de base d'Iron's Spells** et à ceux de **ses autres addons** : ceux d'Iron's ont chacun le leur ;
pour un autre mod, le geste vient du nom du sort, puis de l'animation qu'il demande, puis de sa façon d'être lancé (`spells/OtherGestures`). Gardent
leur animation : les sorts tirés à l'arc et ceux pour lesquels leur mod en a fait une exprès.
