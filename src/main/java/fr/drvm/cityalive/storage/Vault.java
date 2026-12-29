package fr.drvm.cityalive.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.jspecify.annotations.Nullable;

/** Les fichiers que le plugin écrit lui-même. Le disque n'est jamais attendu par le jeu. */
public final class Vault implements AutoCloseable {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path directory;
    private final ComponentLogger logger;
    /** Un seul fil : deux écritures d'un même fichier restent dans l'ordre. */
    private final ExecutorService writer = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("CityAlive - écriture").factory());

    public Vault(Path directory, ComponentLogger logger) {
        this.directory = directory;
        this.logger = logger;
    }

    /** @return null si le fichier n'existe pas ou n'est pas lisible ; dans ce dernier cas, il est mis de côté */
    public <T> @Nullable T read(String name, Class<T> type) {
        Path file = directory.resolve(name);
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return GSON.fromJson(Files.readString(file), type);
        } catch (IOException | JsonParseException | IllegalArgumentException e) {
            logger.error("{} est illisible, il est renommé en {}.abime", file, name, e);
            try {
                Files.move(file, file.resolveSibling(name + ".abime"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException failure) {
                logger.error("Impossible de mettre {} de côté", file, failure);
            }
            return null;
        }
    }

    /** L'objet est converti tout de suite : il peut changer ensuite sans abîmer le fichier. */
    public void write(String name, Object content) {
        writeText(name, GSON.toJson(content));
    }

    public void writeText(String name, String text) {
        Path file = directory.resolve(name);
        writer.execute(() -> {
            try {
                Files.createDirectories(file.getParent());
                Path draft = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(draft, text);
                Files.move(draft, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                logger.error("Impossible d'écrire {}", file, e);
            }
        });
    }

    /** Attend que tout soit écrit, à l'arrêt du serveur. */
    @Override
    public void close() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(10, TimeUnit.SECONDS)) {
                logger.error("Des données n'ont pas pu être écrites avant l'arrêt");
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }
}
