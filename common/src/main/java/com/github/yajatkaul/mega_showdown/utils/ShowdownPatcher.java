package com.github.yajatkaul.mega_showdown.utils;

import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ShowdownPatcher {
    private static final String PATCH_VERSION = "1.3.3";
    private static final Gson GSON = new Gson();
    private static final List<PatchFile> PATCH_FILES = List.of(
            new PatchFile("/assets/mega_showdown/showdown/moves.js", "data/moves.js"),
            new PatchFile("/assets/mega_showdown/showdown/battle-actions.js", "sim/battle-actions.js"),
            new PatchFile("/assets/mega_showdown/showdown/battle.js", "sim/battle.js"),
            new PatchFile("/assets/mega_showdown/showdown/pokemon.js", "sim/pokemon.js"),
            new PatchFile("/assets/mega_showdown/showdown/abilities.js", "data/abilities.js"),
            new PatchFile("/assets/mega_showdown/showdown/side.js", "sim/side.js"),
            new PatchFile("/assets/mega_showdown/showdown/conditions.js", "data/conditions.js"),
            new PatchFile("/assets/mega_showdown/showdown/index.js", "index.js"),
            new PatchFile("/assets/mega_showdown/showdown/mods/items.js", "data/mods/cobblemon/items.js"),
            new PatchFile("/assets/mega_showdown/showdown/mods/conditions.js", "data/mods/cobblemon/conditions.js"),
            new PatchFile("/assets/mega_showdown/showdown/mods/typechart.js", "data/mods/cobblemon/typechart.js"),
            new PatchFile("/assets/mega_showdown/showdown/mods/moves.js", "data/mods/cobblemon/moves.js"),
            new PatchFile("/assets/mega_showdown/showdown/mods/abilities.js", "data/mods/cobblemon/abilities.js")
    );

    public static void patch() {
        patch(Path.of("./showdown"));
    }

    /** Visible for the runtime regression test; normal startup uses {@link #patch()}. */
    public static void patch(Path showdownRoot) {
        if (!MegaShowdownConfig.msdPatchAutoUpdate) return;

        Path showdown = showdownRoot.toAbsolutePath().normalize();
        Path marker = showdown.resolve("MSDPatch.json");
        try {
            Files.createDirectories(showdown.resolve("sim"));
            Files.createDirectories(showdown.resolve("data"));

            String showdownVersion = readShowdownVersion(showdown.resolve("showdown.json"));
            Map<String, String> expectedHashes = expectedResourceHashes();
            if (showdownVersion != null && isUpToDate(marker, showdown, showdownVersion, expectedHashes)) {
                MegaShowdown.LOGGER.info("Showdown files are up to date (patch v{} / Showdown {}).", PATCH_VERSION, showdownVersion);
                return;
            }

            Path transaction = Files.createTempDirectory(showdown, ".msd-patch-");
            Map<Path, Path> backups = new LinkedHashMap<>();
            List<Path> installed = new java.util.ArrayList<>();
            try {
                Path stagedFiles = transaction.resolve("new");
                Path backupFiles = transaction.resolve("backup");
                for (PatchFile file : PATCH_FILES) {
                    Path staged = stagedFiles.resolve(file.targetPath());
                    Files.createDirectories(staged.getParent());
                    try (InputStream source = ShowdownPatcher.class.getResourceAsStream(file.resourcePath())) {
                        if (source == null) throw new IOException("Patch resource not found: " + file.resourcePath());
                        Files.copy(source, staged);
                    }
                    if (!expectedHashes.get(file.targetPath()).equals(hashFile(staged))) {
                        throw new IOException("Staged patch file did not match its packaged resource: " + staged);
                    }
                }

                Path stagedMarker = null;
                if (showdownVersion != null) {
                    stagedMarker = stagedFiles.resolve("MSDPatch.json");
                    Files.createDirectories(stagedMarker.getParent());
                    writeMarker(stagedMarker, showdownVersion, expectedHashes);
                }

                for (PatchFile file : PATCH_FILES) {
                    Path target = showdown.resolve(file.targetPath());
                    Path staged = stagedFiles.resolve(file.targetPath());
                    installWithBackup(staged, target, backupFiles, backups, installed);
                    MegaShowdown.LOGGER.info("Loaded fallback file: {}", target);
                }
                // The marker is installed last so it can never certify a partial patch set.
                if (stagedMarker != null) {
                    installWithBackup(stagedMarker, marker, backupFiles, backups, installed);
                } else {
                    MegaShowdown.LOGGER.warn("Showdown metadata is missing; the patch will be verified and reapplied on next startup.");
                }
                MegaShowdown.LOGGER.info("Showdown patch files are ready.");
            } catch (IOException failure) {
                IOException rollbackFailure = rollback(backups, installed);
                if (rollbackFailure != null) failure.addSuppressed(rollbackFailure);
                throw failure;
            } finally {
                try {
                    deleteTree(transaction);
                } catch (IOException cleanupFailure) {
                    MegaShowdown.LOGGER.warn("Could not remove temporary Showdown patch transaction directory {}", transaction, cleanupFailure);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not transactionally install the required Mega Showdown patch files; battle startup is blocked to avoid mixing patched and unpatched Showdown scripts.", e);
        }
    }

    private static void installWithBackup(Path staged, Path target, Path backupRoot,
            Map<Path, Path> backups, List<Path> installed) throws IOException {
        Files.createDirectories(target.getParent());
        if (Files.exists(target)) {
            Path backup = backupRoot.resolve(target.getParent().getFileName()).resolve(target.getFileName());
            Files.createDirectories(backup.getParent());
            move(target, backup);
            backups.put(target, backup);
        }
        // Track before moving so a failed install can still restore its backup
        // through the same rollback path as earlier files.
        installed.add(target);
        move(staged, target);
    }

    private static IOException rollback(Map<Path, Path> backups, List<Path> installed) {
        IOException failure = null;
        for (int index = installed.size() - 1; index >= 0; index--) {
            Path target = installed.get(index);
            try {
                Files.deleteIfExists(target);
                Path backup = backups.get(target);
                if (backup != null && Files.exists(backup)) move(backup, target);
            } catch (IOException rollbackError) {
                if (failure == null) failure = rollbackError;
                else failure.addSuppressed(rollbackError);
            }
        }
        return failure;
    }

    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(source, target);
        }
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static String readShowdownVersion(Path metadataPath) throws IOException {
        if (!Files.isRegularFile(metadataPath)) return null;
        try (Reader reader = Files.newBufferedReader(metadataPath, StandardCharsets.UTF_8)) {
            JsonObject metadata = GSON.fromJson(reader, JsonObject.class);
            if (metadata == null || !metadata.has("showdownVersion") || metadata.get("showdownVersion").isJsonNull()) return null;
            return metadata.get("showdownVersion").getAsString();
        } catch (RuntimeException e) {
            MegaShowdown.LOGGER.warn("Could not read Showdown version metadata at {}; patch will not be cached.", metadataPath, e);
            return null;
        }
    }

    private static boolean isUpToDate(Path markerPath, Path showdownRoot, String showdownVersion,
            Map<String, String> expectedHashes) throws IOException {
        if (!Files.isRegularFile(markerPath)) return false;
        try (Reader reader = Files.newBufferedReader(markerPath, StandardCharsets.UTF_8)) {
            JsonObject marker = GSON.fromJson(reader, JsonObject.class);
            if (marker == null || !marker.has("patchVersion") || !marker.has("showdownVersion") || !marker.has("files")) return false;
            if (!PATCH_VERSION.equals(marker.get("patchVersion").getAsString())
                    || !showdownVersion.equals(marker.get("showdownVersion").getAsString())) return false;

            JsonObject files = marker.getAsJsonObject("files");
            if (files == null || files.size() != expectedHashes.size()) return false;
            for (var entry : expectedHashes.entrySet()) {
                if (!files.has(entry.getKey()) || !entry.getValue().equals(files.get(entry.getKey()).getAsString())) return false;
                Path target = showdownRoot.resolve(entry.getKey());
                if (!Files.isRegularFile(target) || !entry.getValue().equals(hashFile(target))) return false;
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static Map<String, String> expectedResourceHashes() throws IOException {
        Map<String, String> hashes = new LinkedHashMap<>();
        for (PatchFile file : PATCH_FILES) {
            try (InputStream source = ShowdownPatcher.class.getResourceAsStream(file.resourcePath())) {
                if (source == null) throw new IOException("Patch resource not found: " + file.resourcePath());
                hashes.put(file.targetPath(), hash(source));
            }
        }
        return hashes;
    }

    private static void writeMarker(Path markerPath, String showdownVersion, Map<String, String> hashes) throws IOException {
        JsonObject marker = new JsonObject();
        marker.addProperty("patchVersion", PATCH_VERSION);
        marker.addProperty("showdownVersion", showdownVersion);
        JsonObject files = new JsonObject();
        hashes.forEach(files::addProperty);
        marker.add("files", files);
        Files.writeString(markerPath, GSON.toJson(marker), StandardCharsets.UTF_8);
    }

    private static String hashFile(Path path) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            return hash(input);
        }
    }

    private static String hash(InputStream input) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            for (int read; (read = input.read(buffer)) != -1;) digest.update(buffer, 0, read);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private record PatchFile(String resourcePath, String targetPath) {}
}
