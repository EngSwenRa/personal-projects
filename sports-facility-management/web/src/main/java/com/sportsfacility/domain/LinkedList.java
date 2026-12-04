package com.sportsfacility.domain;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** Singly linked list. It is not thread safe; the data store guards it with a lock. */
public class LinkedList<T> implements Iterable<T> {
    private Node<T> head;
    private Node<T> tail;
    private int size;

    public LinkedList() {
    }

    /** A shallow copy of another list. */
    public LinkedList(Iterable<? extends T> source) {
        for (T item : source) {
            add(item);
        }
    }

    /** Adds the data at the end of the list. */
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

    /** Returns the data at this index (first index is 0). */
    public T get(int index) {
        return getNode(index).data;
    }

    /** Replaces the data at this index. */
    public void set(int index, T data) {
        getNode(index).data = data;
    }

    /** Removes the node at this index and returns its data. */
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

    public int size() {
        return size;
    }

    public Node<T> getHead() {
        return head;
    }

    public boolean isEmpty() {
        return head == null;
    }

    public Stream<T> stream() {
        return StreamSupport.stream(Spliterators.spliterator(iterator(), size, Spliterator.ORDERED), false);
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> current = head;

            @Override
            public boolean hasNext() {
                return current != null;
            }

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
