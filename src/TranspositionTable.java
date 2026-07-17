import java.util.HashMap;
import java.util.Map;

public final class TranspositionTable {
    public enum Bound {
        EXACT,
        LOWER,
        UPPER
    }

    public record Entry(int score, int depth, Bound bound) {}

    private final Map<Long, Entry> table = new HashMap<>();

    public void put(long hash, int score, int depth, Bound bound) {
        Entry existing = table.get(hash);
        if (existing == null || depth >= existing.depth()) {
            table.put(hash, new Entry(score, depth, bound));
        }
    }

    public Entry get(long hash) {
        return table.get(hash);
    }

    public int size() {
        return table.size();
    }

    public void clear() {
        table.clear();
    }
}
