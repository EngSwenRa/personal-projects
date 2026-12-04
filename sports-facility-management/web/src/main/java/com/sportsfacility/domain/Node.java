package com.sportsfacility.domain;

/**
 * One node of the singly linked list.
 *
 * @param <T> type of the stored data
 */
public class Node<T> {
    public T data;
    public Node<T> next;

    /**
     * Creates a node with no successor.
     *
     * @param data the data to store
     */
    public Node(T data) {
        this.data = data;
    }
}
