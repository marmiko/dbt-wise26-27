package de.tuberlin.dima.dbt.exercises.bplustree;

import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedList;
import java.util.Objects;

/**
 * Implementation of a B+ tree.
 * <p>
 * The capacity of the tree is given by the capacity argument to the
 * constructor. Each node has at least {capacity/2} and at most {capacity} many
 * keys. The values are strings and are stored at the leaves of the tree.
 * <p>
 * For each inner node, the following conditions hold:
 * <p>
 * {pre}
 * Integer[] keys = innerNode.getKeys();
 * Node[] children = innerNode.getChildren();
 * {pre}
 * <p>
 * - All keys in {children[i].getKeys()} are smaller than {keys[i]}.
 * - All keys in {children[j].getKeys()} are greater or equal than {keys[i]}
 * if j > i.
 */
public class BPlusTree {


    /// // Implement these methods

    private LeafNode findLeafNode(Integer key, Node node, Deque<InnerNode> parents) {
        if (node instanceof LeafNode) {
            return (LeafNode) node;
        } else {
            InnerNode innerNode = (InnerNode) node;
            if (parents != null) {
                parents.push(innerNode);
            }

            final Node[] children = ((InnerNode) node).getChildren();

            if (children == null) {
                return null;
            }

            final Integer[] keysInNode = node.getKeys();

            int index = 0;
            for (int i = 0; i < keysInNode.length; i++) {
                Integer currentKey = keysInNode[index];

                if (currentKey == null) {
                    break;
                }

                if (key < currentKey) {
                    return findLeafNode(key, children[index], parents);
                }

                index++;

            }

            return findLeafNode(key, children[index], parents);
        }
    }

    private String lookupInLeafNode(Integer key, LeafNode node) {
        if (node == null) {
            return null;
        }

        final String[] valuesInNode = node.getValues();
        final Integer[] keysInNode = node.getKeys();
        if (keysInNode != null) {
            for (int i = 0; i < keysInNode.length && keysInNode[i] != null; i++) {
                if (keysInNode[i] > key) {
                    return null;
                }

                if (Objects.equals(keysInNode[i], key)) {
                    return valuesInNode[i];
                }
            }
        }

        return null;
    }

    private void insertIntoLeafNode(Integer key, String value, LeafNode node, Deque<InnerNode> parents) {
        if (hasFreePlace(node)) {
            insertAndSortArraysInLeafNode(key, value, node);
        } else {
            Integer[] virtualKeysArray = Arrays.copyOf(node.getKeys(), capacity + 1);
            String[] virtualStringArray = Arrays.copyOf(node.getValues(), capacity + 1);

            // First we simply insert the new values into the intermediate virtual leaf arrays (bigger by one slot)
            insertAndSortArraysInLeafNode(key, value, virtualKeysArray, virtualStringArray);

            int mid = capacity / 2;

            // Perform a split
            // First n/2 keys → left node
            node.setKeys(Arrays.copyOfRange(virtualKeysArray, 0, mid));
            node.setValues(Arrays.copyOfRange(virtualStringArray, 0, mid));

            // Last n/2 keys → right node
            LeafNode right = new LeafNode(capacity);
            right.setKeys(Arrays.copyOfRange(virtualKeysArray, mid, capacity + 1));
            right.setValues(Arrays.copyOfRange(virtualStringArray, mid, capacity + 1));


            // Middle key m → parent node
            propagateChanges(virtualKeysArray[mid], node, right, parents);
        }

    }

    private void propagateChanges(Integer key, Node left, Node newChild, Deque<InnerNode> parents) {
        if (parents.isEmpty()) {
            root = new InnerNode(new Integer[]{key}, new Node[]{left, newChild}, capacity);
            return;
        }

        InnerNode node = parents.pop();

        if (hasFreePlace(node)) {
            insertAndSortArrayInInnerNode(key, newChild, node);
        } else {
            Integer[] virtualKeysArray = Arrays.copyOf(node.getKeys(), capacity + 1);
            Node[] virtualChildrenArray = Arrays.copyOf(node.getChildren(), capacity + 2);

            // First we simply insert the new values into the intermediate virtual arrays (bigger by one slot)
            insertAndSortArrayInInnerNode(key, newChild, virtualKeysArray, virtualChildrenArray);

            int mid = capacity / 2;

            // Perform a split
            // First n/2 keys → left node
            node.setKeys(Arrays.copyOfRange(virtualKeysArray, 0, mid));
            node.setChildren(Arrays.copyOfRange(virtualChildrenArray, 0, mid + 1));

            // Last n/2 keys → right node
            // The middle key is not kept, it simply moves up
            InnerNode right = new InnerNode(capacity);
            right.setKeys(Arrays.copyOfRange(virtualKeysArray, mid + 1, capacity + 1));
            right.setChildren(Arrays.copyOfRange(virtualChildrenArray, mid + 1, capacity + 2));

            propagateChanges(virtualKeysArray[mid], node, right, parents);
        }
    }

    private boolean hasFreePlace(Node node) {
        return Arrays.stream(node.getKeys()).anyMatch(Objects::isNull);
    }


    private void insertAndSortArraysInLeafNode(Integer key, String value, LeafNode nodeToInsert) {
        Integer[] keys = nodeToInsert.getKeys();
        String[] values = nodeToInsert.getValues();

        insertAndSortArraysInLeafNode(key, value, keys, values);
    }

    private void insertAndSortArraysInLeafNode(Integer key, String value, Integer[] keys, String[] values) {
        int numKeys = countNonNullKeys(keys);
        int pos = 0;

        // Find a position where key should be inserted:
        while (pos < numKeys && keys[pos] < key) pos++;

        // Make space for the new key by moving the remaining part of array by one spot:
        System.arraycopy(keys, pos, keys, pos + 1, numKeys - pos);
        System.arraycopy(values, pos, values, pos + 1, numKeys - pos);

        // Insert new values
        keys[pos] = key;
        values[pos] = value;
    }

    private void insertAndSortArrayInInnerNode(Integer key, Node child, InnerNode nodeToInsert) {
        Integer[] keys = nodeToInsert.getKeys();
        Node[] children = nodeToInsert.getChildren();

        insertAndSortArrayInInnerNode(key, child, keys, children);
    }

    private void insertAndSortArrayInInnerNode(Integer key, Node child, Integer[] keys, Node[] children) {
        int numKeys = countNonNullKeys(keys);
        int pos = 0;

        // Find a position where key should be inserted:
        while (pos < numKeys && keys[pos] < key) pos++;

        // Make space for the new key by moving the remaining part of array by one spot:
        System.arraycopy(keys, pos, keys, pos + 1, numKeys - pos);
        System.arraycopy(children, pos + 1, children, pos + 2, numKeys - pos);

        // Insert new values
        keys[pos] = key;
        children[pos + 1] = child;
    }

    private int countNonNullKeys(Integer[] keys) {
        int n = Arrays.asList(keys).indexOf(null);
        return n == -1 ? keys.length : n;
    }


    /***
     * Stealing and merging during deletion
     * When a node has fewer than capacity/2 keys after deletion, restore balance in this order:
     *
     * Try to steal from left sibling
     * Try to steal from right sibling
     * Try to merge with right sibling
     * Merge with left sibling
     * Important: Your solution only needs to support deletion in B+ trees with height ≤ 2 (as defined in lecture). Taller trees may require key rotations after deletion, which you do not need to implement.
     *
     * Note: Siblings are nodes that share a common parent node.
     *
     * Deletion Algorithm Details
     * After deleting key i from node N with capacity n:
     *
     * If the node has fewer than n/2 keys, it is underfilled (remember, n is even).
     * Stealing from siblings:
     *
     * From left sibling: Replace the parent key with the moved key.
     * From right sibling: If the parent key ≤ the moved key, replace the parent key with the smallest key in the right sibling.
     * Merging with siblings:
     *
     * With right sibling: Remove the appropriate key from the parent node to maintain B+ tree properties.
     * With left sibling: Remove the appropriate key from the parent node to maintain B+ tree properties.
     */
    private String deleteFromLeafNode(Integer key, LeafNode node, Deque<InnerNode> parents) {
        Integer[] keysInNode = node.getKeys();
        String[] valuesInNode = node.getValues();

        int numKeys = countNonNullKeys(keysInNode);
        int posToRemove = Arrays.asList(keysInNode).indexOf(key);

        // If key doesn't exist in the leaf, do nothing and return null
        if (posToRemove == -1) {
            return null;
        }

        final String valueToRemove = valuesInNode[posToRemove];

        // Delete the key and shift keys and values by one spot if the removed key wasn't at the end
        System.arraycopy(keysInNode, posToRemove + 1, keysInNode, posToRemove, numKeys - posToRemove - 1);
        System.arraycopy(valuesInNode, posToRemove + 1, valuesInNode, posToRemove, numKeys - posToRemove - 1);
        keysInNode[numKeys - 1] = null;
        valuesInNode[numKeys - 1] = null;
        numKeys--;

        // Check if the leaf is too empty now
        if (numKeys < capacity / 2 && !parents.isEmpty()) {
            InnerNode parent = parents.pop();
            Node[] siblings = parent.getChildren();

            int indexOfNode = Arrays.asList(siblings).indexOf(node);
            int indexToSteal;
            Integer[] keysInSibling;
            String[] valuesInSibling;

            // Try to steal from the left sibling first if it exists
            LeafNode leftSibling = indexOfNode - 1 >= 0 ? (LeafNode) siblings[indexOfNode - 1] : null;

            if (leftSibling != null && canStealFromNode(leftSibling)) {
                keysInSibling = leftSibling.getKeys();
                valuesInSibling = leftSibling.getValues();

                indexToSteal = countNonNullKeys(keysInSibling) - 1;
                Integer keyToSteal = keysInSibling[indexToSteal];
                String valueToSteal = valuesInSibling[indexToSteal];

                leftSibling.getKeys()[indexToSteal] = null;
                leftSibling.getValues()[indexToSteal] = null;

                insertAndSortArraysInLeafNode(keyToSteal, valueToSteal, node);
                int indexInParent = Arrays.asList(siblings).indexOf(node) - 1;
                parent.getKeys()[indexInParent] = keyToSteal;

                return valueToRemove;
            }

            // Try to steal from the right sibling

            LeafNode rightSibling = indexOfNode + 1 < siblings.length ? (LeafNode) siblings[indexOfNode + 1] : null;


            // Try to steal from the right sibling
            if (rightSibling != null && canStealFromNode(rightSibling)) {

            }


        }


        return valueToRemove;
    }

    private boolean canStealFromNode(Node node) {
        int numKeys = countNonNullKeys(node.getKeys());
        return numKeys - 1 >= capacity / 2;
    }

    ///// Public API
    ///// These can be left unchanged

    /**
     * Lookup the value stored under the given key.
     *
     * @return The stored value, or {null} if the key does not exist.
     */
    public String lookup(Integer key) {
        LeafNode leafNode = findLeafNode(key, root);
        return lookupInLeafNode(key, leafNode);
    }

    /**
     * Insert the key/value pair into the B+ tree.
     */
    public void insert(int key, String value) {
        Deque<InnerNode> parents = new LinkedList<>();
        LeafNode leafNode = findLeafNode(key, root, parents);
        insertIntoLeafNode(key, value, leafNode, parents);
    }

    /**
     * Delete the key/value pair from the B+ tree.
     *
     * @return The original value, or {null} if the key does not exist.
     */
    public String delete(Integer key) {
        Deque<InnerNode> parents = new LinkedList<>();
        LeafNode leafNode = findLeafNode(key, root, parents);
        return deleteFromLeafNode(key, leafNode, parents);
    }

    /// // Leave these methods unchanged

    private int capacity = 0;

    private Node root;

    public BPlusTree(int capacity) {
        this(new LeafNode(capacity), capacity);
    }

    public BPlusTree(Node root, int capacity) {
        assert capacity % 2 == 0;
        this.capacity = capacity;
        this.root = root;
    }

    public Node rootNode() {
        return root;
    }

    public String toString() {
        return new BPlusTreePrinter(this).toString();
    }

    private LeafNode findLeafNode(Integer key, Node node) {
        return findLeafNode(key, node, null);
    }

}
