package dev.factoriomon.content;

/** The seven apricorn colours. Adjectives are stored in the Russian forms the item names need. */
public enum LidColor {
    RED("red", "Red", "Красная", "Красный", "красного", 0xD8342C),
    BLUE("blue", "Blue", "Синяя", "Синий", "синего", 0x3A62C8),
    YELLOW("yellow", "Yellow", "Жёлтая", "Жёлтый", "жёлтого", 0xF0C832),
    GREEN("green", "Green", "Зелёная", "Зелёный", "зелёного", 0x4CA43C),
    PINK("pink", "Pink", "Розовая", "Розовый", "розового", 0xF08CB4),
    WHITE("white", "White", "Белая", "Белый", "белого", 0xF0F0E6),
    BLACK("black", "Black", "Чёрная", "Чёрный", "чёрного", 0x34343C);

    public final String id;
    public final String en;
    /** Feminine nominative: «Красная крышка». */
    public final String ruFem;
    /** Masculine nominative: «Красный априсок». */
    public final String ruMasc;
    /** Masculine genitive, lower case: «Ведро красного априсока». */
    public final String ruMascGen;
    public final int rgb;

    LidColor(String id, String en, String ruFem, String ruMasc, String ruMascGen, int rgb) {
        this.id = id;
        this.en = en;
        this.ruFem = ruFem;
        this.ruMasc = ruMasc;
        this.ruMascGen = ruMascGen;
        this.rgb = rgb;
    }
}
