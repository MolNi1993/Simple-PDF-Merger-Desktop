package app.simplepdfmerger;

/** A user-facing text that is rendered in the current interface language only when it is shown. */
record Msg(String key, Object... args) {
    /** Marks text that comes from outside the app (for example a system error message). */
    private static final String RAW = "";

    static Msg raw(String text) { return new Msg(RAW, text == null ? "" : text); }

    String render(Texts texts) {
        if (RAW.equals(key)) return String.valueOf(args[0]);
        Object[] values = new Object[args.length];
        for (int i = 0; i < args.length; i++) values[i] = args[i] instanceof Msg msg ? msg.render(texts) : args[i];
        return texts.get(key, values);
    }
}
