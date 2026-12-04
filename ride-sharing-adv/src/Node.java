
public class Node <T>{
T data;
Node<T> next;
/** Creates an empty node: no data and no next node. */
public Node(){
	next=null;data=null;
}
/** Creates a node that holds the given data, with no next node yet. */
public Node(T data) {
	next=null; this.data=data;
}

}
