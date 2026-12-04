// File: Customer.java
import java.io.Serializable;

/**
 * A customer of the facility, holding a name, a numeric ID and an e-mail address.
 * Instances are serializable so they can be saved to a file. Identity is based on the ID only.
 */
public class Customer implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private int id;
    private String email;

    /**
     * Creates a customer. The values are stored as given, without validation.
     *
     * @param name  the customer name
     * @param id    the customer ID
     * @param email the e-mail address
     */
    public Customer(String name, int id, String email) {
        this.name = name;
        this.id = id;
        this.email = email;
    }

    /**
     * Returns the customer name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the customer ID.
     *
     * @return the ID
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the e-mail address.
     *
     * @return the e-mail address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Compares this customer with another object. Two customers are equal if they have the same ID.
     *
     * @param other the object to compare with, may be {@code null}
     * @return {@code true} if {@code other} is a customer with the same ID
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Customer)) {
            return false;
        }
        return id == ((Customer) other).id;
    }

    /**
     * Returns a hash code based on the ID, consistent with {@link #equals(Object)}.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    /**
     * Returns a one-line description with the name, ID and e-mail address.
     *
     * @return the description
     */
    @Override
    public String toString() {
        return "Name: " + name + " | ID: " + id + " | Email: " + email;
    }

    /**
     * Prints the text of {@link #toString()} to standard output.
     */
    public void display() {
        System.out.println(this);
    }
}
