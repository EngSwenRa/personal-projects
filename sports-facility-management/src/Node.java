// File: Node.java
/**
 * One link of a {@link LinkedList}: an element and a reference to the following node.
 *
 * @param <T> the type of the stored element
 */
public class Node<T> {
    public T data;
    public Node<T> next;

    /**
     * Creates a node that is not yet linked to a following node.
     *
     * @param data the element to store
     */
    public Node(T data) {
        this.data = data;
        this.next = null;
    }
}
