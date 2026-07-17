import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

public class Board {
    // Weights pour l'evaluation. C'est ici qu'on tune AI
    private static final int COMPONENT_SCORE_WEIGHT = 1000;
    private static final int PIECE_SCORE_WEIGHT = 1;
    private static final int CENTRALIZATION_SCORE_WEIGHT = 3;
    // Poids pour la mobilite
    private static final int ADJACENCY_SCORE_WEIGHT = 2;

    // Classe interne pour les coordonnees
    private static class Point {
        int r, c;
        Point(int r, int c) { this.r = r; this.c = c; }
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            Point point = (Point) obj;
            return r == point.r && c == point.c;
        }
        @Override
        public int hashCode() { return 31 * r + c; }
        @Override
        public String toString() { return "[" + r + "," + c + "]"; }
    }

    private Piece[][] grid;

    // Champs pour le Zobrist hashing
    private long currentHash;
    private PlayerColor currentPlayer;

    // Constructeur de base (board vide)
    public Board() {
        grid = new Piece[8][8];
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                grid[i][j] = Piece.EMPTY;
            }
        }
    }

    // Constructeur de copie
    public Board(Board other) {
        this.grid = new Piece[8][8];
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                this.grid[i][j] = other.grid[i][j];
            }
        }
        // Faut copier le hash et le tour aussi
        this.currentHash = other.currentHash;
        this.currentPlayer = other.currentPlayer;
    }

    // --- Petits helpers ---
    public Piece getPieceAt(int r, int c) {
        return grid[r][c]; // (pour Zobrist)
    }
    public PlayerColor getCurrentPlayer() {
        return this.currentPlayer; // (pour Zobrist)
    }
    public long getHash() {
        return this.currentHash; // (pour CPUPlayer)
    }

    // Appele par le client au debut. Calcule le premier hash.
    public void initializePlayerAndHash(PlayerColor startPlayer) {
        this.currentPlayer = startPlayer;
        this.currentHash = ZobristHash.calculateHash(this);
    }

    // Update le board avec le string du serveur
    public void updateBoardFromString(String boardString) {
        String[] values = boardString.trim().split(" ");
        if (values.length < 64) {
            System.out.println("Error: Incomplete board string received.");
            return;
        }
        int index = 0;
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                grid[row][col] = Piece.fromValue(Integer.parseInt(values[index++]));
            }
        }
        // Note: le hash est calcule dans initializePlayerAndHash
    }

    /**
     * Joue un coup sur le board.
     * Update aussi le hash et flip le joueur.
     */
    public void play(Move move) {
        // 1. Update le hash AVANT de bouger la piece
        this.currentHash = ZobristHash.updateHash(this.currentHash, move, this);

        // 2. Bouge la piece
        Piece movingPiece = grid[move.fromRow][move.fromCol];
        grid[move.toRow][move.toCol] = movingPiece;
        grid[move.fromRow][move.fromCol] = Piece.EMPTY;

        // 3. Change le tour
        this.currentPlayer = (this.currentPlayer == PlayerColor.RED) ? PlayerColor.BLACK : PlayerColor.RED;
    }

    // Check si une case est sur le board
    private boolean isValid(int r, int c) {
        return r >= 0 && r < 8 && c >= 0 && c < 8;
    }

    // Check si un coup est une capture (pour le move ordering)
    public boolean isCapture(Move move) {
        return grid[move.toRow][move.toCol] != Piece.EMPTY;
    }

    // ### GENERATION DES COUPS (LEAVE AS IS !!!) ###
    public List<Move> getPossibleMoves(PlayerColor playerColor) {
        List<Move> moves = new ArrayList<>();
        int[] dr = {-1, -1, 0, 1, 1, 1, 0, -1}; // 8 directions
        int[] dc = { 0,  1, 1, 1, 0,-1,-1, -1};

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (grid[r][c].getColor() == playerColor) {
                    // C'est notre piece, on check les 8 directions
                    for (int i = 0; i < 8; i++) {
                        int moveDistance = countPiecesInLine(r, c, dr[i], dc[i]);
                        int targetR = r + dr[i] * moveDistance;
                        int targetC = c + dc[i] * moveDistance;

                        // 1. Doit rester sur le board
                        if (!isValid(targetR, targetC)) continue;
                        // 2. Peut pas lander sur une piece amie
                        if (grid[targetR][targetC].getColor() == playerColor) continue;
                        // 3. Check si le chemin est bloque
                        if (!isPathBlocked(r, c, targetR, targetC, playerColor)) {
                            moves.add(new Move(r, c, targetR, targetC));
                        }
                    }
                }
            }
        }
        return moves;
    }

    // Compte les pieces sur une ligne d'action
    private int countPiecesInLine(int r, int c, int dr, int dc) {
        int count = 0;
        for (int i = 1; ; i++) { // forward
            int cr = r + dr * i;
            int cc = c + dc * i;
            if (!isValid(cr, cc)) break;
            if (grid[cr][cc] != Piece.EMPTY) count++;
        }
        for (int i = 1; ; i++) { // backward
            int cr = r - dr * i;
            int cc = c - dc * i;
            if (!isValid(cr, cc)) break;
            if (grid[cr][cc] != Piece.EMPTY) count++;
        }
        return count + 1; // +1 pour la piece qui bouge
    }

    // Check si un ennemi bloque le chemin
    private boolean isPathBlocked(int r1, int c1, int r2, int c2, PlayerColor myColor) {
        int dr = Integer.signum(r2 - r1);
        int dc = Integer.signum(c2 - c1);
        int cr = r1 + dr;
        int cc = c1 + dc;

        // On check entre le depart et l'arrivee
        while (cr != r2 || cc != c2) {
            if (!isValid(cr, cc)) return true;
            Piece pieceOnPath = grid[cr][cc];
            // Peut pas sauter par-dessus un ennemi
            if (pieceOnPath.getColor() != null && pieceOnPath.getColor() != myColor) {
                return true;
            }
            // Peut sauter par-dessus un ami
            cr += dr;
            cc += dc;
        }
        return false; // Path est clear
    }

    // ### ETAT DU JEU & EVALUATION ###

    // Check si la game est finie
    public GameStatus getGameStatus(PlayerColor playerWhoJustMoved) {
        boolean redConnected = areAllPiecesConnected(PlayerColor.RED);
        boolean blackConnected = areAllPiecesConnected(PlayerColor.BLACK);

        // Le joueur qui vient de jouer gagne si ses pieces sont connectees
        if (playerWhoJustMoved == PlayerColor.RED && redConnected) return GameStatus.RED_WINS;
        if (playerWhoJustMoved == PlayerColor.BLACK && blackConnected) return GameStatus.BLACK_WINS;

        // Si le joueur a pas gagne, check si l'autre a gagne by whatever means
        if (redConnected) return GameStatus.RED_WINS;
        if (blackConnected) return GameStatus.BLACK_WINS;

        return GameStatus.ONGOING;
    }

    // BFS pour voir si toutes les pieces sont connectees
    private boolean areAllPiecesConnected(PlayerColor color) {
        List<Point> myPieces = new ArrayList<>();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (grid[r][c].getColor() == color) {
                    myPieces.add(new Point(r, c));
                }
            }
        }
        // 0 ou 1 piece, c'est connecte par defaut
        if (myPieces.size() <= 1) return true;

        Set<Point> visited = new HashSet<>();
        Queue<Point> queue = new LinkedList<>();

        // Start le BFS
        queue.add(myPieces.get(0));
        visited.add(myPieces.get(0));

        int[] dr = {-1, -1, 0, 1, 1, 1, 0, -1};
        int[] dc = { 0,  1, 1, 1, 0,-1,-1, -1};

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            // Check les 8 voisins
            for (int i = 0; i < 8; i++) {
                int nr = current.r + dr[i];
                int nc = current.c + dc[i];
                Point neighbor = new Point(nr, nc);
                if (isValid(nr, nc) &&
                        grid[nr][nc].getColor() == color &&
                        !visited.contains(neighbor)) {
                    visited.add(neighbor);
                    queue.add(neighbor);
                }
            }
        }
        // Si on a visite toutes nos pieces, c'est gagne
        return visited.size() == myPieces.size();
    }

    /**
     * Notre fonction d'evaluation.
     * On a enleve les trucs lents.
     */
    public int evaluate(PlayerColor myColor) {
        PlayerColor opponentColor = (myColor == PlayerColor.RED) ? PlayerColor.BLACK : PlayerColor.RED;

        // --- HEURISTIQUE 1: COMPOSANTES CONNECTEES ---
        int myComponents = countConnectedComponents(myColor);
        int oppComponents = countConnectedComponents(opponentColor);
        int componentScore = (oppComponents - myComponents) * COMPONENT_SCORE_WEIGHT;

        // --- HEURISTIQUES 2, 3, 4 (dans une loop rapide) ---
        int myPieceCount = 0;
        int oppPieceCount = 0;
        int centralizationScore = 0;
        int adjacencyScore = 0; // mobilite

        int[] dr = {-1, -1, 0, 1, 1, 1, 0, -1}; // les 8 directions
        int[] dc = { 0,  1, 1, 1, 0,-1,-1, -1};

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = grid[r][c];
                if (p == Piece.EMPTY) continue; // Skip les cases vides

                if (p.getColor() == myColor) {
                    // Heuristique 2: Compte les pieces
                    myPieceCount++;

                    // Heuristique 3: Controle du centre
                    if (r >= 2 && r <= 5 && c >= 2 && c <= 5) {
                        centralizationScore += CENTRALIZATION_SCORE_WEIGHT;
                    }

                    // Heuristique 4: Adjacency
                    // Bonus pour chaque case vide a cote
                    for (int i = 0; i < 8; i++) {
                        if (isValid(r + dr[i], c + dc[i]) &&
                                grid[r + dr[i]][c + dc[i]] == Piece.EMPTY) {
                            adjacencyScore += ADJACENCY_SCORE_WEIGHT;
                        }
                    }
                } else { // Opponent's piece
                    // Heuristique 2: Compte les pieces
                    oppPieceCount++;

                    // Heuristique 3: Controle du centre
                    if (r >= 2 && r <= 5 && c >= 2 && c <= 5) {
                        centralizationScore -= CENTRALIZATION_SCORE_WEIGHT;
                    }

                    // Heuristique 4: Adjacency
                    // Malus pour l'ennemi
                    for (int i = 0; i < 8; i++) {
                        if (isValid(r + dr[i], c + dc[i]) &&
                                grid[r + dr[i]][c + dc[i]] == Piece.EMPTY) {
                            adjacencyScore -= ADJACENCY_SCORE_WEIGHT;
                        }
                    }
                }
            }
        }
        int pieceScore = (oppPieceCount - myPieceCount) * PIECE_SCORE_WEIGHT;

        // --- SCORE FINAL ---
        return componentScore + pieceScore + centralizationScore + adjacencyScore;
    }


    // Compte les "groupes" de pieces
    private int countConnectedComponents(PlayerColor color) {
        List<Point> myPieces = new ArrayList<>();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (grid[r][c].getColor() == color) {
                    myPieces.add(new Point(r, c));
                }
            }
        }
        if (myPieces.isEmpty()) return 0;

        int numComponents = 0;
        Set<Point> visited = new HashSet<>();
        int[] dr = {-1, -1, 0, 1, 1, 1, 0, -1};
        int[] dc = { 0,  1, 1, 1, 0,-1,-1, -1};

        for (Point piece : myPieces) {
            if (!visited.contains(piece)) {
                numComponents++; // Nouveau groupe trouve
                Queue<Point> queue = new LinkedList<>();
                queue.add(piece);
                visited.add(piece);
                while (!queue.isEmpty()) {
                    Point current = queue.poll();
                    for (int i = 0; i < 8; i++) {
                        int nr = current.r + dr[i];
                        int nc = current.c + dc[i];
                        Point neighbor = new Point(nr, nc);
                        if (isValid(nr, nc) &&
                                grid[nr][nc].getColor() == color &&
                                !visited.contains(neighbor)) {
                            visited.add(neighbor);
                            queue.add(neighbor);
                        }
                    }
                }
            }
        }
        return numComponents;
    }

    // Print le board (pour debug)
    public void printBoard() {
        System.out.println("  A B C D E F G H");
        for (int i = 0; i < 8; i++) {
            System.out.print((8 - i) + " ");
            for (int j = 0; j < 8; j++) {
                char pieceChar = '.';
                Piece p = grid[i][j];
                switch (p) {
                    case RED_PIECE: pieceChar = 'R'; break;
                    case BLACK_PIECE: pieceChar = 'B'; break;
                    case EMPTY: break;
                }
                System.out.print(pieceChar + " ");
            }
            System.out.println(8 - i);
        }
        System.out.println("  A B C D E F G H");
    }
}