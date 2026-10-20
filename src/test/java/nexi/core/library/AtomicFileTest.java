package nexi.core.library;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AtomicFileTest {
    @TempDir Path directory;

    @Test
    void createsParentDirectoryAndReplacesEntireUtf8Document() throws IOException {
        Path file = this.directory.resolve("bookmarks/shared.json");
        AtomicFile.write(file, "{\"name\":\"żółw\",\"favorites\":[1,2,3]}");
        assertTrue(Files.readString(file).contains("żółw"));
        AtomicFile.write(file, "{}");
        assertEquals("{}", Files.readString(file));
        try (var children = Files.list(file.getParent())) {
            assertEquals(1, children.count());
        }
    }

    @Test
    void failedReplacementPreservesDestinationAndCleansItsTemporaryFile() throws IOException {
        Path target = Files.createDirectory(this.directory.resolve("shared.json"));
        Path previous = target.resolve("previous-data");
        Files.writeString(previous, "keep");
        assertThrows(IOException.class, () -> AtomicFile.write(target, "replacement"));
        assertEquals("keep", Files.readString(previous));
        try (var children = Files.list(this.directory)) {
            assertEquals(1, children.count());
        }
    }

    @Test
    void invalidParentCannotModifyExistingData() throws IOException {
        Path parent = this.directory.resolve("existing-file");
        Files.writeString(parent, "keep");
        assertThrows(IOException.class, () -> AtomicFile.write(parent.resolve("shared.json"), "replacement"));
        assertEquals("keep", Files.readString(parent));
    }
}
