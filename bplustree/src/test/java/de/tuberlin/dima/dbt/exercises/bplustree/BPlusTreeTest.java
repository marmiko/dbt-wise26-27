package de.tuberlin.dima.dbt.exercises.bplustree;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static de.tuberlin.dima.dbt.grading.bplustree.BPlusTreeMatcher.isTree;
import static de.tuberlin.dima.dbt.exercises.bplustree.BPlusTreeUtilities.*;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

public class BPlusTreeTest {

    // fail each test after 1 second
    @Rule
    public Timeout globalTimeout = new Timeout(1000000000);

    private BPlusTree tree;

    /// // Lookup tests

    @Test
    public void findKeyInLeaf() {
        // given
        tree = newTree(newLeaf(keys(1, 2, 3), values("a", "b", "c")));
        // when
        String value = tree.lookup(2);
        // then
        assertThat(value, is("b"));
    }

    @Test
    public void findNoKeyInLeaf() {
        // given
        tree = newTree(newLeaf(keys(1, 3), values("a", "c")));
        // when
        String value = tree.lookup(2);
        // then
        assertThat(value, is(nullValue()));
    }

    @Test
    public void findKeyInChild() {
        // given
        tree = newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4), values("c", "d")))));
        // when
        String value = tree.lookup(1);
        // then
        assertThat(value, is("a"));
    }

    @Test
    public void findNoKeyInChild() {
        // given
        tree = newTree(newNode(keys(3), nodes(newLeaf(keys(1, 3), values("a", "c")), newLeaf(keys(5, 7), values("e", "g")))));
        // when
        String value = tree.lookup(6);
        // then
        assertThat(value, is(nullValue()));
    }

    @Test
    public void lookupInEmptyTree() {
        tree = newEmptyTree();
        assertThat(tree.lookup(1), is(nullValue()));          // currently NPE
    }

    @Test
    public void lookupKeyLargerThanAllInPartialLeaf() {
        tree = newTree(newLeaf(keys(1, 3), values("a", "c")));
        assertThat(tree.lookup(5), is(nullValue()));          // currently NPE
    }

    @Test
    public void lookupKeySmallerThanAllInLeaf() {
        tree = newTree(newLeaf(keys(5, 7), values("e", "g")));
        assertThat(tree.lookup(1), is(nullValue()));
    }

    @Test
    public void lookupFirstAndLastKeyInFullLeaf() {
        tree = newTree(newLeaf(keys(1, 2, 3, 4), values("a", "b", "c", "d")));
        assertThat(tree.lookup(1), is("a"));
        assertThat(tree.lookup(4), is("d"));
        assertThat(tree.lookup(5), is(nullValue()));          // past the last key in a full leaf
    }

    @Test
    public void lookupLargeKeysUsesEqualsNotIdentity() {
        // Integers above 127 aren't cached, so this catches a regression to ==
        tree = newTree(newLeaf(keys(1000, 2000), values("x", "y")));
        assertThat(tree.lookup(1000), is("x"));
        assertThat(tree.lookup(2000), is("y"));
    }

    @Test
    public void lookupNegativeAndExtremeKeys() {
        tree = newTree(newNode(keys(0), nodes(newLeaf(keys(Integer.MIN_VALUE, -3), values("min", "m3")), newLeaf(keys(0, Integer.MAX_VALUE), values("zero", "max")))));
        assertThat(tree.lookup(Integer.MIN_VALUE), is("min"));
        assertThat(tree.lookup(-3), is("m3"));
        assertThat(tree.lookup(0), is("zero"));                // the separator itself goes right
        assertThat(tree.lookup(Integer.MAX_VALUE), is("max"));
        assertThat(tree.lookup(-1), is(nullValue()));
    }

    /// // Insertion tests

    @Test
    public void insertIntoLeaf() {
        // given
        tree = newTree(newLeaf(keys(1, 3), values("a", "c")));
        // when
        tree.insert(2, "b");
        // then
        assertThat(tree, isTree(newTree(newLeaf(keys(1, 2, 3), values("a", "b", "c")))));
    }

    @Test
    public void splitLeafs() {
        // given
        tree = newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4, 5, 6), values("c", "d", "e", "f")))));
        // when
        tree.insert(7, "g");
        // then
        assertThat(tree, isTree(newTree(newNode(keys(3, 5), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4), values("c", "d")), newLeaf(keys(5, 6, 7), values("e", "f", "g")))))));
    }

    @Test
    public void splitLeafAndFullParentRightmost() {
        // given: root is full (4 keys, 5 children); the rightmost leaf is full
        tree = newTree(newNode(keys(3, 5, 7, 9), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4), values("c", "d")), newLeaf(keys(5, 6), values("e", "f")), newLeaf(keys(7, 8), values("g", "h")), newLeaf(keys(9, 10, 11, 12), values("i", "j", "k", "l")))));
        // when
        tree.insert(13, "m");
        // then: the leaf splits (11 goes up), the root overflows and splits (7 moves up to a new root)
        assertThat(tree, isTree(newTree(newNode(keys(7), nodes(newNode(keys(3, 5), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4), values("c", "d")), newLeaf(keys(5, 6), values("e", "f")))), newNode(keys(9, 11), nodes(newLeaf(keys(7, 8), values("g", "h")), newLeaf(keys(9, 10), values("i", "j")), newLeaf(keys(11, 12, 13), values("k", "l", "m")))))))));
    }

    @Test
    public void splitLeafAndFullParentMiddleChild() {
        // given: root is full; the second leaf is full
        tree = newTree(newNode(keys(10, 20, 30, 40), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(10, 11, 12, 13), values("k10", "k11", "k12", "k13")), newLeaf(keys(20, 21), values("k20", "k21")), newLeaf(keys(30, 31), values("k30", "k31")), newLeaf(keys(40, 41), values("k40", "k41")))));
        // when
        tree.insert(14, "k14");
        // then: the leaf splits (12 goes up next to 10), the root overflows to [10, 12, 20, 30, 40],
        // and 20 moves up to a new root
        assertThat(tree, isTree(newTree(newNode(keys(20), nodes(newNode(keys(10, 12), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(10, 11), values("k10", "k11")), newLeaf(keys(12, 13, 14), values("k12", "k13", "k14")))), newNode(keys(30, 40), nodes(newLeaf(keys(20, 21), values("k20", "k21")), newLeaf(keys(30, 31), values("k30", "k31")), newLeaf(keys(40, 41), values("k40", "k41")))))))));
        // the new tree must still route lookups correctly
        assertThat(tree.lookup(14), is("k14"));
        assertThat(tree.lookup(20), is("k20"));
        assertThat(tree.lookup(1), is("a"));
    }

    private static int checkNode(Node node, Integer lo, Integer hi, boolean isRoot, int capacity) {
        Integer[] k = node.getKeys();
        int n = 0;
        while (n < k.length && k[n] != null) n++;
        for (int i = n; i < k.length; i++) assertNull("gap in keys", k[i]);
        if (!isRoot) assertTrue("underfull node " + Arrays.toString(k), n >= capacity / 2);
        for (int i = 0; i < n; i++) {
            if (i > 0) assertTrue("unsorted " + Arrays.toString(k), k[i - 1] < k[i]);
            if (lo != null) assertTrue("key " + k[i] + " below bound " + lo, k[i] >= lo);
            if (hi != null) assertTrue("key " + k[i] + " not below bound " + hi, k[i] < hi);
        }
        if (node instanceof LeafNode) return 1;
        Node[] c = ((InnerNode) node).getChildren();
        int depth = -1;
        for (int i = 0; i <= n; i++) {
            assertNotNull("missing child " + i, c[i]);
            int d = checkNode(c[i], i == 0 ? lo : k[i - 1], i == n ? hi : k[i], false, capacity);
            if (depth == -1) depth = d;
            else assertEquals("unbalanced", depth, d);
        }
        for (int i = n + 1; i < c.length; i++) assertNull("extra child " + i, c[i]);
        return depth + 1;
    }

    private static void assertValidTree(BPlusTree t, int capacity) {
        checkNode(t.rootNode(), null, null, true, capacity);
    }

    @Test
    public void randomInsertOrderKeepsInvariantsAndLookups() {
        List<Integer> ks = new ArrayList<>();
        for (int i = 1; i <= 200; i++) ks.add(i);
        Collections.shuffle(ks, new Random(42));     // fixed seed, so failures are reproducible
        tree = newEmptyTree();
        for (int k : ks) tree.insert(k, "v" + k);
        assertValidTree(tree, CAPACITY);
        for (int k = 1; k <= 200; k++) assertThat("key " + k, tree.lookup(k), is("v" + k));
        assertThat(tree.lookup(0), is(nullValue()));
        assertThat(tree.lookup(201), is(nullValue()));
    }

    @Test
    public void descendingInsertsCapacitySixKeepInvariants() {
        tree = newEmptyTree(6);
        for (int k = 300; k >= 1; k--) tree.insert(k, "v" + k);
        assertValidTree(tree, 6);
        for (int k = 1; k <= 300; k++) assertThat(tree.lookup(k), is("v" + k));
    }

    @Test
    public void ascendingInsertsFromEmptySplitRootLeaf() {
        tree = newEmptyTree();
        for (int k = 1; k <= 5; k++) tree.insert(k, "v" + k);
        assertThat(tree, isTree(newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("v1", "v2")), newLeaf(keys(3, 4, 5), values("v3", "v4", "v5")))))));
    }

    @Test
    public void descendingInsertsGiveSameTreeAsAscending() {
        // the virtual array is [1, 2, 3, 4, 5] either way, so the split is identical
        tree = newEmptyTree();
        for (int k = 5; k >= 1; k--) tree.insert(k, "v" + k);
        assertThat(tree, isTree(newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("v1", "v2")), newLeaf(keys(3, 4, 5), values("v3", "v4", "v5")))))));
    }

    @Test
    public void insertedKeyBecomesTheSeparator() {
        tree = newTree(newLeaf(keys(1, 2, 4, 5), values("a", "b", "d", "e")));
        tree.insert(3, "c");
        assertThat(tree, isTree(newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4, 5), values("c", "d", "e")))))));
    }

    @Test
    public void insertNewMinimumIntoFullLeftmostLeaf() {
        tree = newTree(newNode(keys(5), nodes(newLeaf(keys(1, 2, 3, 4), values("a", "b", "c", "d")), newLeaf(keys(5, 6), values("e", "f")))));
        tree.insert(0, "z");
        assertThat(tree, isTree(newTree(newNode(keys(2, 5), nodes(newLeaf(keys(0, 1), values("z", "a")), newLeaf(keys(2, 3, 4), values("b", "c", "d")), newLeaf(keys(5, 6), values("e", "f")))))));
    }

    @Test
    public void insertKeyEqualToStaleSeparatorGoesRight() {
        // separator 3 has no matching key in any leaf, e.g. after a delete
        tree = newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(4, 5), values("d", "e")))));
        tree.insert(3, "c");
        assertThat(tree, isTree(newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4, 5), values("c", "d", "e")))))));
    }

    @Test
    public void splitLeftmostLeafIntoFullRootNegativeKeys() {
        // the new separator goes to position 0 of a full root, which then splits
        tree = newTree(newNode(keys(3, 5, 7, 9), nodes(newLeaf(keys(-1, 0, 1, 2), values("m1", "z", "a", "b")), newLeaf(keys(3, 4), values("c", "d")), newLeaf(keys(5, 6), values("e", "f")), newLeaf(keys(7, 8), values("g", "h")), newLeaf(keys(9, 10), values("i", "j")))));
        tree.insert(-2, "m2");
        assertThat(tree, isTree(newTree(newNode(keys(5), nodes(newNode(keys(0, 3), nodes(newLeaf(keys(-2, -1), values("m2", "m1")), newLeaf(keys(0, 1, 2), values("z", "a", "b")), newLeaf(keys(3, 4), values("c", "d")))), newNode(keys(7, 9), nodes(newLeaf(keys(5, 6), values("e", "f")), newLeaf(keys(7, 8), values("g", "h")), newLeaf(keys(9, 10), values("i", "j")))))))));
    }

    @Test
    public void capacityTwoCascadingSplits() {
        // the smallest legal capacity: 1 key minimum, and every second insert splits
        int c = 2;
        tree = newEmptyTree(c);
        for (int k = 1; k <= 5; k++) tree.insert(k, "v" + k);
        assertThat(tree, isTree(newTree(newNode(keys(3), nodes(newNode(keys(2), nodes(newLeaf(keys(1), values("v1"), c), newLeaf(keys(2), values("v2"), c)), c), newNode(keys(4), nodes(newLeaf(keys(3), values("v3"), c), newLeaf(keys(4, 5), values("v4", "v5"), c)), c)), c), c)));
    }

    /// // Deletion tests

    @Test
    public void deleteFromLeaf() {
        // given
        tree = newTree(newLeaf(keys(1, 2, 3), values("a", "b", "c")));
        // when
        String value = tree.delete(2);
        // then
        assertThat(value, is("b"));
        assertThat(tree, isTree(newTree(newLeaf(keys(1, 3), values("a", "c")))));
    }

    @Test
    public void deleteFromChild() {
        // given
        tree = newTree(newNode(keys(4), nodes(newLeaf(keys(1, 2, 3), values("a", "b", "c")), newLeaf(keys(4, 5), values("d", "e")))));
        // when
        String value = tree.delete(1);
        // then
        assertThat(value, is("a"));
        assertThat(tree, isTree(newTree(newNode(keys(4), nodes(newLeaf(keys(2, 3), values("b", "c")), newLeaf(keys(4, 5), values("d", "e")))))));
    }

    @Test
    public void deleteFromChildStealFromSibling() {
        // given
        tree = newTree(newNode(keys(3), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4, 5), values("c", "d", "e")))));
        // when
        String value = tree.delete(1);
        // then
        assertThat(value, is("a"));
        assertThat(tree, isTree(newTree(newNode(keys(4), nodes(newLeaf(keys(2, 3), values("b", "c")), newLeaf(keys(4, 5), values("d", "e")))))));

    }

    @Test
    public void deleteFromChildStealFromLeftSibling() {
        // given: the right leaf has the minimum; the left sibling has a key to spare
        tree = newTree(newNode(keys(4), nodes(
                newLeaf(keys(1, 2, 3), values("a", "b", "c")),
                newLeaf(keys(4, 5), values("d", "e")))));
        // when: the right leaf underflows to [4]
        String value = tree.delete(5);
        // then: 3 moves from the end of the left leaf to the front of the right leaf,
        // and the separator becomes the right leaf's new first key
        assertThat(value, is("e"));
        assertThat(tree, isTree(newTree(newNode(keys(3), nodes(
                newLeaf(keys(1, 2), values("a", "b")),
                newLeaf(keys(3, 4), values("c", "d")))))));
    }

    @Test
    public void deleteStealFromLeftUpdatesCorrectSeparator() {
        // given: three leaves; the rightmost underflows, and its left sibling is the middle leaf
        tree = newTree(newNode(keys(3, 6), nodes(
                newLeaf(keys(1, 2), values("a", "b")),
                newLeaf(keys(3, 4, 5), values("c", "d", "e")),
                newLeaf(keys(6, 7), values("f", "g")))));
        // when
        String value = tree.delete(7);
        // then: 5 moves right, and only the separator between those two leaves changes (6 → 5)
        assertThat(value, is("g"));
        assertThat(tree, isTree(newTree(newNode(keys(3, 5), nodes(
                newLeaf(keys(1, 2), values("a", "b")),
                newLeaf(keys(3, 4), values("c", "d")),
                newLeaf(keys(5, 6), values("e", "f")))))));
        assertThat(tree.lookup(5), is("e"));
        assertThat(tree.lookup(6), is("f"));
    }

    @Test
    public void deleteFromChildMergeWithSibling() {
        // given
        tree = newTree(newNode(keys(3, 5), nodes(newLeaf(keys(1, 2), values("a", "b")), newLeaf(keys(3, 4), values("c", "d")), newLeaf(keys(5, 6), values("e", "f")))));
        // when
        String value = tree.delete(2);
        // then
        assertThat(value, is("b"));
        assertThat(tree, isTree(newTree(newNode(keys(5), nodes(newLeaf(keys(1, 3, 4), values("a", "c", "d")), newLeaf(keys(5, 6), values("e", "f")))))));
    }

}
