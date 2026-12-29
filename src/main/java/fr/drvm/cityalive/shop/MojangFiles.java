package fr.drvm.cityalive.shop;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Télécharge chez Mojang ce que le serveur n'a pas : les noms des objets dans une autre langue que l'anglais.
 * Le plugin n'a pas le droit de les distribuer lui-même. Appel bloquant.
 */
public final class MojangFiles {

    private static final String VERSIONS = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final String ASSETS = "https://resources.download.minecraft.net/";

    private MojangFiles() {
    }

    /** @param name par exemple {@code minecraft/lang/fr_fr.json} */
    public static void downloadAsset(String version, String name, Path file) throws IOException {
        String index = version(version).getAsJsonObject("assetIndex").get("url").getAsString();
        JsonObject asset = fetch(index).getAsJsonObject("objects").getAsJsonObject(name);
        if (asset == null) {
            throw new IOException(name + " n'existe pas dans Minecraft " + version);
        }
        String hash = asset.get("hash").getAsString();
        download(ASSETS + hash.substring(0, 2) + "/" + hash, file);
    }

    private static JsonObject version(String version) throws IOException {
        for (JsonElement entry : fetch(VERSIONS).getAsJsonArray("versions")) {
            if (entry.getAsJsonObject().get("id").getAsString().equals(version)) {
                return fetch(entry.getAsJsonObject().get("url").getAsString());
            }
        }
        throw new IOException("version " + version + " inconnue de Mojang");
    }

    /** Passe par un fichier temporaire : un téléchargement interrompu ne laisse pas de fichier tronqué. */
    private static void download(String url, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        Path partial = Files.createTempFile(file.getParent(), "download", ".part");
        try (InputStream body = open(url)) {
            Files.copy(body, partial, StandardCopyOption.REPLACE_EXISTING);
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(partial);
        }
    }

    private static JsonObject fetch(String url) throws IOException {
        try (Reader reader = new InputStreamReader(open(url), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static InputStream open(String url) throws IOException {
        URLConnection connection = URI.create(url).toURL().openConnection();
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(20_000);
        return connection.getInputStream();
    }
}
