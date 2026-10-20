package nexi.core.library;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiPredicate;

/** Ordered pins and a bounded most-recent-first lookup list, independent of registry objects. */
public final class ItemJournal<T> {
    private final List<T> favorites = new ArrayList<>();
    private final List<T> recent = new ArrayList<>();
    private final BiPredicate<T, T> same;
    private final int favoriteLimit;
    private final int recentLimit;

    public ItemJournal(BiPredicate<T, T> same, int favoriteLimit, int recentLimit) {
        if (favoriteLimit < 1 || recentLimit < 1) {
            throw new IllegalArgumentException("Positive list limits required");
        }
        this.same = same;
        this.favoriteLimit = favoriteLimit;
        this.recentLimit = recentLimit;
    }

    public Toggle toggle(T entry) {
        int index = this.index(this.favorites, entry);
        if (index >= 0) {
            this.favorites.remove(index);
            return Toggle.REMOVED;
        }
        if (this.favorites.size() == this.favoriteLimit) {
            return Toggle.FULL;
        }
        this.favorites.add(entry);
        return Toggle.ADDED;
    }

    public void remember(T entry) {
        int index = this.index(this.recent, entry);
        if (index >= 0) {
            this.recent.remove(index);
        }
        this.recent.addFirst(entry);
        if (this.recent.size() > this.recentLimit) {
            this.recent.removeLast();
        }
    }

    /** Resolve anchors by identity: filtered or unresolved rows must not shift the raw insertion point. */
    public boolean insertBefore(T entry, T before) {
        int existing = this.index(this.favorites, entry);
        if (existing < 0 && this.favorites.size() >= this.favoriteLimit) return false;
        if (existing >= 0 && before != null && this.same.test(entry, before)) return true;
        if (existing >= 0) this.favorites.remove(existing);
        int anchor = before == null ? -1 : this.index(this.favorites, before);
        this.favorites.add(anchor < 0 ? this.favorites.size() : anchor, entry);
        return true;
    }

    public boolean removeFavorite(T entry) {
        int index = this.index(this.favorites, entry);
        if (index < 0) return false;
        this.favorites.remove(index);
        return true;
    }

    public void restore(Collection<T> favorites, Collection<T> recent) {
        this.favorites.clear();
        this.recent.clear();
        this.restoreInto(this.favorites, favorites, this.favoriteLimit);
        this.restoreInto(this.recent, recent, this.recentLimit);
    }

    private void restoreInto(List<T> target, Collection<T> source, int limit) {
        for (T entry : source) {
            if (target.size() == limit) {
                break;
            }
            if (this.index(target, entry) < 0) {
                target.add(entry);
            }
        }
    }

    private int index(List<T> entries, T entry) {
        for (int i = 0; i < entries.size(); i++) {
            if (this.same.test(entries.get(i), entry)) {
                return i;
            }
        }
        return -1;
    }

    public List<T> favorites() { return List.copyOf(this.favorites); }
    public List<T> recent() { return List.copyOf(this.recent); }
    public enum Toggle { ADDED, REMOVED, FULL }
}
