package fr.drvm.cityalive.rumor;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.random.RandomGenerator;

import fr.drvm.cityalive.config.Messages;
import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.shop.ShopNews;
import fr.drvm.cityalive.shop.ShopView;
import fr.drvm.cityalive.storage.Vault;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Reçoit les rumeurs, les fait valider s'il le faut, et les lâche en ville un peu plus tard. */
public final class RumorDesk {

    public static final String CREATE = "cityalive.rumor.create";
    public static final String STAFF = "cityalive.rumor.staff";
    public static final String BYPASS = "cityalive.rumor.bypass";
    public static final String SEE_AUTHOR = "cityalive.rumor.see-author";
    private static final String APPROVE = "cityalive.rumor.approve.";
    private static final String FILE = "rumors.json";

    /** Ce que devient une proposition ; chaque cas a son texte dans messages.yml. */
    public enum Outcome {
        CIRCULATING("rumor.accepted"),
        WAITING("rumor.waiting"),
        DISABLED("rumor.disabled"),
        EMPTY("rumor.empty"),
        TOO_LONG("rumor.too-long"),
        FORBIDDEN_WORD("rumor.forbidden-word"),
        DAILY_LIMIT("rumor.daily-limit"),
        CANNOT_PAY("rumor.cannot-pay");

        private final String key;

        Outcome(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    private final RumorBook book;
    private final Vault vault;
    private final RandomGenerator random;
    private Settings settings;
    private Messages messages;

    public RumorDesk(RumorBook book, Vault vault, Settings settings, Messages messages, RandomGenerator random) {
        this.book = book;
        this.vault = vault;
        this.settings = settings;
        this.messages = messages;
        this.random = random;
        RumorBook.Data saved = vault.read(FILE, RumorBook.Data.class);
        if (saved != null) {
            book.load(saved);
        }
    }

    public void configure(Settings settings, Messages messages) {
        this.settings = settings;
        this.messages = messages;
    }

    public RumorBook book() {
        return book;
    }

    /** Vrai si ce joueur peut proposer une rumeur, d'après la configuration et ses permissions. */
    public boolean welcomes(CommandSender author) {
        return settings.players().enabled() && author.hasPermission(CREATE);
    }

    public Outcome proposeAsPlayer(Player author, String written) {
        Settings.Players rules = settings.players();
        String text = Wording.clean(written);
        long now = System.currentTimeMillis();
        Outcome problem = !welcomes(author) ? Outcome.DISABLED : check(text);
        if (problem == null && Wording.contains(text, settings.rumors().forbiddenWords())) {
            problem = Outcome.FORBIDDEN_WORD;
        }
        if (problem == null && rules.maxPerDay() > 0 && book.submittedToday(author.getUniqueId(), now) >= rules.maxPerDay()) {
            problem = Outcome.DAILY_LIMIT;
        }
        if (problem != null) {
            return problem;
        }
        Rumor.Payment payment = null;
        if (rules.price() > 0) {
            ItemStack coin = new ItemStack(rules.currency());
            if (!author.getInventory().containsAtLeast(coin, rules.price())) {
                return Outcome.CANNOT_PAY;
            }
            payment = new Rumor.Payment(rules.currency().name(), rules.price());
            take(author, coin, rules.price());
        }
        return submit(Rumor.from(RumorSource.PLAYERS, text, author.getUniqueId(), author.getName(), now, payment),
                author.hasPermission(BYPASS));
    }

    public Outcome proposeAsStaff(CommandSender author, String written) {
        String text = Wording.clean(written);
        Outcome problem = settings.rumors().fromStaff() ? check(text) : Outcome.DISABLED;
        if (problem != null) {
            return problem;
        }
        UUID id = author instanceof Player player ? player.getUniqueId() : null;
        return submit(Rumor.from(RumorSource.STAFF, text, id, author.getName(), System.currentTimeMillis(), null),
                id == null || author.hasPermission(BYPASS));
    }

    /** Une nouvelle des boutiques devient une rumeur comme les autres. */
    public void announce(ShopNews news) {
        ShopView shop = news.shop();
        String owner = Objects.requireNonNullElse(shop.owner(), "");
        String name = !shop.name().isEmpty() ? shop.name() : owner;
        String key = "shops." + (name.isEmpty() ? "unnamed." : "") + news.kind().key();
        ShopView.Trade trade = Objects.requireNonNull(news.trade());
        String text = messages.oneOf(random, key,
                Messages.tag("shop", name), Messages.tag("item", trade.item()), Messages.tag("amount", trade.amount()),
                Messages.tag("price", trade.price()), Messages.tag("currency", trade.currency()));
        if (!text.isEmpty()) {
            submit(Rumor.fromShop(Wording.clean(text), shop.id(), System.currentTimeMillis()), false);
        }
    }

    /** Une boutique a disparu : on n'en parle plus. */
    public void forgetShops(List<UUID> gone) {
        if (book.removeIf(rumor -> rumor.shop() != null && gone.contains(rumor.shop()))) {
            save();
        }
    }

    private @Nullable Outcome check(String text) {
        return text.isEmpty() ? Outcome.EMPTY : text.length() > settings.rumors().maxLength() ? Outcome.TOO_LONG : null;
    }

    private Outcome submit(Rumor rumor, boolean trusted) {
        book.add(rumor);
        if (trusted || !settings.approval().requiredFor(rumor.source())) {
            release(rumor, rumor.text());
            save();
            return Outcome.CIRCULATING;
        }
        save();
        if (settings.approval().alert()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (mayReview(player, rumor)) {
                    messages.send(player, "review.alert");
                }
            }
        }
        return Outcome.WAITING;
    }

    /** Un délai au hasard sépare l'accord de la rumeur : personne ne devine qui l'a lancée. */
    private @Nullable Rumor release(Rumor rumor, String text) {
        long wait = (long) (settings.rumors().delayMinutes().pick(random) * Duration.ofMinutes(1).toMillis());
        long lifetime = (long) (settings.rumors().lifetimeDays() * Duration.ofDays(1).toMillis());
        return book.accept(rumor.id(), text, System.currentTimeMillis() + wait, lifetime);
    }

    /** Nul ne valide sa propre rumeur, sauf avec la permission de s'en passer. */
    public boolean mayReview(CommandSender reviewer, Rumor rumor) {
        boolean own = reviewer instanceof Player player && player.getUniqueId().equals(rumor.author());
        return reviewer.hasPermission(APPROVE + rumor.source().key()) && (!own || reviewer.hasPermission(BYPASS));
    }

    public static boolean isReviewer(CommandSender sender) {
        for (RumorSource source : RumorSource.values()) {
            if (sender.hasPermission(APPROVE + source.key())) {
                return true;
            }
        }
        return false;
    }

    public List<Rumor> waitingFor(CommandSender reviewer) {
        return book.waiting().stream().filter(rumor -> mayReview(reviewer, rumor)).toList();
    }

    /** @return faux si elle n'attendait plus, ou si le texte corrigé ne convient pas */
    public boolean accept(CommandSender reviewer, Rumor rumor, String corrected) {
        String text = Wording.clean(corrected);
        if (!mayReview(reviewer, rumor) || check(text) != null || release(rumor, text) == null) {
            return false;
        }
        save();
        return true;
    }

    public boolean reject(CommandSender reviewer, Rumor rumor, String reason) {
        if (!mayReview(reviewer, rumor) || book.reject(rumor.id(), Wording.clean(reason)) == null) {
            return false;
        }
        deliverTo(rumor.author());
        save();
        return true;
    }

    public boolean remove(Rumor rumor) {
        boolean removed = book.removeIf(other -> other.id().equals(rumor.id()));
        if (removed) {
            save();
        }
        return removed;
    }

    /** Chaque minute : oublie les vieilles rumeurs, et rend leur mise à ceux que personne n'a lus. */
    public void tidy() {
        long longestWait = (long) (settings.approval().expireDays() * Duration.ofDays(1).toMillis());
        if (book.expire(System.currentTimeMillis(), longestWait, "")) {
            Bukkit.getOnlinePlayers().forEach(player -> deliverTo(player.getUniqueId()));
            save();
        }
    }

    /** À la connexion : ses lettres, et ce qui attend son avis. */
    public void welcome(Player player) {
        if (deliverTo(player.getUniqueId())) {
            save();
        }
        int waiting = settings.approval().alert() && isReviewer(player) ? waitingFor(player).size() : 0;
        if (waiting > 0) {
            messages.send(player, "review.waiting", Messages.tag("count", waiting));
        }
    }

    private boolean deliverTo(@Nullable UUID id) {
        Player player = id == null ? null : Bukkit.getPlayer(id);
        if (player == null) {
            return false;
        }
        List<RumorBook.Letter> letters = book.collectLetters(player.getUniqueId());
        for (RumorBook.Letter letter : letters) {
            messages.send(player, letter.reason().isEmpty() ? "letter.refused" : "letter.refused-because",
                    Messages.tag("rumor", letter.rumor()), Messages.tag("reason", letter.reason()));
            if (letter.refund() != null) {
                refund(player, letter.refund());
            }
        }
        return !letters.isEmpty();
    }

    private void refund(Player player, Rumor.Payment payment) {
        Material currency = Material.matchMaterial(payment.currency());
        if (currency == null) {
            return;
        }
        for (int left = payment.amount(); left > 0; left -= currency.getMaxStackSize()) {
            ItemStack coins = new ItemStack(currency, Math.min(left, currency.getMaxStackSize()));
            player.getInventory().addItem(coins).values()
                    .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        }
        messages.send(player, "letter.refund");
    }

    private static void take(Player player, ItemStack coin, int amount) {
        for (int left = amount; left > 0; left -= coin.getMaxStackSize()) {
            player.getInventory().removeItem(coin.asQuantity(Math.min(left, coin.getMaxStackSize())));
        }
    }

    private void save() {
        vault.write(FILE, book.data());
    }
}
