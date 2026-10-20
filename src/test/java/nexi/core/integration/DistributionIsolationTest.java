package nexi.core.integration;

import java.io.DataInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Checks emitted bytecode, including lambda descriptors and static initializers, without loading Minecraft. */
class DistributionIsolationTest {
    @Test void commonClassesNeverLinkClientOrOptionalViewerApis() throws Exception {
        Path root = Path.of("build/classes/java/main");
        assertTrue(Files.isDirectory(root), "compileJava must run before distribution checks");
        int checked = 0;
        try (var files = Files.walk(root.resolve("nexi"))) {
            for (var file : files.filter(path -> path.toString().endsWith(".class")).toList()) {
                String name = root.relativize(file).toString().replace('\\', '/');
                if (name.startsWith("nexi/client/") || name.startsWith("nexi/api/client/") || name.startsWith("nexi/mixin/client/")) continue;
                try (var input = new DataInputStream(Files.newInputStream(file))) {
                    assertEquals(0xCAFEBABE, input.readInt()); input.readUnsignedShort(); input.readUnsignedShort();
                    int count = input.readUnsignedShort();
                    for (int index = 1; index < count; index++) {
                        int tag = input.readUnsignedByte();
                        switch (tag) {
                            case 1 -> {
                                String text = input.readUTF();
                                for (String forbidden : new String[]{"net/minecraft/client/", "nexi/client/", "nexi/api/client/", "net/neoforged/neoforge/client/", "mezz/jei/"}) {
                                    assertFalse(text.contains(forbidden), name + " links client-only " + text);
                                }
                            }
                            case 3, 4, 9, 10, 11, 12, 17, 18 -> input.skipNBytes(4);
                            case 5, 6 -> { input.skipNBytes(8); index++; }
                            case 7, 8, 16, 19, 20 -> input.skipNBytes(2);
                            case 15 -> input.skipNBytes(3);
                            default -> fail("Unknown class constant " + tag + " in " + name);
                        }
                    }
                }
                checked++;
            }
        }
        assertTrue(checked >= 40, "Expected common logic/protocol classes to be checked");
    }
}
