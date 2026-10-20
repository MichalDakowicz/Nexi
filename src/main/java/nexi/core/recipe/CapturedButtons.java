package nexi.core.recipe;

import java.util.HashSet;
import java.util.Set;

/** Press ownership outlives a modal closing, so its final release cannot reach native inventory slots. */
public final class CapturedButtons {
    private final Set<Integer> buttons = new HashSet<>();

    public void press(int button) {
        this.buttons.add(button);
    }

    public boolean release(int button) {
        return this.buttons.remove(button);
    }

    public boolean any() {
        return !this.buttons.isEmpty();
    }

    public boolean contains(int button) {
        return this.buttons.contains(button);
    }

    public void clear() {
        this.buttons.clear();
    }
}
