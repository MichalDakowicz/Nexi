package nexi.core.search;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** EMI field/boolean/phrase/regex syntax over detached documents, with bounded regex work and diagnostics. */
public final class SearchQuery implements Predicate<SearchDocument> {
    public static final int MAX_QUERY = 256;

    public record Options(boolean mod, boolean tags, boolean tooltip) {
        public static final Options DEFAULT = new Options(false, false, false);
    }

    public enum Issue {
        NONE(false), INCOMPLETE_QUOTE(false), EMPTY_TERM(false), EMPTY_BRANCH(false),
        INCOMPLETE_REGEX(true), INVALID_REGEX(true), REGEX_LIMIT(true), QUERY_TOO_LONG(true);
        private final boolean fatal;
        Issue(boolean fatal) { this.fatal = fatal; }
        public boolean fatal() { return this.fatal; }
        public String translationKey() { return "search.nexi." + this.name().toLowerCase(java.util.Locale.ROOT); }
    }

    public enum Color {
        NAME(0xFFFFFF), MOD(0x55AAFF), TAG(0x55FF55), TOOLTIP(0xFFFF55),
        REGEX(0xFF77FF), OPERATOR(0xAAAAAA), ERROR(0xFF5555);
        private final int rgb;
        Color(int rgb) { this.rgb = rgb; }
        public int rgb() { return this.rgb; }
    }

    public record Span(int start, int end, Color color) {}
    public record Result<T>(List<T> items, Issue issue) {
        public Result { items = List.copyOf(items); }
    }
    private enum Field { NAME, MOD, TAG, TOOLTIP }

    private final List<List<Term>> branches;
    private final List<Span> spans;
    private final Options options;
    private final Issue issue;

    private SearchQuery(List<List<Term>> branches, List<Span> spans, Options options, Issue issue) {
        this.branches = branches.stream().map(List::copyOf).toList();
        this.spans = List.copyOf(spans);
        this.options = options;
        this.issue = issue;
    }

    public static SearchQuery compile(String input) { return compile(input, Options.DEFAULT); }

    public static SearchQuery compile(String input, Options options) {
        List<List<Term>> branches = new ArrayList<>();
        List<Term> terms = new ArrayList<>();
        List<Span> spans = new ArrayList<>();
        Issue issue = input.length() > MAX_QUERY ? Issue.QUERY_TOO_LONG : Issue.NONE;
        if (issue.fatal()) return new SearchQuery(branches, List.of(new Span(0, input.length(), Color.ERROR)), options, issue);
        int cursor = 0;
        boolean afterOr = false;
        while (cursor < input.length()) {
            char next = input.charAt(cursor);
            if (Character.isWhitespace(next)) { cursor++; continue; }
            if (next == '|' || next == '&') {
                spans.add(new Span(cursor, cursor + 1, Color.OPERATOR));
                if (next == '|') {
                    if (!terms.isEmpty()) { branches.add(terms); terms = new ArrayList<>(); }
                    else issue = prefer(issue, Issue.EMPTY_BRANCH);
                    afterOr = true;
                }
                cursor++;
                continue;
            }
            int start = cursor;
            boolean negated = next == '-';
            if (negated) cursor++;
            Field field = Field.NAME;
            if (cursor < input.length()) {
                field = switch (input.charAt(cursor)) {
                    case '@' -> Field.MOD;
                    case '#' -> Field.TAG;
                    case '$' -> Field.TOOLTIP;
                    default -> Field.NAME;
                };
                if (field != Field.NAME) cursor++;
            }
            Color color = Color.valueOf(field.name());
            StringBuilder value = new StringBuilder();
            Pattern regex = null;
            boolean isRegex = cursor < input.length() && input.charAt(cursor) == '/';
            if (isRegex) {
                color = Color.REGEX;
                cursor++;
                boolean closed = false;
                while (cursor < input.length()) {
                    char character = input.charAt(cursor++);
                    if (character == '\\' && cursor < input.length()) {
                        char escaped = input.charAt(cursor++);
                        if (escaped == '/') value.append('/');
                        else value.append('\\').append(escaped);
                    } else if (character == '/') { closed = true; break; }
                    else value.append(character);
                }
                Issue failure = !closed ? Issue.INCOMPLETE_REGEX
                        : value.length() > BoundedRegex.MAX_PATTERN || !RegexLimits.accepts(value.toString())
                                ? Issue.REGEX_LIMIT : Issue.NONE;
                if (closed && cursor < input.length() && !delimiter(input.charAt(cursor))) {
                    while (cursor < input.length() && !delimiter(input.charAt(cursor))) cursor++;
                    failure = Issue.INVALID_REGEX;
                }
                if (failure == Issue.NONE) {
                    try { regex = Pattern.compile(value.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE); }
                    catch (PatternSyntaxException exception) { failure = Issue.INVALID_REGEX; }
                    catch (StackOverflowError error) { failure = Issue.REGEX_LIMIT; }
                }
                if (failure != Issue.NONE) { issue = prefer(issue, failure); color = Color.ERROR; }
            } else {
                boolean quoted = false;
                while (cursor < input.length()) {
                    char character = input.charAt(cursor);
                    if (character == '"') { quoted = !quoted; cursor++; }
                    else if (character == '\\' && cursor + 1 < input.length()
                            && (input.charAt(cursor + 1) == '"' || input.charAt(cursor + 1) == '\\'
                            || !quoted && delimiter(input.charAt(cursor + 1)))) {
                        value.append(input.charAt(cursor + 1));
                        cursor += 2;
                    } else if (!quoted && delimiter(character)) break;
                    else { value.append(character); cursor++; }
                }
                if (quoted) issue = prefer(issue, Issue.INCOMPLETE_QUOTE);
            }
            spans.add(new Span(start, cursor, color));
            if (negated) spans.add(new Span(start, start + 1, Color.OPERATOR));
            if (isRegex && regex != null || !isRegex && !value.isEmpty()) {
                terms.add(new Term(field, SearchDocument.normalize(value.toString()), regex, negated));
                afterOr = false;
            } else if (!isRegex) issue = prefer(issue, Issue.EMPTY_TERM);
        }
        if (!terms.isEmpty()) branches.add(terms);
        if (afterOr) issue = prefer(issue, Issue.EMPTY_BRANCH);
        return new SearchQuery(branches, spans, options, issue);
    }

    private static boolean delimiter(char character) {
        return Character.isWhitespace(character) || character == '|' || character == '&';
    }

    private static Issue prefer(Issue current, Issue next) {
        return current.fatal() || next == Issue.NONE ? current : next;
    }

    public Issue issue() { return this.issue; }
    public boolean hasTerms() { return !this.branches.isEmpty(); }
    public List<Span> spans() { return this.spans; }
    public Color colorAt(int index) {
        Color color = Color.NAME;
        for (Span span : this.spans) if (index >= span.start() && index < span.end()) color = span.color();
        return color;
    }

    @Override public boolean test(SearchDocument document) {
        try { return !this.issue.fatal() && this.matches(document, new BoundedRegex.Budget(65_536)); }
        catch (BoundedRegex.Limit | StackOverflowError failure) { return false; }
    }

    public <T> Result<T> scan(List<T> values, Function<T, SearchDocument> document) {
        if (this.issue.fatal()) return new Result<>(List.of(), this.issue);
        var matches = new ArrayList<T>();
        var budget = new BoundedRegex.Budget(BoundedRegex.SCAN_STEPS);
        try {
            for (T value : values) if (this.matches(document.apply(value), budget)) matches.add(value);
            return new Result<>(matches, this.issue);
        } catch (BoundedRegex.Limit | StackOverflowError failure) {
            // Partial results would depend on catalog order. Reject the whole scan and explain the limit.
            return new Result<>(List.of(), Issue.REGEX_LIMIT);
        }
    }

    java.util.BitSet candidates(SearchIndex<?> index) {
        // Preserve whole-scan regex work charging. Literal pruning must never turn a work-limit error
        // into a successful scan whose result depends on a prefilter implementation.
        if (this.branches.isEmpty() || this.branches.stream().flatMap(List::stream).anyMatch(term -> term.regex() != null)) return index.all();
        java.util.BitSet result = new java.util.BitSet();
        for (var branch : this.branches) {
            var branchCandidates = index.all();
            for (var term : branch) if (!term.negated() && term.value().length() >= 3) branchCandidates.and(index.containing(term.value()));
            result.or(branchCandidates);
        }
        return result;
    }

    private boolean matches(SearchDocument document, BoundedRegex.Budget budget) {
        if (this.branches.isEmpty()) return true;
        for (List<Term> branch : this.branches) {
            boolean matches = true;
            for (Term term : branch) {
                if (term.matches(document, this.options, budget) == term.negated()) { matches = false; break; }
            }
            if (matches) return true;
        }
        return false;
    }

    private record Term(Field field, String value, Pattern regex, boolean negated) {
        private boolean text(String text, BoundedRegex.Budget budget) {
            return this.regex == null ? text.contains(this.value) : BoundedRegex.find(this.regex, text, budget);
        }
        private boolean any(List<String> lines, BoundedRegex.Budget budget) {
            for (String line : lines) if (this.text(line, budget)) return true;
            return false;
        }
        boolean matches(SearchDocument document, Options options, BoundedRegex.Budget budget) {
            return switch (this.field) {
                case NAME -> this.text(document.name(), budget) || this.text(document.id(), budget)
                        || this.any(document.aliases(), budget)
                        || options.mod() && (this.text(document.namespace(), budget) || this.text(document.modName(), budget))
                        || options.tags() && this.any(document.tags(), budget)
                        || options.tooltip() && this.any(document.tooltip(), budget);
                case MOD -> this.text(document.namespace(), budget) || this.text(document.modName(), budget);
                case TAG -> this.any(document.tags(), budget);
                case TOOLTIP -> this.any(document.tooltip(), budget);
            };
        }
    }
}

