// File: LinkedList.java
/**
 * A minimal singly linked list. Only the head is stored, so adding, indexed access and
 * counting all walk the chain of nodes.
 *
 * @param <T> the type of the stored elements
 */
public class LinkedList<T> {
    private Node<T> head;

    /**
     * Creates an empty list.
     */
    public LinkedList() {
        head = null;
    }

    /**
     * Adds an element at the end of the list.
     *
     * @param data the element to add
     */
    public void add(T data) {
        Node<T> newNode = new Node<>(data);
        if (head == null) {
            head = newNode;
        } else {
            Node<T> current = head;
            // Walk to the last node, then link the new node after it
            while (current.next != null) {
                current = current.next;
            }
            current.next = newNode;
        }
    }

    /**
     * Returns the element at a position.
     *
     * @param index the position, starting at 0
     * @return the element at that position
     * @throws IndexOutOfBoundsException if the index is negative or not less than the size
     */
    public T get(int index) {
        return getNode(index).data;
    }

    /**
     * Removes the element at a position and returns it.
     *
     * @param index the position, starting at 0
     * @return the removed element
     * @throws IndexOutOfBoundsException if the index is negative or not less than the size
     */
    public T remove(int index) {
        Node<T> target = getNode(index);
        // Unlink the target: move the head, or make the previous node skip over it
        if (index == 0) {
            head = target.next;
        } else {
            getNode(index - 1).next = target.next;
        }
        return target.data;
    }

    /**
     * Counts the elements by walking the list from the head.
     *
     * @return the number of elements
     */
    public int size() {
        int count = 0;
        Node<T> current = head;
        while (current != null) {
            count++;
            current = current.next;
        }
        return count;
    }

    /**
     * Returns the first node, so that callers can traverse the list directly.
     *
     * @return the head node, or {@code null} if the list is empty
     */
    public Node<T> getHead() {
        return head;
    }

    /**
     * Tells whether the list has no elements.
     *
     * @return {@code true} if the list is empty
     */
    public boolean isEmpty() {
        return head == null;
    }

    /**
     * Walks from the head to the node at a position.
     *
     * @param index the position, starting at 0
     * @return the node at that position
     * @throws IndexOutOfBoundsException if the index is negative or not less than the size
     */
    private Node<T> getNode(int index) {
        Node<T> current = head;
        for (int i = 0; i < index && current != null; i++) {
            current = current.next;
        }
        // current is null here if the index is past the end of the list
        if (index < 0 || current == null) {
            throw new IndexOutOfBoundsException("Bad index: " + index);
        }
        return current;
    }
}
