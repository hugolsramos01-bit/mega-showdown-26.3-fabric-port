# Mega Showdown 26.3 shared-resource overlap audit

Read-only SHA-256 comparison of the Mega Showdown source checkout resource tree against the Cobblemon 26.3 source resource tree. These collisions are candidates for replacement if the two mods ship the same resource path; they need a semantic merge/rebase review. The Mega-specific assets under `assets/mega_showdown` and registry data under `data/mega_showdown` do not collide with Cobblemon paths.

## Summary

- `data\cobblemon`: 65 changed of 69 shared paths; 4 byte-identical.
- `assets\cobblemon`: 124 changed of 126 shared paths; 2 byte-identical.

## Riding schema warning

`data/cobblemon/species/generation3/rayquaza.json` is a full species override from the older source. The Cobblemon 26.3 target omits its top-level `riding` block. Mega Showdown restores the old AIR/LAND/LIQUID schema, including `speed`, `jumpVector`, and string-valued `stats`; current 26.3 ride behavior settings use typed behavior settings (for example `speedExpr`, `jumpExpr`, and additional handling/stamina fields). Those legacy keys do not map 1:1 and may be ignored or decode differently. Do not copy this species JSON over 26.3; transplant only Mega form data and explicitly port riding behavior if desired.

Other species overrides also carry complete species definitions. Preserve Cobblemon 26.3 species stats, forms, riding, behavior, and other base data; merge only Mega Showdown-specific aspects/forms/fields after schema-by-schema comparison.

## Changed shared paths: `data\cobblemon` (65)

- `dex_entries/pokemon/kalos/xerneas.json`
- `dex_entries/pokemon/kalos/zygarde.json`
- `dex_entries/pokemon/kanto/pikachu.json`
- `species_feature_assignments/ogerpon_embody_aspect.json`
- `species_feature_assignments/orb_forme.json`
- `species_feature_assignments/zygarde_power_construct.json`
- `species_features/dance_style.json`
- `species_features/mega_evolution.json`
- `species_features/percent_cells.json`
- `species/generation1/blastoise.json`
- `species/generation1/butterfree.json`
- `species/generation1/charizard.json`
- `species/generation1/eevee.json`
- `species/generation1/gengar.json`
- `species/generation1/kingler.json`
- `species/generation1/lapras.json`
- `species/generation1/machamp.json`
- `species/generation1/meowth.json`
- `species/generation1/pikachu.json`
- `species/generation1/pinsir.json`
- `species/generation1/slowbro.json`
- `species/generation1/venusaur.json`
- `species/generation3/banette.json`
- `species/generation3/kyogre.json`
- `species/generation3/mawile.json`
- `species/generation3/metagross.json`
- `species/generation3/rayquaza.json`
- `species/generation3/swampert.json`
- `species/generation4/lucario.json`
- `species/generation4/rotom.json`
- `species/generation5/audino.json`
- `species/generation5/darmanitan.json`
- `species/generation5/garbodor.json`
- `species/generation5/kyurem.json`
- `species/generation5/landorus.json`
- `species/generation5/thundurus.json`
- `species/generation5/tornadus.json`
- `species/generation6/greninja.json`
- `species/generation6/hoopa.json`
- `species/generation6/zygarde.json`
- `species/generation7/necrozma.json`
- `species/generation7/oricorio.json`
- `species/generation7b/melmetal.json`
- `species/generation8/alcremie.json`
- `species/generation8/appletun.json`
- `species/generation8/calyrex.json`
- `species/generation8/centiskorch.json`
- `species/generation8/cinderace.json`
- `species/generation8/coalossal.json`
- `species/generation8/drednaw.json`
- `species/generation8/duraludon.json`
- `species/generation8/eternatus.json`
- `species/generation8/flapple.json`
- `species/generation8/grimmsnarl.json`
- `species/generation8/inteleon.json`
- `species/generation8/kubfu.json`
- `species/generation8/orbeetle.json`
- `species/generation8/sandaconda.json`
- `species/generation8/toxtricity.json`
- `species/generation8/zacian.json`
- `species/generation8/zamazenta.json`
- `species/generation8a/enamorus.json`
- `species/generation8a/ursaluna.json`
- `species/generation9/chiyu.json`
- `species/generation9/terapagos.json`

## Changed shared paths: `assets\cobblemon` (124)

- `bedrock/pokemon/animations/0249_lugia/lugia.animation.json`
- `bedrock/pokemon/animations/0384_rayquaza/rayquaza.animation.json`
- `bedrock/pokemon/animations/0479_rotom/rotom_fan.animation.json`
- `bedrock/pokemon/animations/0479_rotom/rotom_frost.animation.json`
- `bedrock/pokemon/animations/0479_rotom/rotom_heat.animation.json`
- `bedrock/pokemon/animations/0479_rotom/rotom_mow.animation.json`
- `bedrock/pokemon/animations/0479_rotom/rotom_wash.animation.json`
- `bedrock/pokemon/animations/0479_rotom/rotom.animation.json`
- `bedrock/pokemon/animations/0531_audino/audino.animation.json`
- `bedrock/pokemon/animations/0774_minior/minior.animation.json`
- `bedrock/pokemon/models/0448_lucario/lucario.geo.json`
- `bedrock/pokemon/models/0479_rotom/rotom_fan.geo.json`
- `bedrock/pokemon/models/0479_rotom/rotom_frost.geo.json`
- `bedrock/pokemon/models/0479_rotom/rotom_heat.geo.json`
- `bedrock/pokemon/models/0479_rotom/rotom_mow.geo.json`
- `bedrock/pokemon/models/0479_rotom/rotom_wash.geo.json`
- `bedrock/pokemon/models/0479_rotom/rotom.geo.json`
- `bedrock/pokemon/models/0531_audino/audino.geo.json`
- `bedrock/pokemon/models/0774_minior/minior.geo.json`
- `bedrock/pokemon/posers/0249_lugia/lugia.json`
- `bedrock/pokemon/posers/0250_hooh/hooh.json`
- `bedrock/pokemon/posers/0380_latias/latias.json`
- `bedrock/pokemon/posers/0381_latios/latios.json`
- `bedrock/pokemon/posers/0448_lucario/lucario.json`
- `bedrock/pokemon/posers/0479_rotom/rotom_fan.json`
- `bedrock/pokemon/posers/0479_rotom/rotom_frost.json`
- `bedrock/pokemon/posers/0479_rotom/rotom_heat.json`
- `bedrock/pokemon/posers/0479_rotom/rotom_mow.json`
- `bedrock/pokemon/posers/0479_rotom/rotom_wash.json`
- `bedrock/pokemon/posers/0479_rotom/rotom.json`
- `bedrock/pokemon/posers/0531_audino/audino.json`
- `bedrock/pokemon/posers/0681_aegislash/aegislash.json`
- `bedrock/pokemon/posers/0774_minior/minior_core.json`
- `bedrock/pokemon/posers/0774_minior/minior_meteor.json`
- `bedrock/pokemon/resolvers/0380_latias/0_latias_base.json`
- `bedrock/pokemon/resolvers/0381_latios/0_latios_base.json`
- `bedrock/pokemon/resolvers/0384_rayquaza/0_rayquaza_base.json`
- `bedrock/pokemon/resolvers/0479_rotom/0_rotom_base.json`
- `bedrock/pokemon/resolvers/0479_rotom/1_rotom_heat.json`
- `bedrock/pokemon/resolvers/0479_rotom/2_rotom_wash.json`
- `bedrock/pokemon/resolvers/0479_rotom/3_rotom_frost.json`
- `bedrock/pokemon/resolvers/0479_rotom/4_rotom_fan.json`
- `bedrock/pokemon/resolvers/0479_rotom/5_rotom_mow.json`
- `bedrock/pokemon/resolvers/0531_audino/0_audino_base.json`
- `bedrock/pokemon/resolvers/0716_xerneas/0_xerneas_base.json`
- `bedrock/pokemon/resolvers/0746_wishiwashi/1_wishiwashi_school.json`
- `bedrock/pokemon/resolvers/0778_mimikyu/0_mimikyu_base.json`
- `lang/de_de.json`
- `lang/en_us.json`
- `lang/es_es.json`
- `lang/fr_fr.json`
- `lang/ja_jp.json`
- `lang/ko_kr.json`
- `lang/pt_br.json`
- `sounds.json`
- `sounds/pokemon/arceus/arceus_cry.ogg`
- `sounds/pokemon/bisharp/bisharp_cry.ogg`
- `sounds/pokemon/dialga/dialga_cry.ogg`
- `sounds/pokemon/enamorus/enamorus_cry.ogg`
- `sounds/pokemon/entei/entei_cry.ogg`
- `sounds/pokemon/eternatus/eternatus_cry.ogg`
- `sounds/pokemon/giratina/giratina_cry.ogg`
- `sounds/pokemon/groudon/groudon_cry.ogg`
- `sounds/pokemon/hoopa/hoopa_cry.ogg`
- `sounds/pokemon/keldeo/keldeo_cry.ogg`
- `sounds/pokemon/kingambit/kingambit_cry.ogg`
- `sounds/pokemon/kubfu/kubfu_cry.ogg`
- `sounds/pokemon/kyogre/kyogre_cry.ogg`
- `sounds/pokemon/kyurem/kyurem_cry.ogg`
- `sounds/pokemon/landorus/landorus_cry.ogg`
- `sounds/pokemon/latias/latias_cry.ogg`
- `sounds/pokemon/latios/latios_cry.ogg`
- `sounds/pokemon/palkia/palkia_cry.ogg`
- `sounds/pokemon/pawniard/pawniard_cry.ogg`
- `sounds/pokemon/rayquaza/rayquaza_cry.ogg`
- `sounds/pokemon/reshiram/reshiram_cry.ogg`
- `sounds/pokemon/rotom/rotom_cry.ogg`
- `sounds/pokemon/scizor/scizor_cry.ogg`
- `sounds/pokemon/silvally/silvally_cry.ogg`
- `sounds/pokemon/thundurus/thundurus_cry.ogg`
- `sounds/pokemon/tornadus/tornadus_cry.ogg`
- `sounds/pokemon/typenull/typenull_cry.ogg`
- `sounds/pokemon/urshifu/urshifu_cry.ogg`
- `sounds/pokemon/victini/victini_cry.ogg`
- `sounds/pokemon/virizion/virizion_cry.ogg`
- `sounds/pokemon/zacian/zacian_cry.ogg`
- `sounds/pokemon/zamazenta/zamazenta_cry.ogg`
- `sounds/pokemon/zekrom/zekrom_cry.ogg`
- `sounds/pokemon/zygarde/zygarde_cry.ogg`
- `textures/pokemon/0025_pikachu/pikachu_gigantamax.png`
- `textures/pokemon/0133_eevee/eevee_gigantamax.png`
- `textures/pokemon/0380_latias/latias_shiny.png`
- `textures/pokemon/0380_latias/latias.png`
- `textures/pokemon/0381_latios/latios_shiny.png`
- `textures/pokemon/0381_latios/latios.png`
- `textures/pokemon/0384_rayquaza/rayquaza_shiny.png`
- `textures/pokemon/0384_rayquaza/rayquaza.png`
- `textures/pokemon/0448_lucario/lucario_alpha.png`
- `textures/pokemon/0448_lucario/lucario_shiny.png`
- `textures/pokemon/0448_lucario/lucario.png`
- `textures/pokemon/0479_rotom/fan/rotom_fan_emissive.png`
- `textures/pokemon/0479_rotom/fan/rotom_fan_shiny_emissive.png`
- `textures/pokemon/0479_rotom/fan/rotom_fan_shiny.png`
- `textures/pokemon/0479_rotom/fan/rotom_fan.png`
- `textures/pokemon/0479_rotom/frost/rotom_frost_emissive.png`
- `textures/pokemon/0479_rotom/frost/rotom_frost_shiny_emissive.png`
- `textures/pokemon/0479_rotom/frost/rotom_frost_shiny.png`
- `textures/pokemon/0479_rotom/frost/rotom_frost.png`
- `textures/pokemon/0479_rotom/heat/rotom_heat_emissive.png`
- `textures/pokemon/0479_rotom/heat/rotom_heat_shiny_emissive.png`
- `textures/pokemon/0479_rotom/heat/rotom_heat_shiny.png`
- `textures/pokemon/0479_rotom/heat/rotom_heat.png`
- `textures/pokemon/0479_rotom/mow/rotom_mow_emissive.png`
- `textures/pokemon/0479_rotom/mow/rotom_mow_shiny_emissive.png`
- `textures/pokemon/0479_rotom/mow/rotom_mow_shiny.png`
- `textures/pokemon/0479_rotom/mow/rotom_mow.png`
- `textures/pokemon/0479_rotom/rotom_emissive.png`
- `textures/pokemon/0479_rotom/rotom_shiny_emissive.png`
- `textures/pokemon/0479_rotom/rotom_shiny.png`
- `textures/pokemon/0479_rotom/rotom.png`
- `textures/pokemon/0479_rotom/wash/rotom_wash_emissive.png`
- `textures/pokemon/0479_rotom/wash/rotom_wash_shiny_emissive.png`
- `textures/pokemon/0479_rotom/wash/rotom_wash_shiny.png`
- `textures/pokemon/0479_rotom/wash/rotom_wash.png`

## Representative Mega references checked by the new GameTest

- Species forms/aspects: Charizard Mega-X/Mega-Y, Mewtwo Mega-X/Mega-Y, Rayquaza Mega.
- Stone registry mappings: Charizardite X/Y and Mewtwonite X/Y, including the target species and applied Mega aspect.
- Resolver paths: the matching aspect variation, model, explicit poser where configured, and every `cobblemon:textures/...` reference in the selected variation/layers.
- Special case: Rayquaza has no Mega Stone mapping; the test checks that `dragonascent` exists because source code gates its special Mega path on that move.

This is a source-overlap inventory, not proof that every collision is necessarily loaded as an overriding resource at runtime. The GameTest validates representative loaded forms and Mega references; production overlays must keep 26.3 base resources authoritative.

## Functional disposition of the 124 asset collisions

The 124 changed `assets/cobblemon` paths are all old Cobblemon base-resource paths carried in the Mega Showdown source checkout. They are not the Mega form assets themselves. Preserve the Cobblemon 26.3 version for every colliding path; add Mega Showdown resources from paths that do not collide, then merge only the references/keys that are needed.

| Collision group | Count | Disposition |
| --- | ---: | --- |
| Bedrock animations, models, and posers | 36 | Keep Cobblemon 26.3. These define base Pokémon visuals and animation contracts. Mega models/textures use separate files. |
| Bedrock base resolvers | 13 | Keep the 26.3 base variation list and add Mega variation files/entries without replacing it. Existing examples include Rayquaza, Latias/Latios, Rotom, Audino, Xerneas, Wishiwashi, and Mimikyu. |
| Pokémon textures | 35 | Keep 26.3. The collisions are base/shiny/alpha/Gigantamax or Rotom-form textures, not Mega textures. Mega textures have separate `*_mega*.png` names. |
| Pokémon cry audio | 34 | Keep 26.3 audio. These are existing species' base cries. Mega-specific cry files are additional audio files. |
| `sounds.json` | 1 | Merge sound-event keys. Preserve 26.3 definitions for duplicate keys; add only source-only keys whose referenced files exist and whose forms actually use them. |
| Locale JSON | 7 | Merge selected keys, not entire files. Keep 26.3 values for duplicate keys; add only Mega Showdown-specific missing translations. |

### Evidence from the sound and locale manifests

- The source `sounds.json` has 64 keys. Against the 2,829-key Cobblemon 26.3 file, 32 keys overlap: 30 are identical and 2 differ (`pokemon.minior.cry` and `pokemon.virizion.cry`). The source-only 32 keys point to audio resources present in the Mega source assets; some are Mega-specific cries and others are existing alternate-form cries. Retain the modern 26.3 definitions for the two conflicts, and merge the needed source-only events with their OGG files.
- The seven old locale manifests are not safe replacements. For example, the English file has 706 keys, 138 overlapping Cobblemon 26.3; 97 of those overlap values differ. Several Mega form names would regress from modern names such as “Mega Charizard” to the generic label “Mega.” Keep 26.3 translations on conflicts and review only missing keys actually referenced by Mega Showdown code/data.
- The Mega source `ko_kr.json` is malformed JSON (parse error around line 834: a missing comma before the Pikachu cosplay entries). It cannot be merged or loaded as-is; repair it only if Korean localization is in scope.

### Representative visual regressions avoided by preserving 26.3

- The old Rayquaza base resolver selects a different model/poser and omits the current base variation's extra layers. The 26.3 resolver should stay authoritative; the Mega resolver file is a separate path and can be added as an extra variation.
- Latias/Latios old base resolvers similarly replace a current base model with an older model reference. Their Mega models, textures, and resolver entries are separate resources.
- Rotom, Audino, Minior, and Lucario collisions include base geometry, poser, resolver, texture, animation, shiny, or alpha resources. These affect normal species and forms even when no Mega is active, so copying the old files would regress unrelated gameplay/rendering.

The deliberate merge rule is: **26.3 wins for every existing Cobblemon base key/path; Mega Showdown contributes only distinct files and narrowly merged additions.** The resource GameTest is a presence/reference check for representative Mega forms, not a proof that every visual form has been rendered in-game.

## Related `data/cobblemon` collisions

The 124 asset collisions sit beside 65 changed shared datapack files. Those are a separate, higher-impact risk because the species files are complete definitions, not patches:

- `species_features/mega_evolution.json`: Cobblemon 26.3 already defines the `mega`, `mega_x`, and `mega_y` choices. Mega Showdown adds `mega_z`; preserve the 26.3 feature schema/default and add only that choice when needed.
- The three changed species feature assignments (`ogerpon_embody_aspect`, `orb_forme`, `zygarde_power_construct`) and three changed Pokédex entries are base Cobblemon data. Keep 26.3 versions.
- The 56 changed species JSON files contain full species data. Some contribute Mega forms, but many also differ in modern base behavior, riding, stats, moves, drops, or non-Mega forms. Merge at the species/form field level; never replace these complete files wholesale. Charizard and Rayquaza already have Mega forms in Cobblemon 26.3, so those are also useful examples where importing the older whole file would regress base fields without adding the form itself.

The data GameTest currently checks representative Mega forms and stone mappings at runtime. It does not establish that every one of the 56 species definitions has been safely merged.
