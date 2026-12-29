package fr.drvm.cityalive.outfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ArmorPlusOutfitsTest {

    @Test
    void theAuthorOfACreationIsNeverNamed() {
        assertEquals("cape de nuit", ArmorPlusOutfits.creationName("cape_de_nuit.1a2b3c4d"));
        assertEquals("toge", ArmorPlusOutfits.creationName("toge"));
        assertNull(ArmorPlusOutfits.creationName("_.1a2b3c4d"));
    }
}
