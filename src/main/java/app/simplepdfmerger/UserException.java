package app.simplepdfmerger;

import java.io.IOException;

/** An expected failure whose explanation is shown to the user in the current interface language. */
final class UserException extends IOException {
    final transient Msg msg;

    UserException(String key, Object... args) { this(null, key, args); }

    UserException(Throwable cause, String key, Object... args) {
        super(new Msg(key, args).render(Texts.ENGLISH), cause);
        msg = new Msg(key, args);
    }

    /** The explanation of any failure, in the best available form. */
    static Msg explain(Throwable error) {
        if (error instanceof UserException user) return user.msg;
        if (error instanceof OutOfMemoryError) return new Msg("err_oom");
        return Msg.raw(error.getMessage() == null ? error.toString() : error.getMessage());
    }
}
