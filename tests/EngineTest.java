public final class EngineTest {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Board openingBoard() {
        int[][] values = new int[8][8];
        for (int column = 1; column < 7; column++) {
            values[0][column] = 2;
            values[7][column] = 2;
        }
        for (int row = 1; row < 7; row++) {
            values[row][0] = 4;
            values[row][7] = 4;
        }
        StringBuilder encoded = new StringBuilder();
        for (int[] row : values) {
            for (int value : row) {
                if (!encoded.isEmpty()) encoded.append(' ');
                encoded.append(value);
            }
        }
        Board board = new Board();
        board.updateBoardFromString(encoded.toString());
        board.initializePlayerAndHash(PlayerColor.BLACK);
        return board;
    }

    private static void transpositionTableKeepsBoundType() {
        TranspositionTable table = new TranspositionTable();
        table.put(42L, 12, 3, TranspositionTable.Bound.LOWER);
        TranspositionTable.Entry entry = table.get(42L);
        require(entry.score() == 12, "score should be retained");
        require(entry.depth() == 3, "depth should be retained");
        require(entry.bound() == TranspositionTable.Bound.LOWER, "bound should be retained");

        table.put(42L, 99, 2, TranspositionTable.Bound.EXACT);
        require(table.get(42L).score() == 12, "shallower entries must not replace deeper entries");
    }

    private static void engineReturnsMeasuredSearchStats() {
        CPUPlayer.SearchResult result = new CPUPlayer(PlayerColor.BLACK, 300).search(openingBoard());
        require(result.bestMove() != null, "engine must return a legal fallback move");
        require(result.completedDepth() >= 1, "engine must complete at least one depth");
        require(result.nodesVisited() > 0, "engine must report visited nodes");
        require(result.alphaBetaCutoffs() > 0, "engine must report alpha-beta cutoffs");
        require(result.elapsedMillis() <= 450, "time guard should stop close to the configured budget");
    }

    public static void main(String[] args) {
        transpositionTableKeepsBoundType();
        engineReturnsMeasuredSearchStats();
        System.out.println("EngineTest: PASS");
    }
}
