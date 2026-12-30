package fr.drvm.cityalive;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

import fr.drvm.cityalive.city.CityPlan;
import fr.drvm.cityalive.command.CityCommand;
import fr.drvm.cityalive.command.RoleplayCommand;
import fr.drvm.cityalive.command.RumorCommand;
import fr.drvm.cityalive.config.Messages;
import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.dialog.RumorDialogs;
import fr.drvm.cityalive.npc.Census;
import fr.drvm.cityalive.npc.Crowd;
import fr.drvm.cityalive.npc.Roleplay;
import fr.drvm.cityalive.outfit.ArmorPlusOutfits;
import fr.drvm.cityalive.outfit.Outfits;
import fr.drvm.cityalive.path.PathRecorder;
import fr.drvm.cityalive.rumor.Gossip;
import fr.drvm.cityalive.rumor.Rumor;
import fr.drvm.cityalive.rumor.RumorBook;
import fr.drvm.cityalive.rumor.RumorDesk;
import fr.drvm.cityalive.shop.ItemNames;
import fr.drvm.cityalive.shop.ShopWatcher;
import fr.drvm.cityalive.skin.Wardrobe;
import fr.drvm.cityalive.storage.Vault;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/** Des passants qui se promènent en ville et colportent des rumeurs. */
public final class CityAlive extends JavaPlugin {

    private static final int MINUTE = 1200;

    private Settings settings;
    private Messages messages;
    private ItemNames itemNames;
    private Vault vault;
    private CityPlan plan;
    private Census census;
    private Gossip gossip;
    private RumorDesk rumors;
    private Wardrobe wardrobe;
    private Roleplay roleplay;
    private Crowd crowd;
    private PathRecorder recorder;
    private ShopWatcher shops;
    private RumorDialogs dialogs;
    private boolean outfitsUsed;
    /** Le plugin où sont lues les boutiques, ou null si elles ne sont pas suivies. */
    private @Nullable String shopSource;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RandomGenerator random = new Random();
        readConfig();
        vault = new Vault(getDataPath(), getComponentLogger());
        plan = new CityPlan(vault);
        census = new Census(vault);
        try {
            plan.load(yaml("zones.yml"));
            census.load(yaml("npcs.yml"));
        } catch (IOException | InvalidConfigurationException e) {
            // Continuer effacerait au premier enregistrement ce que le staff a préparé.
            throw new IllegalStateException("Fichier illisible, à corriger avant de relancer : " + e.getMessage(), e);
        }
        RumorBook book = new RumorBook();
        rumors = new RumorDesk(book, vault, settings, messages, random);
        gossip = new Gossip(book, messages, random);
        wardrobe = new Wardrobe(this, census, random, npc -> crowd.refresh(npc));
        roleplay = new Roleplay(this, () -> settings.npcs().shownByDefault());
        crowd = new Crowd(this, settings, plan, census, gossip, roleplay, wardrobe::of, random);
        recorder = new PathRecorder(this, plan::network, (world, points) -> {
            plan.changePaths(world, network -> network.add(points));
            crowd.restart();
        });
        shops = new ShopWatcher(this, vault, rumors::announce, rumors::forgetShops);
        dialogs = new RumorDialogs(this);
        getServer().getPluginManager().registerEvents(new CityListener(this), this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();
            new CityCommand(this).register(commands,
                    List.of(new RumorCommand(this).register(commands), new RoleplayCommand(this).register(commands)));
        });
        Bukkit.getScheduler().runTaskTimer(this, rumors::tidy, MINUTE, MINUTE);
        // Les mondes et les autres plugins sont prêts au premier tick.
        Bukkit.getScheduler().runTask(this, this::connect);
    }

    @Override
    public void onDisable() {
        if (recorder != null) {
            recorder.stopAll();
        }
        if (shops != null) {
            shops.stop();
        }
        if (crowd != null) {
            crowd.stop();
        }
        if (vault != null) {
            vault.close();
        }
    }

    /** Relit tous les fichiers écrits par le staff. En cas d'erreur, rien ne change. */
    public void reload() throws IOException, InvalidConfigurationException {
        yaml("config.yml");
        YamlConfiguration city = yaml("zones.yml");
        YamlConfiguration npcs = yaml("npcs.yml");
        yaml("messages.yml");
        plan.load(city);
        census.load(npcs);
        reloadConfig();
        readConfig();
        rumors.configure(settings, messages);
        crowd.configure(settings);
        wardrobe.reread();
        connect();
        Bukkit.getOnlinePlayers().forEach(Player::updateCommands);
    }

    private YamlConfiguration yaml(String name) throws IOException, InvalidConfigurationException {
        YamlConfiguration file = new YamlConfiguration();
        File path = getDataPath().resolve(name).toFile();
        if (path.exists()) {
            try {
                file.load(path);
            } catch (InvalidConfigurationException e) {
                throw new InvalidConfigurationException(name + " : " + e.getMessage(), e);
            }
        }
        return file;
    }

    private void readConfig() {
        settings = Settings.load(getConfig(), warning -> getComponentLogger().warn("{}", warning));
        messages = Messages.load(this, settings.language());
    }

    /** Se branche sur les autres plugins, puis fait sortir les passants. */
    private void connect() {
        Outfits outfits = outfits();
        gossip.configure(messages, outfits);
        outfitsUsed = outfits != Outfits.NONE;
        wardrobe.dress(census.all(), settings.skinPool());
        crowd.restart();
        ItemNames names = new ItemNames(getDataPath().resolve("lang"),
                settings.language().equals("fr") ? "fr_fr" : "en_us", getComponentLogger());
        itemNames = names;
        shops.stop();
        shopSource = null;
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            names.load();
            if (isEnabled()) {
                Bukkit.getScheduler().runTask(this, () -> followShops(names));
            }
        });
    }

    /** Les noms d'objets sont prêts : on peut parler des boutiques. */
    private void followShops(ItemNames names) {
        if (names != itemNames) {
            return; // Un rechargement est passé entre-temps.
        }
        shopSource = shops.start(settings, names);
        getComponentLogger().info(describeLinks());
    }

    /** Les plugins facultatifs trouvés, et ceux dont les passants se servent. */
    public Component describeLinks() {
        Settings.Integrations wanted = settings.integrations();
        return messages.get("stats.links",
                tag("skins", Link.of(Wardrobe.SKINS_RESTORER, true, wardrobe.isConnected())),
                tag("outfits", Link.of(ArmorPlusOutfits.PLUGIN, wanted.armorPlus(), outfitsUsed)),
                tag("unifier", Link.of(ShopWatcher.UNIFIER, wanted.shopkeeperUnifier() && settings.shops().enabled(),
                        ShopWatcher.UNIFIER.equals(shopSource))),
                shopSource == null ? TagResolver.resolver("shops", Tag.selfClosingInserting(messages.get("stats.no-shops")))
                        : Messages.tag("shops", shopSource));
    }

    private TagResolver tag(String name, Link link) {
        return TagResolver.resolver(name, Tag.selfClosingInserting(messages.get(link.key())));
    }

    private Outfits outfits() {
        Plugin armorPlus = getServer().getPluginManager().getPlugin(ArmorPlusOutfits.PLUGIN);
        if (!settings.integrations().armorPlus() || armorPlus == null || !armorPlus.isEnabled()) {
            return Outfits.NONE;
        }
        try {
            return new ArmorPlusOutfits(armorPlus);
        } catch (LinkageError e) {
            getComponentLogger().warn("Cette version d'Armor+ n'est pas reconnue : les passants ne parleront pas des tenues.", e);
            return Outfits.NONE;
        }
    }

    /** Répond à la personne qui vient de confier une rumeur. */
    public void answer(CommandSender author, RumorDesk.Outcome outcome) {
        messages.send(author, outcome.key(), Messages.tag("max", settings.rumors().maxLength()),
                Messages.tag("price", settings.players().price()),
                Messages.tag("currency", itemNames.name(new ItemStack(settings.players().currency()))));
    }

    /** D'où vient une rumeur : à ne montrer qu'avec la permission {@link RumorDesk#SEE_AUTHOR}. */
    public Component origin(Rumor rumor) {
        return messages.get("origin." + rumor.source().key(),
                Messages.tag("author", rumor.authorName() == null ? "?" : rumor.authorName()));
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public ItemNames itemNames() {
        return itemNames;
    }

    public CityPlan plan() {
        return plan;
    }

    public Census census() {
        return census;
    }

    public RumorDesk rumors() {
        return rumors;
    }

    public Wardrobe wardrobe() {
        return wardrobe;
    }

    public Roleplay roleplay() {
        return roleplay;
    }

    public Crowd crowd() {
        return crowd;
    }

    public PathRecorder recorder() {
        return recorder;
    }

    public RumorDialogs dialogs() {
        return dialogs;
    }
}
