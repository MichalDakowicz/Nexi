package nexi.core.search;

import java.util.regex.Pattern;

/** Deterministic character-access limits, shared across a whole catalog scan and each individual field. */
final class BoundedRegex {
    static final int MAX_PATTERN = 128;
    static final int MAX_TEXT = 1024;
    static final int FIELD_STEPS = 16_384;
    static final int SCAN_STEPS = 4_000_000;

    private BoundedRegex() {}

    static final class Limit extends RuntimeException {
        private Limit() { super(null, null, false, false); }
    }

    static final class Budget {
        private int remaining;
        Budget(int steps) { this.remaining = steps; }
        void take(int steps) {
            if (steps > this.remaining) throw new Limit();
            this.remaining -= steps;
        }
    }

    static boolean find(Pattern pattern, String text, Budget scan) {
        if (text.length() > MAX_TEXT) throw new Limit();
        return pattern.matcher(new Text(text, 0, text.length(), scan, new Budget(FIELD_STEPS))).find();
    }

    private record Text(String text, int start, int end, Budget scan, Budget field) implements CharSequence {
        private void charge(int amount) { this.scan.take(amount); this.field.take(amount); }
        @Override public int length() { this.charge(1); return this.end - this.start; }
        @Override public char charAt(int index) {
            if (index < 0 || index >= this.end - this.start) throw new IndexOutOfBoundsException(index);
            this.charge(1);
            return this.text.charAt(this.start + index);
        }
        @Override public CharSequence subSequence(int from, int to) {
            if (from < 0 || to < from || to > this.end - this.start) throw new IndexOutOfBoundsException();
            this.charge(1);
            return new Text(this.text, this.start + from, this.start + to, this.scan, this.field);
        }
        @Override public String toString() {
            this.charge(this.end - this.start);
            return this.text.substring(this.start, this.end);
        }
    }
}
