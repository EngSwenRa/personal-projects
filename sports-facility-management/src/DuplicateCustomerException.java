// File: DuplicateCustomerException.java
/**
 * Checked exception thrown when a customer is added with an ID that is already used.
 */
public class DuplicateCustomerException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message.
     *
     * @param message the detail message
     */
    public DuplicateCustomerException(String message) {
        super(message);
    }
}
