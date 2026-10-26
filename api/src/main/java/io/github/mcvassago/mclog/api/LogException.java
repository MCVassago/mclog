package io.github.mcvassago.mclog.api;

/**
 * A log operation that failed: the database could not be reached or written,
 * or an embedding could not be produced.
 *
 * <p>Unchecked, because every caller runs on a background thread and turns the
 * failure into a warning or an answer for the AI rather than recovering from
 * it in place.</p>
 */
public class LogException extends RuntimeException {

    /**
     * Builds the exception.
     *
     * @param message What failed, written for an operator.
     */
    public LogException(String message) {
        super(message);
    }

    /**
     * Builds the exception with its cause.
     *
     * @param message What failed, written for an operator.
     * @param cause   The underlying failure.
     */
    public LogException(String message, Throwable cause) {
        super(message, cause);
    }
}
