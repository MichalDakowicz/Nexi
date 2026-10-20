package nexi.core.recipe;

/** All checks are repeated by the server. Client configuration is never an authorization token. */
public final class CheatAction {
    private CheatAction() {}
    public enum Mode { DISABLED, CREATIVE_ONLY, ENABLED }
    public enum Destination { CURSOR, INVENTORY, DELETE_CURSOR }
    public static boolean allowed(Mode mode, boolean creative, boolean operator) {
        return mode != Mode.DISABLED && (creative || mode == Mode.ENABLED && operator);
    }
    public static boolean validAmount(int amount, int stackLimit) { return stackLimit > 0 && amount >= 1 && amount <= Math.min(999, stackLimit); }
}
