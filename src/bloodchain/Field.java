package bloodchain;

/** One input on an add/edit form. */
public final class Field {
    public enum Type { TEXT, INT, CHOICE, DATE, REF, CHECK }

    public final String column, label;
    public final Type type;
    public boolean required;
    public int maxLength = 255;
    public int min = 0, max = 1000000;
    public String[] choices;
    /** For REF fields: a query returning (id, label). */
    public String refSql;

    private Field(String column, String label, Type type) {
        this.column = column;
        this.label = label;
        this.type = type;
    }

    public static Field text(String column, String label, int maxLength) {
        Field f = new Field(column, label, Type.TEXT);
        f.maxLength = maxLength;
        return f;
    }

    public static Field integer(String column, String label, int min, int max) {
        Field f = new Field(column, label, Type.INT);
        f.min = min;
        f.max = max;
        return f;
    }

    public static Field choice(String column, String label, String... choices) {
        Field f = new Field(column, label, Type.CHOICE);
        f.choices = choices;
        return f;
    }

    public static Field date(String column, String label) {
        return new Field(column, label, Type.DATE);
    }

    public static Field ref(String column, String label, String sql) {
        Field f = new Field(column, label, Type.REF);
        f.refSql = sql;
        f.required = true;
        return f;
    }

    public static Field check(String column, String label) {
        return new Field(column, label, Type.CHECK);
    }

    public Field required() {
        required = true;
        return this;
    }
}
