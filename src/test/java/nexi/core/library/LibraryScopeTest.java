package nexi.core.library;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class LibraryScopeTest {
    @Test
    void normalizedServerNamesAreStableButDifferentServersDoNotShareFiles() {
        assertEquals(LibraryScope.server(" Example.COM:25565 "), LibraryScope.server("example.com:25565"));
        assertNotEquals(LibraryScope.server("example.com:25565"), LibraryScope.server("example.com:25566"));
    }

    @Test
    void worldAndServerNamespacesStaySeparateAndFileNamesCannotEscapeDirectory() {
        String identity = "../../worlds/My World:ą";
        assertNotEquals(LibraryScope.world(identity), LibraryScope.server(identity));
        assertTrue(LibraryScope.world(identity).matches("world-[0-9a-f]{64}"));
        assertFalse(LibraryScope.server(identity).contains("/"));
        assertNotEquals(LibraryScope.world("world-one"), LibraryScope.world("world-two"));
    }

    @Test
    void missingIdentityDoesNotFallBackToAnotherWorldsList() {
        assertThrows(IllegalArgumentException.class, () -> LibraryScope.world(""));
        assertThrows(IllegalArgumentException.class, () -> LibraryScope.server("   "));
    }
}
