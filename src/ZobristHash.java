import java.util.SplittableRandom;

public final class ZobristHash {
    private static final long[][][] PIECE_KEYS = new long[2][8][8];
    private static final long BLACK_TO_MOVE_KEY;

    static {
        SplittableRandom random = new SplittableRandom(0x4c4f415f41495f31L);
        for (int pieceType = 0; pieceType < 2; pieceType++) {
            for (int row = 0; row < 8; row++) {
                for (int column = 0; column < 8; column++) {
                    PIECE_KEYS[pieceType][row][column] = random.nextLong();
                }
            }
        }
        BLACK_TO_MOVE_KEY = random.nextLong();
    }

    private ZobristHash() {}

    public static long calculateHash(Board board) {
        long hash = 0L;
        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {
                Piece piece = board.getPieceAt(row, column);
                if (piece == Piece.RED_PIECE) {
                    hash ^= PIECE_KEYS[0][row][column];
                } else if (piece == Piece.BLACK_PIECE) {
                    hash ^= PIECE_KEYS[1][row][column];
                }
            }
        }
        if (board.getCurrentPlayer() == PlayerColor.BLACK) {
            hash ^= BLACK_TO_MOVE_KEY;
        }
        return hash;
    }

    public static long updateHash(long oldHash, Move move, Board board) {
        long hash = oldHash;
        Piece movingPiece = board.getPieceAt(move.fromRow, move.fromCol);
        Piece capturedPiece = board.getPieceAt(move.toRow, move.toCol);

        hash = togglePiece(hash, movingPiece, move.fromRow, move.fromCol);
        hash = togglePiece(hash, capturedPiece, move.toRow, move.toCol);
        hash = togglePiece(hash, movingPiece, move.toRow, move.toCol);
        return hash ^ BLACK_TO_MOVE_KEY;
    }

    private static long togglePiece(long hash, Piece piece, int row, int column) {
        if (piece == Piece.RED_PIECE) {
            return hash ^ PIECE_KEYS[0][row][column];
        }
        if (piece == Piece.BLACK_PIECE) {
            return hash ^ PIECE_KEYS[1][row][column];
        }
        return hash;
    }
}
