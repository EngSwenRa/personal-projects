// File: DuplicateCustomerException.java
// Checked exception: thrown when a customer ID is already used
public class DuplicateCustomerException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateCustomerException(String message) {
        super(message);
    }
}
