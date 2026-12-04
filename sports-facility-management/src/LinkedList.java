// File: LinkedList.java
public class LinkedList<T> {
    private Node<T> head;

    public LinkedList() {
        head = null;
    }

    // Adds the data at the end of the list
    public void add(T data) {
        Node<T> newNode = new Node<>(data);
        if (head == null) {
            head = newNode;
        } else {
            Node<T> current = head;
            while (current.next != null) {
                current = current.next;
            }
            current.next = newNode;
        }
    }

    // Returns the data at this index (first index is 0)
    public T get(int index) {
        return getNode(index).data;
    }

    // Removes the node at this index and returns its data
    public T remove(int index) {
        Node<T> target = getNode(index);
        if (index == 0) {
            head = target.next;
        } else {
            getNode(index - 1).next = target.next;
        }
        return target.data;
    }

    // Counts the nodes from the head
    public int size() {
        int count = 0;
        Node<T> current = head;
        while (current != null) {
            count++;
            current = current.next;
        }
        return count;
    }

    public Node<T> getHead() {
        return head;
    }

    public boolean isEmpty() {
        return head == null;
    }

    // Walks to the node at this index, or throws if the index is bad
    private Node<T> getNode(int index) {
        Node<T> current = head;
        for (int i = 0; i < index && current != null; i++) {
            current = current.next;
        }
        if (index < 0 || current == null) {
            throw new IndexOutOfBoundsException("Bad index: " + index);
        }
        return current;
    }
}
