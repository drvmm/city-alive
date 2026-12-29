package fr.drvm.cityalive.rumor;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

import org.jspecify.annotations.Nullable;

/** Toutes les rumeurs, de celles qui attendent une validation à celles qui courent. Ne connaît rien de Minecraft. */
public final class RumorBook {

    private static final long DAY = Duration.ofDays(1).toMillis();

    /**
     * Ce qu'un joueur doit apprendre à sa prochaine connexion : sa rumeur est refusée, et il est remboursé.
     *
     * @param reason vide si le staff n'a rien écrit
     */
    public record Letter(UUID player, String rumor, String reason, Rumor.@Nullable Payment refund) {
    }

    /** Copie du livre, pour l'enregistrer. */
    public record Data(List<Rumor> rumors, List<Letter> letters, Map<UUID, List<Long>> submissions) {
    }

    private final List<Rumor> rumors = new ArrayList<>();
    private final List<Letter> letters = new ArrayList<>();
    /** Dates des dernières propositions de chaque joueur. */
    private final Map<UUID, List<Long>> submissions = new HashMap<>();

    /** Ce que chacun a entendu depuis sa connexion, et la dernière rumeur qu'on a commencé à lui raconter. */
    private final Map<UUID, Set<UUID>> heard = new HashMap<>();
    private final Map<UUID, UUID> latest = new HashMap<>();

    public void load(Data data) {
        rumors.addAll(data.rumors());
        letters.addAll(data.letters());
        data.submissions().forEach((player, dates) -> submissions.put(player, new ArrayList<>(dates)));
    }

    public Data data() {
        return new Data(List.copyOf(rumors), List.copyOf(letters), Map.copyOf(submissions));
    }

    /** Ajoute une rumeur qui attend une validation. */
    public void add(Rumor rumor) {
        rumors.add(rumor);
        if (rumor.source() == RumorSource.PLAYERS && rumor.author() != null) {
            submissions.computeIfAbsent(rumor.author(), _ -> new ArrayList<>()).add(rumor.createdAt());
        }
    }

    /** @return la rumeur acceptée, ou null si elle n'attendait plus */
    public @Nullable Rumor accept(UUID id, String text, long starts, long lifetime) {
        Rumor waiting = pending(id);
        if (waiting == null) {
            return null;
        }
        Rumor accepted = waiting.accepted(text, starts, starts + lifetime);
        rumors.set(rumors.indexOf(waiting), accepted);
        return accepted;
    }

    /** Refuse une rumeur, et prépare la lettre de son auteur si c'est un joueur. */
    public @Nullable Rumor reject(UUID id, String reason) {
        Rumor waiting = pending(id);
        if (waiting == null) {
            return null;
        }
        rumors.remove(waiting);
        if (waiting.source() == RumorSource.PLAYERS && waiting.author() != null) {
            letters.add(new Letter(waiting.author(), waiting.text(), reason, waiting.payment()));
            // Une proposition refusée ne compte pas dans la limite du jour.
            submissions.getOrDefault(waiting.author(), new ArrayList<>()).remove((Object) waiting.createdAt());
        }
        return waiting;
    }

    private @Nullable Rumor pending(UUID id) {
        Rumor rumor = get(id);
        return rumor != null && rumor.pending() ? rumor : null;
    }

    public @Nullable Rumor get(UUID id) {
        return rumors.stream().filter(rumor -> rumor.id().equals(id)).findFirst().orElse(null);
    }

    /** @param reference le début de l'identifiant, voir {@link Rumor#reference} */
    public @Nullable Rumor find(String reference) {
        return rumors.stream().filter(rumor -> rumor.reference().equals(reference)).findFirst().orElse(null);
    }

    public boolean removeIf(Predicate<Rumor> condition) {
        return rumors.removeIf(condition);
    }

    /**
     * Oublie ce qui est passé de mode, et refuse ce que personne n'a validé à temps.
     *
     * @return vrai si le livre a changé
     */
    public boolean expire(long now, long longestWait, String reason) {
        boolean changed = rumors.removeIf(rumor -> !rumor.pending() && rumor.endsAt() <= now);
        for (Rumor late : waiting().stream().filter(rumor -> now - rumor.createdAt() >= longestWait).toList()) {
            reject(late.id(), reason);
            changed = true;
        }
        submissions.values().forEach(dates -> dates.removeIf(date -> now - date >= DAY));
        submissions.values().removeIf(Collection::isEmpty);
        return changed;
    }

    public List<Rumor> all() {
        return List.copyOf(rumors);
    }

    public List<Rumor> waiting() {
        return rumors.stream().filter(Rumor::pending).toList();
    }

    /** Nombre de rumeurs proposées par ce joueur dans les dernières vingt-quatre heures. */
    public long submittedToday(UUID player, long now) {
        return submissions.getOrDefault(player, List.of()).stream().filter(date -> now - date < DAY).count();
    }

    /** Remet ses lettres à un joueur ; elles sont retirées du livre. */
    public List<Letter> collectLetters(UUID player) {
        List<Letter> received = letters.stream().filter(letter -> letter.player().equals(player)).toList();
        letters.removeAll(received);
        return received;
    }

    /**
     * Une rumeur à raconter à ce joueur, de préférence une qu'il n'a pas entendue, et jamais la même deux fois
     * de suite.
     *
     * @return null s'il n'y a rien à lui apprendre
     */
    public @Nullable Rumor pick(UUID listener, long now, RandomGenerator random) {
        Set<UUID> known = heard.getOrDefault(listener, Set.of());
        UUID last = latest.get(listener);
        List<Rumor> current = rumors.stream()
                .filter(rumor -> rumor.circulates(now) && !rumor.id().equals(last))
                .toList();
        List<Rumor> fresh = current.stream().filter(rumor -> !known.contains(rumor.id())).toList();
        List<Rumor> choices = fresh.isEmpty() ? current : fresh;
        if (choices.isEmpty()) {
            return null;
        }
        Rumor chosen = choices.get(random.nextInt(choices.size()));
        latest.put(listener, chosen.id());
        return chosen;
    }

    public void heard(UUID listener, Rumor rumor) {
        heard.computeIfAbsent(listener, _ -> new HashSet<>()).add(rumor.id());
        latest.put(listener, rumor.id());
    }

    /** À la déconnexion. */
    public void forget(UUID listener) {
        heard.remove(listener);
        latest.remove(listener);
    }
}
