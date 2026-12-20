package com.portfolio.erpqwen.computerpartsshop.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ReadOnlySqlTest {

    @Test
    void ilikeWithoutWildcardsBecomesContains() {
        assertEquals("SELECT * FROM supplier WHERE name ILIKE '%Gryphon%'",
                ReadOnlySql.normalize("SELECT * FROM supplier WHERE name ILIKE 'Gryphon';"));
        assertEquals("SELECT * FROM supplier WHERE name ilike '%gryphon%'",
                ReadOnlySql.normalize("SELECT * FROM supplier WHERE name ilike '%gryphon%'"));
        assertEquals("SELECT * FROM supplier s WHERE s.name ILIKE '%Gryphon%' AND s.country = 'DE'",
                ReadOnlySql.normalize("SELECT * FROM supplier s WHERE s.name = 'Gryphon' AND s.country = 'DE'"));
        assertEquals("SELECT * FROM supplier WHERE name ILIKE 'Gry_hon'",
                ReadOnlySql.normalize("SELECT * FROM supplier WHERE name ILIKE 'Gry_hon'"));
    }

    @Test
    void onlyOneSelect() {
        assertThrows(IllegalArgumentException.class, () -> ReadOnlySql.normalize("DELETE FROM product"));
        assertThrows(IllegalArgumentException.class, () -> ReadOnlySql.normalize("SELECT 1; SELECT 2"));
    }
}
