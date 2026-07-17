public enum Piece {
    EMPTY(0, null),
    BLACK_PIECE(2, PlayerColor.BLACK),
    RED_PIECE(4, PlayerColor.RED);

    private final int value;
    private final PlayerColor color;

    Piece(int value, PlayerColor color) {
        this.value = value;
        this.color = color;
    }

    public PlayerColor getColor() {
        return color;
    }

    public static Piece fromValue(int value) {
        for (Piece p : values()) {
            if (p.value == value) {
                return p;
            }
        }
        return EMPTY;
    }
}
