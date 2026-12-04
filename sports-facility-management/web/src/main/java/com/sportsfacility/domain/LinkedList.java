package com.sportsfacility.domain;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Singly linked list. It is not thread safe; the data store guards it with a lock.
 *
 * @param <T> type of the elements
 */
public class LinkedList<T> implements Iterable<T> {
    private Node<T> head;
    private Node<T> tail;
    private int size;

    /** Creates an empty list. */
    public LinkedList() {
    }

    /**
     * Creates a shallow copy of another list or other iterable.
     *
     * @param source the elements to copy, in iteration order
     */
    public LinkedList(Iterable<? extends T> source) {
        for (T item : source) {
            add(item);
        }
    }

    /**
     * Adds the data at the end of the list.
     *
     * @param data the element
     */
    public void add(T data) {
        Node<T> node = new Node<>(data);
        if (head == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    /**
     * Returns the data at this index (first index is 0).
     *
     * @param index position of the element
     * @return the element
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public T get(int index) {
        return getNode(index).data;
    }

    /**
     * Replaces the data at this index.
     *
     * @param index position of the element
     * @param data the new element
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public void set(int index, T data) {
        getNode(index).data = data;
    }

    /**
     * Removes the node at this index and returns its data.
     *
     * @param index position of the element
     * @return the removed element
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public T remove(int index) {
        Node<T> target = getNode(index);
        Node<T> previous = null;
        if (index == 0) {
            head = target.next;
        } else {
            previous = getNode(index - 1);
            previous.next = target.next;
        }
        if (target == tail) {
            tail = previous;
        }
        size--;
        return target.data;
    }

    /**
     * Returns the number of elements.
     *
     * @return the size
     */
    public int size() {
        return size;
    }

    /**
     * Returns the first node.
     *
     * @return the head, or {@code null} if the list is empty
     */
    public Node<T> getHead() {
        return head;
    }

    /**
     * Tells whether the list has no elements.
     *
     * @return {@code true} if empty
     */
    public boolean isEmpty() {
        return head == null;
    }

    /**
     * Returns a sequential, ordered stream over the elements.
     *
     * @return the stream
     */
    public Stream<T> stream() {
        return StreamSupport.stream(Spliterators.spliterator(iterator(), size, Spliterator.ORDERED), false);
    }

    /**
     * Returns an iterator that walks the nodes from the head. It does not support removal.
     *
     * @return the iterator
     */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> current = head;

            /**
             * Tells whether another element remains.
             *
             * @return {@code true} if {@link #next()} can be called
             */
            @Override
            public boolean hasNext() {
                return current != null;
            }

            /**
             * Returns the current element and advances.
             *
             * @return the next element
             * @throws NoSuchElementException if no element remains
             */
            @Override
            public T next() {
                if (current == null) {
                    throw new NoSuchElementException();
                }
                T data = current.data;
                current = current.next;
                return data;
            }
        };
    }

    /**
     * Walks to the node at an index.
     *
     * @param index position of the node
     * @return the node
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    private Node<T> getNode(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Bad index: " + index);
        }
        Node<T> current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        return current;
    }
}
