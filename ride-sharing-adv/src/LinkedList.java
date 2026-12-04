public class LinkedList<T> {
Node<T> head;
Node<T>current;

/** Creates an empty list (head and current are both null). */
public LinkedList() {
	head=null; current=null;
}
/**
 * Moves current to the next node.
 * Must not be called when current is already the last node.
 */
public void findNext() {
	current=current.next;
}
/** Moves current to the first node (head). */
public void findFirst() {
	current=head;
}
/** Returns true if the list has no elements. */
public boolean empty() {
	return head==null;
}
/** Always returns false: a linked list never becomes full. */
public boolean full() {
	return false;
}
/**
 * Inserts e right after current and makes it the new current.
 * In an empty list, e becomes the head. Runs in O(1).
 */
public void insert(T e) {
	Node<T>temp=new Node<T>(e);
	if (empty()) {
		head=current=temp;
		return;
	}
	temp.next=current.next;
	current.next =temp;
	current=temp;
}
/** Returns the element stored at current. */
public T retrieve () {
	return current.data;
}
/**
 * Removes the element at current.
 * Walks from head to find the node before current, so it runs in O(n).
 * Afterwards current moves to the next node, or back to head if the removed node was the last one.
 */
public void remove() {
	if (current==head) {
		head=head.next;
	} else {
		Node<T>p=head;
		while(p.next!=current)
			p=p.next;
		p.next=current.next;
	}
	if (current.next==null)
		current=head;
	else
		current=current.next;
}
/** Returns true if current is the last node of the list. */
public boolean last() {
	return current.next==null;
}
}
