package fr.drvm.cityalive.rumor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class RumorBookTest {

    private static final long DAY = 86_400_000;
    private static final UUID PLAYER = new UUID(0, 7);

    private final RumorBook book = new RumorBook();
    private final Random random = new Random(3);

    private static Rumor rumor(String text) {
        return new Rumor(UUID.randomUUID(), text, RumorSource.PLAYERS, null, PLAYER, "Joueur", 1000, true, 0, 0,
                new Rumor.Payment("EMERALD", 5));
    }

    private Rumor running(String text) {
        Rumor rumor = rumor(text);
        book.add(rumor);
        return book.accept(rumor.id(), text, 2000, DAY);
    }

    @Test
    void aRumorWaitsThenRunsThenEnds() {
        Rumor rumor = rumor("Un trésor dort sous le temple");
        book.add(rumor);
        assertNull(book.pick(PLAYER, 5000, random));
        assertNotNull(book.accept(rumor.id(), rumor.text(), 2000, DAY));
        assertNull(book.accept(rumor.id(), rumor.text(), 2000, DAY), "déjà acceptée");
        assertNull(book.pick(PLAYER, 1500, random), "pas encore partie");
        assertNotNull(book.pick(PLAYER, 5000, random));
        assertNull(book.pick(PLAYER, 3 * DAY, random));
    }

    @Test
    void neverTheSameRumorTwiceInARow() {
        running("Une");
        running("Deux");
        Rumor last = null;
        for (int i = 0; i < 20; i++) {
            Rumor next = book.pick(PLAYER, 5000, random);
            assertNotNull(next);
            assertNotEquals(last, next);
            book.heard(PLAYER, next);
            last = next;
        }
    }

    @Test
    void aRefusedPlayerIsToldAndPaidBack() {
        Rumor rumor = rumor("N'importe quoi");
        book.add(rumor);
        assertEquals(1, book.submittedToday(PLAYER, 2000));
        assertNotNull(book.reject(rumor.id(), "Hors sujet"));
        assertEquals(0, book.submittedToday(PLAYER, 2000));
        List<RumorBook.Letter> letters = book.collectLetters(PLAYER);
        assertEquals(1, letters.size());
        assertEquals("Hors sujet", letters.getFirst().reason());
        assertEquals(new Rumor.Payment("EMERALD", 5), letters.getFirst().refund());
        assertTrue(book.collectLetters(PLAYER).isEmpty());
    }

    @Test
    void theBookSurvivesARestart() {
        Rumor rumor = running("Une");
        RumorBook reopened = new RumorBook();
        reopened.load(book.data());
        assertEquals(rumor, reopened.find(rumor.reference()));
        assertEquals(1, reopened.submittedToday(PLAYER, 2000));
    }

    @Test
    void forbiddenWordsIgnoreAccentsAndCase() {
        assertTrue(Wording.contains("Quel IMBÉCILE !", List.of("imbecile")));
        assertFalse(Wording.contains("Des imbécilités", List.of("imbecile")));
    }

    @Test
    void aTeaserNeverTellsEverything() {
        assertEquals("Un trésor dort", Gossip.start("Un trésor dort sous le vieux temple"));
        assertEquals("Zoé", Gossip.start("Zoé, vraiment ?"));
    }
}
