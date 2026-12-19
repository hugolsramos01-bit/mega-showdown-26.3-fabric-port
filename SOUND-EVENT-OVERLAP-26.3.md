# Candidate: Cobblemon sound-event overlap

The published dev.2 JAR contains 1,729 entries in its Cobblemon namespace
`sounds.json`. Compared with the public Cobblemon 1.8.4 dev.2 JAR, 1,697
definitions are repeated and 32 occur only in Mega Showdown. All the shared
definitions in Mega are identical to or strict sound-list subsets of the
Cobblemon definition; non-sound metadata agrees.

The inspected Fabric resource-loader v1 registers mod resource packs separately.
Minecraft 26.3's `SoundManager` reads the resource stack and appends entries
for events that do not set `replace`. For the twelve item-block events where
the old Mega definitions contain three of Cobblemon's four clips, loading both
lists would give the original three clips two entries each and the fourth one
entry. This changes relative random weighting. Identical duplicate lists
repeat all choices equally; no audible regression is asserted for those events.

This candidate retains the 32 Mega-only events exactly and removes the 1,697
redundant declarations. `tools/verify_sound_overlay.py` compares the candidate
against the reviewed Cobblemon and previous Mega release JARs, checks all
removed definitions are redundant, and checks that all retained sound files
exist across the two JARs. It does not include or require private voices.
The removed identifiers and definitions were also checked against the local
public Cobblemon 1.8.2 port source: all were already present there, and none
of the 32 retained identifiers overlaps that baseline.

This is a source candidate, not a release. The dedicated server GameTest
completed with all 21 required tests passing, including the check that the
candidate has no shared Cobblemon event identifiers. The Fabric JAR build and
its mixin checks passed too.

In separate isolated client/server runs using the r32 pack, the actual client
sound manager reported weight 7 for `block.item_block.bottle_liquid.break`
with Mega dev.2 and weight 4 with this candidate. The Gengar Mega cry remained
registered at weight 1; a separately supplied Bulbasaur ambient event remained
registered at weight 2. These are registration checks, not listening tests of
all 32 cries. Keep the previous released artifacts and test worlds intact.
