package nexi.core.search;

import java.util.ArrayDeque;

/** Reject constructs which can do unbounded zero-width work without touching the budgeted input. */
final class RegexLimits {
    private RegexLimits() {}

    private static final class Group {
        private int width;
        private int alternativeWidth = 1;
        private boolean alternatives;
        private boolean quantified;
        private int atomWidth = -1;
        private boolean atomQuantified;

        private void atom(int width, boolean quantified) {
            this.width += width;
            this.atomWidth = width;
            this.atomQuantified = quantified;
            this.quantified |= quantified;
        }

        private int minimum() { return this.alternatives ? Math.min(this.width, this.alternativeWidth) : this.width; }
    }

    static boolean accepts(String pattern) {
        var groups = new ArrayDeque<Group>();
        groups.push(new Group());
        for (int cursor = 0; cursor < pattern.length(); cursor++) {
            char character = pattern.charAt(cursor);
            Group group = groups.peek();
            if (character == '\\') {
                if (++cursor >= pattern.length()) break; // Native syntax validation reports a trailing escape.
                char escape = pattern.charAt(cursor);
                if (Character.isDigit(escape) || escape == 'k' || escape == 'Q' || escape == 'E') return false;
                group.atom("bBAGZz".indexOf(escape) >= 0 ? 0 : 1, false);
            } else if (character == '[') {
                int depth = 1;
                while (++cursor < pattern.length() && depth > 0) {
                    char part = pattern.charAt(cursor);
                    if (part == '\\') cursor++;
                    else if (part == '[') depth++;
                    else if (part == ']') depth--;
                }
                cursor--;
                group.atom(1, false);
            } else if (character == '(') {
                if (groups.size() >= 16) return false;
                if (cursor + 1 < pattern.length() && pattern.charAt(cursor + 1) == '?') {
                    if (cursor + 2 >= pattern.length() || pattern.charAt(cursor + 2) != ':') return false;
                    cursor += 2;
                }
                groups.push(new Group());
            } else if (character == ')') {
                if (groups.size() == 1) continue; // Let Pattern report unmatched delimiters.
                Group child = groups.pop();
                if (child.alternatives && child.minimum() == 0) return false;
                groups.peek().atom(Math.min(1, child.minimum()), child.quantified);
            } else if (character == '|') {
                group.alternativeWidth = Math.min(group.alternativeWidth, group.width);
                group.alternatives = true;
                group.width = 0;
                group.atomWidth = -1;
                group.atomQuantified = false;
            } else if (character == '*' || character == '+' || character == '?' || character == '{'
                    && cursor + 1 < pattern.length() && Character.isDigit(pattern.charAt(cursor + 1))) {
                if (group.atomWidth < 0) continue;
                // Character-access budgets cannot interrupt repeated empty groups/anchors. Nested
                // quantifiers and large counted loops are refused before Java's engine sees them.
                if (group.atomWidth == 0 || group.atomQuantified) return false;
                boolean optional = character == '*' || character == '?';
                if (character == '{') {
                    int end = pattern.indexOf('}', cursor + 1);
                    if (end < 0) continue;
                    long count = 0;
                    boolean first = true;
                    for (int index = cursor + 1; index < end; index++) {
                        char digit = pattern.charAt(index);
                        if (digit == ',') { if (first) optional = count == 0; first = false; count = 0; }
                        else if (Character.isDigit(digit)) {
                            count = count * 10 + (digit - '0');
                            if (count > 256) return false;
                        }
                    }
                    if (first) optional = count == 0;
                    cursor = end;
                }
                group.quantified = true;
                group.atomQuantified = true;
                if (optional) { group.width -= group.atomWidth; group.atomWidth = 0; }
                if (cursor + 1 < pattern.length() && (pattern.charAt(cursor + 1) == '?'
                        || pattern.charAt(cursor + 1) == '+')) cursor++;
            } else group.atom(character == '^' || character == '$' ? 0 : 1, false);
        }
        return true;
    }
}
