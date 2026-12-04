/**
 * BSTNode - one node of a generic Binary Search Tree.
 * Holds the key, the data, and the two subtrees.
 */
public class BSTNode<K extends Comparable<K>, T> {

    K key;
    T data;
    BSTNode<K, T> left;
    BSTNode<K, T> right;

    public BSTNode() {
        this.key = null;
        this.data = null;
        this.left = null;
        this.right = null;
    }

    public BSTNode(K key, T data) {
        this.key = key;
        this.data = data;
        this.left = null;
        this.right = null;
    }
}
