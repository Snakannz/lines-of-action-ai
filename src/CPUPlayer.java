import java.util.Comparator;
import java.util.List;

public final class CPUPlayer {
    private static final int WIN_SCORE = 100_000;
    private static final int LOSS_SCORE = -100_000;

    private final PlayerColor cpuColor;
    private final long timeLimitMillis;
    private final TranspositionTable transpositionTable = new TranspositionTable();

    private long startTimeNanos;
    private Move bestMoveFound;
    private int completedDepth;
    private long nodesVisited;
    private long alphaBetaCutoffs;
    private long transpositionHits;
    private long transpositionStores;

    public CPUPlayer(PlayerColor color) {
        this(color, 4_900);
    }

    public CPUPlayer(PlayerColor color, long timeLimitMillis) {
        if (timeLimitMillis <= 0) {
            throw new IllegalArgumentException("timeLimitMillis must be positive");
        }
        this.cpuColor = color;
        this.timeLimitMillis = timeLimitMillis;
    }

    public PlayerColor getCpuColor() {
        return cpuColor;
    }

    public SearchResult search(Board board) {
        startTimeNanos = System.nanoTime();
        bestMoveFound = null;
        completedDepth = 0;
        nodesVisited = 0;
        alphaBetaCutoffs = 0;
        transpositionHits = 0;
        transpositionStores = 0;
        transpositionTable.clear();

        List<Move> initialMoves = board.getPossibleMoves(cpuColor);
        if (initialMoves.isEmpty()) {
            return snapshot();
        }
        bestMoveFound = initialMoves.get(0);

        for (int depth = 1; depth <= 20; depth++) {
            try {
                Move depthBestMove = findBestMove(board, depth);
                bestMoveFound = depthBestMove;
                completedDepth = depth;
            } catch (SearchTimeout ignored) {
                break;
            }

            if (elapsedMillis() >= timeLimitMillis / 2) {
                break;
            }
        }
        return snapshot();
    }

    public Move getNextMove(Board board) {
        return search(board).bestMove();
    }

    private Move findBestMove(Board board, int depth) {
        List<Move> possibleMoves = board.getPossibleMoves(cpuColor);
        orderMoves(possibleMoves, board);

        int bestEval = Integer.MIN_VALUE;
        Move currentBestMove = possibleMoves.get(0);
        for (Move move : possibleMoves) {
            checkTime();
            Board nextBoard = new Board(board);
            nextBoard.play(move);
            int evaluation = alphaBeta(
                    nextBoard,
                    depth - 1,
                    Integer.MIN_VALUE,
                    Integer.MAX_VALUE,
                    false,
                    cpuColor
            );
            if (evaluation > bestEval) {
                bestEval = evaluation;
                currentBestMove = move;
            }
        }
        return currentBestMove;
    }

    private int alphaBeta(
            Board board,
            int depth,
            int alpha,
            int beta,
            boolean isMaximizingPlayer,
            PlayerColor playerWhoJustMoved
    ) {
        checkTime();
        nodesVisited++;

        int originalAlpha = alpha;
        int originalBeta = beta;
        long hash = board.getHash();
        TranspositionTable.Entry entry = transpositionTable.get(hash);
        if (entry != null && entry.depth() >= depth) {
            transpositionHits++;
            if (entry.bound() == TranspositionTable.Bound.EXACT) {
                return entry.score();
            }
            if (entry.bound() == TranspositionTable.Bound.LOWER) {
                alpha = Math.max(alpha, entry.score());
            } else {
                beta = Math.min(beta, entry.score());
            }
            if (alpha >= beta) {
                return entry.score();
            }
        }

        GameStatus status = board.getGameStatus(playerWhoJustMoved);
        if (status != GameStatus.ONGOING) {
            if ((status == GameStatus.RED_WINS && cpuColor == PlayerColor.RED)
                    || (status == GameStatus.BLACK_WINS && cpuColor == PlayerColor.BLACK)) {
                return WIN_SCORE + depth;
            }
            return LOSS_SCORE - depth;
        }
        if (depth == 0) {
            return board.evaluate(cpuColor);
        }

        PlayerColor currentColor = isMaximizingPlayer
                ? cpuColor
                : (cpuColor == PlayerColor.RED ? PlayerColor.BLACK : PlayerColor.RED);
        List<Move> possibleMoves = board.getPossibleMoves(currentColor);
        if (possibleMoves.isEmpty()) {
            return 0;
        }
        orderMoves(possibleMoves, board);

        int bestScore = isMaximizingPlayer ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (Move move : possibleMoves) {
            Board nextBoard = new Board(board);
            nextBoard.play(move);
            int evaluation = alphaBeta(
                    nextBoard,
                    depth - 1,
                    alpha,
                    beta,
                    !isMaximizingPlayer,
                    currentColor
            );
            if (isMaximizingPlayer) {
                bestScore = Math.max(bestScore, evaluation);
                alpha = Math.max(alpha, evaluation);
            } else {
                bestScore = Math.min(bestScore, evaluation);
                beta = Math.min(beta, evaluation);
            }
            if (alpha >= beta) {
                alphaBetaCutoffs++;
                break;
            }
        }

        TranspositionTable.Bound bound = TranspositionTable.Bound.EXACT;
        if (bestScore <= originalAlpha) {
            bound = TranspositionTable.Bound.UPPER;
        } else if (bestScore >= originalBeta) {
            bound = TranspositionTable.Bound.LOWER;
        }
        transpositionTable.put(hash, bestScore, depth, bound);
        transpositionStores++;
        return bestScore;
    }

    private void orderMoves(List<Move> moves, Board board) {
        moves.sort(Comparator.comparing((Move move) -> !board.isCapture(move)));
    }

    private void checkTime() {
        if (elapsedMillis() >= timeLimitMillis) {
            throw new SearchTimeout();
        }
    }

    private long elapsedMillis() {
        return (System.nanoTime() - startTimeNanos) / 1_000_000;
    }

    private SearchResult snapshot() {
        return new SearchResult(
                bestMoveFound,
                completedDepth,
                nodesVisited,
                alphaBetaCutoffs,
                transpositionHits,
                transpositionStores,
                elapsedMillis()
        );
    }

    public record SearchResult(
            Move bestMove,
            int completedDepth,
            long nodesVisited,
            long alphaBetaCutoffs,
            long transpositionHits,
            long transpositionStores,
            long elapsedMillis
    ) {}

    private static final class SearchTimeout extends RuntimeException {}
}
