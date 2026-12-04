/**
 * BST - the generic Binary Search Tree of Phase 2.
 *
 * Keys are unique and are compared only with compareTo, never with <, > or ==.
 * The number of keys is kept in a field, so size() is O(1).
 * n is the number of keys, h the height.
 */
public class BST<K extends Comparable<K>, T> implements IBST<K, T> {

    private BSTNode<K, T> root;      // null when the tree is empty
    private BSTNode<K, T> current;   // set by a successful findKey or insert
    private int size;                // maintained by insert and removeKey

    public BST() {
        this.root = null;
        this.current = null;
        this.size = 0;
    }

    public boolean empty() {
        return root == null;
    }

    public int size() {
        return size;
    }

    /** Walks down from the root; on a hit the node found becomes current. */
    public boolean findKey(K key) {
        BSTNode<K, T> node = root;
        while (node != null) {
            int c = key.compareTo(node.key);
            if (c == 0) {
                current = node;
                return true;
            }
            if (c < 0) {
                node = node.left;
            } else {
                node = node.right;
            }
        }
        return false;
    }

    public T retrieve() {
        if (current == null) {
            return null;
        }
        return current.data;
    }

    /** Inserts at the leaf position of the key. No change if the key already exists. */
    public boolean insert(K key, T data) {
        if (root == null) {
            root = new BSTNode<K, T>(key, data);
            current = root;
            size++;
            return true;
        }
        BSTNode<K, T> node = root;
        while (true) {
            int c = key.compareTo(node.key);
            if (c == 0) {
                return false;
            }
            if (c < 0) {
                if (node.left == null) {
                    node.left = new BSTNode<K, T>(key, data);
                    current = node.left;
                    size++;
                    return true;
                }
                node = node.left;
            } else {
                if (node.right == null) {
                    node.right = new BSTNode<K, T>(key, data);
                    current = node.right;
                    size++;
                    return true;
                }
                node = node.right;
            }
        }
    }

    /**
     * Removes the key. A node with two children is replaced by the smallest key
     * of its right subtree, and that node is deleted instead.
     */
    public boolean removeKey(K key) {
        BSTNode<K, T> parent = null;
        BSTNode<K, T> node = root;

        // Find the node, remembering its parent.
        while (node != null) {
            int c = key.compareTo(node.key);
            if (c == 0) {
                break;
            }
            parent = node;
            if (c < 0) {
                node = node.left;
            } else {
                node = node.right;
            }
        }
        if (node == null) {
            return false;
        }

        // Two children: copy the smallest key of the right subtree into this
        // node, then delete that node instead. It has at most a right child.
        if (node.left != null && node.right != null) {
            BSTNode<K, T> succParent = node;
            BSTNode<K, T> succ = node.right;
            while (succ.left != null) {
                succParent = succ;
                succ = succ.left;
            }
            node.key = succ.key;
            node.data = succ.data;
            parent = succParent;
            node = succ;
        }

        // The node to unlink now has at most one child.
        BSTNode<K, T> child;
        if (node.left != null) {
            child = node.left;
        } else {
            child = node.right;
        }

        if (parent == null) {
            root = child;
        } else if (parent.left == node) {
            parent.left = child;
        } else {
            parent.right = child;
        }

        size--;
        current = null;
        return true;
    }

    public LinkedList<T> inOrder() {
        LinkedList<T> out = new LinkedList<T>();
        inOrder(root, out);
        return out;
    }

    private void inOrder(BSTNode<K, T> node, LinkedList<T> out) {
        if (node == null) {
            return;
        }
        inOrder(node.left, out);
        out.insert(node.data);            // insert after current, so order is kept
        inOrder(node.right, out);
    }

    public LinkedList<T> rangeSearch(K low, K high) {
        LinkedList<T> out = new LinkedList<T>();
        rangeSearch(root, low, high, out);
        return out;
    }

    /** Visits only the subtrees that can hold a key in [low, high]. */
    private void rangeSearch(BSTNode<K, T> node, K low, K high, LinkedList<T> out) {
        if (node == null) {
            return;
        }
        int cLow = low.compareTo(node.key);
        int cHigh = high.compareTo(node.key);

        // Go left only if a key >= low can be there.
        if (cLow < 0) {
            rangeSearch(node.left, low, high, out);
        }
        // Take this node if low <= key <= high.
        if (cLow <= 0 && cHigh >= 0) {
            out.insert(node.data);
        }
        // Go right only if a key <= high can be there.
        if (cHigh > 0) {
            rangeSearch(node.right, low, high, out);
        }
    }

    /** Number of nodes on the longest root-to-leaf path, 0 for an empty tree. */
    public int height() {
        return height(root);
    }

    private int height(BSTNode<K, T> node) {
        if (node == null) {
            return 0;
        }
        int left = height(node.left);
        int right = height(node.right);
        if (left > right) {
            return 1 + left;
        } else {
            return 1 + right;
        }
    }

    /** Nodes visited by a search for the key. Changes neither the tree nor current. */
    public int nbKeyComp(K key) {
        int visited = 0;
        BSTNode<K, T> node = root;
        while (node != null) {
            visited++;
            int c = key.compareTo(node.key);
            if (c == 0) {
                return visited;
            }
            if (c < 0) {
                node = node.left;
            } else {
                node = node.right;
            }
        }
        return visited;
    }
}