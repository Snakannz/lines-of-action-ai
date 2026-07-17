public final class OpeningBenchmark {
    private static String standardOpening() {
        int[][] board = new int[8][8];
        for (int column = 1; column < 7; column++) {
            board[0][column] = 2;
            board[7][column] = 2;
        }
        for (int row = 1; row < 7; row++) {
            board[row][0] = 4;
            board[row][7] = 4;
        }

        StringBuilder values = new StringBuilder();
        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {
                if (!values.isEmpty()) values.append(' ');
                values.append(board[row][column]);
            }
        }
        return values.toString();
    }

    public static void main(String[] args) {
        long timeLimitMillis = args.length == 0 ? 4_900 : Long.parseLong(args[0]);
        Board board = new Board();
        board.updateBoardFromString(standardOpening());
        board.initializePlayerAndHash(PlayerColor.BLACK);

        CPUPlayer.SearchResult result = new CPUPlayer(PlayerColor.BLACK, timeLimitMillis).search(board);
        System.out.println("position=standard-opening");
        System.out.println("time_limit_ms=" + timeLimitMillis);
        System.out.println("best_move=" + result.bestMove());
        System.out.println("completed_depth=" + result.completedDepth());
        System.out.println("nodes=" + result.nodesVisited());
        System.out.println("alpha_beta_cutoffs=" + result.alphaBetaCutoffs());
        System.out.println("transposition_hits=" + result.transpositionHits());
        System.out.println("transposition_stores=" + result.transpositionStores());
        System.out.println("elapsed_ms=" + result.elapsedMillis());
    }
}
