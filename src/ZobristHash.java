import java.util.SplittableRandom;

// Classe pour le Zobrist Hashing
// Ca fait un ID unique pour chaque board state
public class ZobristHash {

    // 2 types de pieces (0=R, 1=B) * 64 cases
    // [piece_type][row][col]
    private static final long[][][] zobristTable = new long[2][8][8];

    // un num random si c'est au tour de NOIR
    private static final long blackToMoveHash;

    // Init les random numbers (juste une fois)
    static {
        SplittableRandom random = new SplittableRandom(0x4c4f415f41495f31L);

        // Remplir la table de randoms
        for (int i = 0; i < 2; i++) { // pour ROUGE (0) et NOIR (1)
            for (int r = 0; r < 8; r++) {
                for (int c = 0; c < 8; c++) {
                    zobristTable[i][r][c] = random.nextLong();
                }
            }
        }
        // init le hash pour le tour
        blackToMoveHash = random.nextLong();
    }

    /**
     * Calcule le hash au complet (slow).
     * Utilise ca juste au debut.
     */
    public static long calculateHash(Board board) {
        long hash = 0L; // start a 0
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece piece = board.getPieceAt(r, c); // helper de Board
                if (piece == Piece.RED_PIECE) {
                    hash ^= zobristTable[0][r][c]; // XOR la piece ROUGE
                } else if (piece == Piece.BLACK_PIECE) {
                    hash ^= zobristTable[1][r][c]; // XOR la piece NOIR
                }
            }
        }
        // Apres les pieces, on check le tour
        // on assume c'est le debut du tour
        if (board.getCurrentPlayer() == PlayerColor.BLACK) { // helper de Board
            hash ^= blackToMoveHash;
        }
        return hash;
    }

    /**
     * Update le hash
     * Base sur le coup qui va etre joue
     */
    public static long updateHash(long oldHash, Move move, Board board) {
        long newHash = oldHash;

        Piece movingPiece = board.getPieceAt(move.fromRow, move.fromCol);
        Piece capturedPiece = board.getPieceAt(move.toRow, move.toCol);

        // 1. Enleve la piece de sa case de depart
        if (movingPiece == Piece.RED_PIECE) {
            newHash ^= zobristTable[0][move.fromRow][move.fromCol];
        } else if (movingPiece == Piece.BLACK_PIECE) {
            newHash ^= zobristTable[1][move.fromRow][move.fromCol];
        }

        // 2. Enleve la piece capturee (if any)
        if (capturedPiece == Piece.RED_PIECE) {
            newHash ^= zobristTable[0][move.toRow][move.toCol];
        } else if (capturedPiece == Piece.BLACK_PIECE) {
            newHash ^= zobristTable[1][move.toRow][move.toCol];
        }

        // 3. Ajoute la piece sur sa case d'arrivee
        if (movingPiece == Piece.RED_PIECE) {
            newHash ^= zobristTable[0][move.toRow][move.toCol];
        } else if (movingPiece == Piece.BLACK_PIECE) {
            newHash ^= zobristTable[1][move.toRow][move.toCol];
        }

        // 4. Flip le tour (important!)
        newHash ^= blackToMoveHash;

        return newHash;
    }
}
