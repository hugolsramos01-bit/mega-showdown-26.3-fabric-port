# Wishing Weald crystal palette

The `wishing_weald.nbt` palette contained one Wishing Star Crystal state with
`facing=up` and `waterlogged=false`. The block defines only horizontal facing
and does not define waterlogging, so loading this structure produced an invalid
property warning. The block's default facing is north.

This candidate replaces that single palette entry with `facing=north` and no
waterlogged property, matching the fallback state observed when the old data is
loaded. A comparison of the decompressed NBT before and after confirmed that
the reviewed entry is the only byte-level change. A server GameTest checks that
the expected palette entry exists once and uses these valid properties. The
upstream source uses the same horizontal block property; no claim is made that
the invalid structure data originated in this port. Existing worlds and the
previous release JAR are not modified.

The Fabric build completed and all 22 required server GameTests passed,
including this palette check. Visual inspection of the generated structure
remains separate from that automated validation.
