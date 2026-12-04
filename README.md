# Mega Showdown — Fabric 26.3 community port

> **Experimental source candidate.** This unofficial adaptation is based on
> [Mega Showdown](https://github.com/yajatkaul/CobblemonMegaShowdown) 1.3.1 by
> Yajat Kaul and contributors. It is not an official release or endorsement.
> Back up worlds and use matching builds on all clients and the server.

| Minecraft | Loader | Java | Original baseline |
| --- | --- | --- | --- |
| 26.3 | Fabric 0.19.5+ | 25 | Mega Showdown 1.3.1 |

The source build requires compatible 26.3 versions of Cobblemon, Fabric API,
Architectury, Accessories and owo-lib; see `gradle.properties` and the build
files for the development dependency setup. The historical server tests used
the Cobblemon 1.8.2 port; the 1.8.4 integration and final public artifact need
their own validation. NeoForge, TBCS and real-player multiplayer have not been
validated. Individual battle and resource checks do not prove every gimmick or
combination works.

An [experimental dev.2 JAR](https://github.com/hugolsramos01-bit/mega-showdown-26.3-fabric-port/releases/tag/mega-1.3.1-26.3-dev.2)
is available for testing. Check its release notes and use matching builds; it
is not a stable release.

The `dev.2` build removes inherited references to private voice files from
Mega's sound mappings. Standard Cobblemon ambience and user-provided resource
packs remain responsible for their own sound events. A build guard prevents
accidentally merging those private mappings into a public artifact again. An
external offline client connected to an isolated 1.8.4 server with dev.2 and
the other public pack mods; its log reported no missing private-voice paths.
This checks startup and connection, not the audibility of every sound.

On 3 December 2026, all 21 required server GameTests passed with the local
Cobblemon 1.8.2 development runtime and Fabric API 0.162.0+26.3. These include
selected real Showdown battle scenarios; they do not establish compatibility
with the public Cobblemon 1.8.4 build or authenticated multiplayer.

### Building the candidate

Install JDK 25 and Python 3. This development build resolves Cobblemon's
`1.8.2+26.3` compile and full development-runtime artifacts from Maven local;
those artifacts are not currently published to a public Maven repository. One
preparation route is to check out the [public 1.8.2 port](https://github.com/hugolsramos01-bit/cobblemon-26.3-fabric-port/tree/main),
then use the RCT port's [`prepare-cobblemon-runtime.ps1`](https://github.com/hugolsramos01-bit/rctmod-26.3-fabric-port/blob/fabric/26.3-public-candidate/scripts/prepare-cobblemon-runtime.ps1)
with `-CobblemonPath` pointing at that checkout. The script publishes both
required artifacts to Maven local. Point `-PcobblemonRepo` at the same checkout
if it is not `../cobblemon-26.3-port`, then run:

```powershell
.\gradlew.bat :fabric:build -PcobblemonRepo="C:\path\to\cobblemon"
```

On other systems use `./gradlew` and prepare the same Maven coordinates with an
equivalent script. The generated Fabric JAR appears in `fabric/build/libs/`.
The build still relies on locally prepared Cobblemon artifacts and the
documented 26.3 Accessories and owo-lib forks; it is not yet a one-command
clean-room build. Automated CurseForge/Modrinth publishing to the original
project's IDs is deliberately disabled.

The original [Mega Showdown license](LICENSE.md), model credits and other
upstream notices apply. The license contains restrictions and is not presented
as an OSI-approved open-source license. This repository does not include the
user-supplied private Pokémon audio of the separate Cobblemon installation.

Related 26.3 projects: [Cobblemon](https://github.com/hugolsramos01-bit/cobblemon-26.3-fabric-port/tree/fabric/26.3-cobblemon-1.8.4),
[Raid Dens](https://github.com/hugolsramos01-bit/cobblemon-raiddens-26.3-fabric-port),
and the [community port index](https://github.com/hugolsramos01-bit/cobblemon-26.3-ecosystem).

Original project description follows.

---

![](https://media.forgecdn.net/attachments/description/1189523/description_6488e172-95fe-46d0-b211-c47ba4ba1b76.png)
![](https://media.forgecdn.net/attachments/description/1189523/description_b45b4497-b99b-478b-bb78-816ecf83e727.png)

![](https://media.forgecdn.net/attachments/description/1189523/description_4bd2641e-5eea-4372-ad16-c23019a5a43e.png)
![](https://media.forgecdn.net/attachments/description/1189523/description_4b74b831-b235-42c6-ab80-34dd9c3f2ce1.png)

![](https://media.forgecdn.net/attachments/description/1189523/description_a2e4b377-84ff-4037-8f79-7e1a07b626ec.png)

---

## **Datapack Support**

![](https://media.forgecdn.net/attachments/description/1189523/description_97ed6f11-026f-449b-97ee-86e1500c2794.png)

You can datapack almost everything in this mod, including:

* Custom Megas
* Gigantamax (G-Max) forms
* Custom Pokémon types
* And much more

📖 Wiki:
[https://github.com/yajatkaul/CobblemonMegaShowdown/wiki](https://github.com/yajatkaul/CobblemonMegaShowdown/wiki)

---

## **Accessories Integration**

![](https://media.forgecdn.net/attachments/description/1189523/description_b8f1e56c-7f90-47dd-948c-e096d5b53918.png)

![](https://media.forgecdn.net/attachments/description/1189523/description_231b647f-88e3-485a-b07f-1ed063068956.png)

---

## **Features**

* Datapackable features
* Cosmetics support
* All form changes
* Riding supported
* All 48 Megas
* Accessories support
* Adds Primals
* Adds battle mechanics:

  * Tera gimmick
  * Mega Evolution
  * Z-Moves
  * Dynamax
  * Ultra Burst
* All fusion Pokémon

---

## **Credits**

All credits and model usage details are listed here:
👉 [https://docs.google.com/spreadsheets/d/1VPRia2W_7wqhbwSGv1845qmXw_FtjZ4FDhr58fRZFSM/edit?usp=sharing](https://docs.google.com/spreadsheets/d/1VPRia2W_7wqhbwSGv1845qmXw_FtjZ4FDhr58fRZFSM/edit?usp=sharing)

---

## **Incompatibilities**

Known incompatible addons/datapacks:
👉 [https://docs.google.com/spreadsheets/d/1pVLaT_dkQnQ2oO1IrJwf0RzkZNgqds2RMlYYOtqBVGg/edit?usp=sharing](https://docs.google.com/spreadsheets/d/1pVLaT_dkQnQ2oO1IrJwf0RzkZNgqds2RMlYYOtqBVGg/edit?usp=sharing)

---

## **Socials**

This mod includes all the megas that exist. For any help or questions, you can join my Discord:

[![Join us on Discord](https://substackcdn.com/image/fetch/w_1456,c_limit,f_auto,q_auto\:good,fl_progressive\:steep/https://substack-post-media.s3.amazonaws.com/public/images/8a41e45e-aac9-44e5-8b69-55a81058ecbf_875x280.png)](https://discord.gg/egeWG4GXhN)
