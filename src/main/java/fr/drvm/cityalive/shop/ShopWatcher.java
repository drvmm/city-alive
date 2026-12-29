package fr.drvm.cityalive.shop;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.storage.Vault;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jspecify.annotations.Nullable;

/** Surveille les boutiques et rapporte ce qui mérite une rumeur. */
public final class ShopWatcher {

    public static final String UNIFIER = "ShopkeeperUnifier";
    private static final String SHOPKEEPERS = "Shopkeepers";
    private static final String FILE = "shops.json";
    private static final int PERIOD = 100;

    private final Plugin plugin;
    private final ComponentLogger logger;
    private final Vault vault;
    private final ShopLedger ledger = new ShopLedger();
    private final Consumer<ShopNews> onNews;
    private final Consumer<List<UUID>> onGone;
    private Settings.@Nullable Shops settings;
    private @Nullable ShopSource source;
    private @Nullable BukkitTask task;

    public ShopWatcher(Plugin plugin, Vault vault, Consumer<ShopNews> onNews, Consumer<List<UUID>> onGone) {
        this.plugin = plugin;
        this.logger = plugin.getComponentLogger();
        this.vault = vault;
        this.onNews = onNews;
        this.onGone = onGone;
        ShopLedger.Data saved = vault.read(FILE, ShopLedger.Data.class);
        if (saved != null) {
            ledger.load(saved);
        }
    }

    /** @return le nom du plugin suivi, ou null si aucun ne l'est */
    public @Nullable String start(Settings settings, ItemNames names) {
        stop();
        this.settings = settings.shops();
        source = settings.shops().enabled() ? open(settings.integrations().shopkeeperUnifier(), new TradeReader(names)) : null;
        if (source == null) {
            return null;
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::check, PERIOD, PERIOD);
        return source.name();
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (source != null) {
            source.close();
            source = null;
        }
    }

    private @Nullable ShopSource open(boolean useUnifier, TradeReader trades) {
        Plugin unifier = Bukkit.getPluginManager().getPlugin(UNIFIER);
        if (useUnifier && unifier != null && unifier.isEnabled()) {
            try {
                return new UnifierShops(unifier, trades);
            } catch (LinkageError changed) {
                logger.warn("Cette version de Shopkeeper Unifier n'est pas reconnue : les boutiques sont lues dans Shopkeepers.", changed);
            }
        }
        if (!Bukkit.getPluginManager().isPluginEnabled(SHOPKEEPERS)) {
            return null;
        }
        try {
            return new ShopkeepersShops(plugin, trades);
        } catch (LinkageError changed) {
            logger.warn("Cette version de Shopkeepers n'est pas reconnue : pas de rumeurs sur les boutiques.", changed);
            return null;
        }
    }

    private void check() {
        if (source == null || settings == null) {
            return;
        }
        try {
            if (!source.changed()) {
                return;
            }
            ShopSource.Update update = source.read();
            ShopLedger.Findings findings = ledger.update(source.name(), update, settings, System.currentTimeMillis());
            if (!findings.gone().isEmpty()) {
                onGone.accept(findings.gone());
            }
            findings.news().forEach(onNews);
            if (!update.changed().isEmpty() || !findings.gone().isEmpty()) {
                vault.write(FILE, ledger.data());
            }
        } catch (LinkageError changed) {
            logger.warn("{} a changé : les boutiques ne sont plus suivies.", source.name(), changed);
            stop();
        }
    }
}
