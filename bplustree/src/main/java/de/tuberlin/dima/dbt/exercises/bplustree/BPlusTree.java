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


    ///// Implement these methods

    private LeafNode findLeafNode(Integer key, Node node,
                                  Deque<InnerNode> parents) {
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
            for (int i=0; i<keysInNode.length; i++) {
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
            for (int i=0; i< keysInNode.length && keysInNode[i] != null; i++) {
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

    /**
     * Traverse the B+ tree to find the leaf that should contain the key.
     * Manipulate the leaf (lookup the value, insert the key/value pair, or delete the key/value pair).
     * Propagate changes up the tree if necessary.
     *
     * Any node
     * Insert key i into full node N with capacity n (n is always even).
     * Virtually insert the key—the node now has n+1 keys (odd number).
     * Split the node:
     * First n/2 keys → left node
     * Last n/2 keys → right node
     * Middle key m → parent node
     * The resulting tree maintains the B+ tree property: all keys in child nodes are sorted, and keys in the left child are less than the parent key, while keys in the right child are greater than or equal to it.
     * Special handling for leaves
     * The B+ tree requires that every key exists in a leaf node.
     * Therefore, the middle key m is also inserted as the first key in the right leaf (duplicated).
     */

    private void insertIntoLeafNode(Integer key, String value,
                                    LeafNode node, Deque<InnerNode> parents) {
        // TODO: insert value into leaf node (and propagate changes up)
        if (hasFreePlace(node)) {
            insertAndSortArraysInLeafNode(key, value, node);
        } else {
            Integer[] virtualKeysArray = Arrays.copyOf(node.getKeys(), capacity + 1);
            String[] virtualStringArray = Arrays.copyOf(node.getValues(), capacity + 1);

            // First we simply insert the new values into the intermediate virtual leaf arrays (bigger by one slot)
            insertAndSortArraysInLeafNode(key, value,virtualKeysArray, virtualStringArray);

            int mid = capacity / 2;

            // Perform a split
            // First n/2 keys → left node

            node.setKeys(Arrays.copyOfRange(virtualKeysArray, 0, mid));
            node.setValues(Arrays.copyOfRange(virtualStringArray, 0, mid));

            // Last n/2 keys → right node
            LeafNode right  = new LeafNode(capacity);
            right.setKeys(Arrays.copyOfRange(virtualKeysArray, mid, capacity + 1));
            right.setValues(Arrays.copyOfRange(virtualStringArray, mid, capacity + 1));


            // Middle key m → parent node
            propagateChanges(virtualKeysArray[mid], node, right, parents);
        }

    }

    private void propagateChanges(Integer key, Node left, Node newChild, Deque<InnerNode> parents) {
        if (parents.isEmpty()) {
            root = new InnerNode(
                    new Integer[] {key},
                    new Node[] {left, newChild},
                    capacity);
            return;
        }


        InnerNode node = parents.pop();

        if (hasFreePlace(node)) {
            insertAndSortArrayInInnerNode(key, newChild, node);
        } else{
            Integer[] virtualKeysArray = Arrays.copyOf(node.getKeys(), capacity + 1);
            Node[] virtualChildrenArray = Arrays.copyOf(node.getChildren(), capacity + 2);

            // First we simply insert the new values into the intermediate virtual arrays (bigger by one slot)
            insertAndSortArrayInInnerNode(key, newChild, virtualKeysArray, virtualChildrenArray);

            int mid = capacity / 2;

            // Perform a split
            // First n/2 keys → left node
            node.setKeys(Arrays.copyOfRange(virtualKeysArray, 0, mid));
            node.setChildren(Arrays.copyOfRange(virtualChildrenArray, 0, mid+1));

            // Last n/2 keys → right node
            // The middle key is not kept, it simply moves up
            InnerNode right  = new InnerNode(capacity);
            right.setKeys(Arrays.copyOfRange(virtualKeysArray, mid+1, capacity + 1));
            right.setChildren(Arrays.copyOfRange(virtualChildrenArray, mid+1, capacity + 2));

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
        int numKeys = Arrays.asList(keys).indexOf(null);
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
        int numKeys = Arrays.asList(keys).indexOf(null);
        int pos = 0;

        // Find a position where key should be inserted:
        while (pos < numKeys && keys[pos] < key) pos++;

        // Make space for the new key by moving the remaining part of array by one spot:
        System.arraycopy(keys, pos, keys, pos + 1, numKeys - pos);
        System.arraycopy(children, pos + 1, children, pos + 2, numKeys-pos);

        // Insert new values
        keys[pos] = key;
        children[pos + 1] = child;
    }


    private String deleteFromLeafNode(Integer key, LeafNode node,
                                      Deque<InnerNode> parents) {
        // TODO: delete value from leaf node (and propagate changes up)
        return null;
    }

    ///// Public API
    ///// These can be left unchanged

    /**
     * Lookup the value stored under the given key.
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
     * @return The original value, or {null} if the key does not exist.
     */
    public String delete(Integer key) {
        Deque<InnerNode> parents = new LinkedList<>();
        LeafNode leafNode = findLeafNode(key, root, parents);
        return deleteFromLeafNode(key, leafNode, parents);
    }

    ///// Leave these methods unchanged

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
