package de.tuberlin.dima.dbt.exercises.bplustree;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

import static de.tuberlin.dima.dbt.grading.bplustree.BPlusTreeMatcher.isTree;
import static de.tuberlin.dima.dbt.exercises.bplustree.BPlusTreeUtilities.*;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.junit.Assert.assertThat;

public class BPlusTreeTest {

    // fail each test after 1 second
    @Rule
    public Timeout globalTimeout = new Timeout(1000);

    private BPlusTree tree;

    ///// Lookup tests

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
        tree = newTree(newNode(keys(3),
                               nodes(newLeaf(keys(1, 2), values("a", "b")),
                                     newLeaf(keys(3, 4), values("c", "d")))));
        // when
        String value = tree.lookup(1);
        // then
        assertThat(value, is("a"));
    }

    @Test
    public void findNoKeyInChild() {
        // given
        tree = newTree(newNode(keys(3),
                               nodes(newLeaf(keys(1, 3), values("a", "c")),
                                     newLeaf(keys(5, 7), values("e", "g")))));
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
        tree = newTree(newNode(keys(0),
                nodes(newLeaf(keys(Integer.MIN_VALUE, -3), values("min", "m3")),
                        newLeaf(keys(0, Integer.MAX_VALUE), values("zero", "max")))));
        assertThat(tree.lookup(Integer.MIN_VALUE), is("min"));
        assertThat(tree.lookup(-3), is("m3"));
        assertThat(tree.lookup(0), is("zero"));                // the separator itself goes right
        assertThat(tree.lookup(Integer.MAX_VALUE), is("max"));
        assertThat(tree.lookup(-1), is(nullValue()));
    }

    ///// Insertion tests

    @Test
    public void insertIntoLeaf() {
        // given
        tree = newTree(newLeaf(keys(1, 3), values("a", "c")));
        // when
        tree.insert(2, "b");
        // then
        assertThat(tree, isTree(
                newTree(newLeaf(keys(1, 2, 3), values("a", "b", "c")))));
    }

    @Test
    public void splitLeafs() {
        // given
        tree = newTree(newNode(keys(3),
                               nodes(newLeaf(keys(1, 2), values("a", "b")),
                                     newLeaf(keys(3, 4, 5, 6),
                                             values("c", "d", "e", "f")))));
        // when
        tree.insert(7, "g");
        // then
        assertThat(tree, isTree(newTree(newNode(
                keys(3, 5),
                nodes(newLeaf(keys(1, 2), values("a", "b")),
                      newLeaf(keys(3, 4), values("c", "d")),
                      newLeaf(keys(5, 6, 7), values("e", "f", "g")))))));
    }

    @Test
    public void splitLeafAndFullParentRightmost() {
        // given: root is full (4 keys, 5 children); the rightmost leaf is full
        tree = newTree(newNode(keys(3, 5, 7, 9),
                nodes(newLeaf(keys(1, 2), values("a", "b")),
                        newLeaf(keys(3, 4), values("c", "d")),
                        newLeaf(keys(5, 6), values("e", "f")),
                        newLeaf(keys(7, 8), values("g", "h")),
                        newLeaf(keys(9, 10, 11, 12), values("i", "j", "k", "l")))));
        // when
        tree.insert(13, "m");
        // then: the leaf splits (11 goes up), the root overflows and splits (7 moves up to a new root)
        assertThat(tree, isTree(newTree(newNode(keys(7), nodes(
                newNode(keys(3, 5), nodes(
                        newLeaf(keys(1, 2), values("a", "b")),
                        newLeaf(keys(3, 4), values("c", "d")),
                        newLeaf(keys(5, 6), values("e", "f")))),
                newNode(keys(9, 11), nodes(
                        newLeaf(keys(7, 8), values("g", "h")),
                        newLeaf(keys(9, 10), values("i", "j")),
                        newLeaf(keys(11, 12, 13), values("k", "l", "m")))))))));
    }

    @Test
    public void splitLeafAndFullParentMiddleChild() {
        // given: root is full; the second leaf is full
        tree = newTree(newNode(keys(10, 20, 30, 40),
                nodes(newLeaf(keys(1, 2), values("a", "b")),
                        newLeaf(keys(10, 11, 12, 13), values("k10", "k11", "k12", "k13")),
                        newLeaf(keys(20, 21), values("k20", "k21")),
                        newLeaf(keys(30, 31), values("k30", "k31")),
                        newLeaf(keys(40, 41), values("k40", "k41")))));
        // when
        tree.insert(14, "k14");
        // then: the leaf splits (12 goes up next to 10), the root overflows to [10, 12, 20, 30, 40],
        // and 20 moves up to a new root
        assertThat(tree, isTree(newTree(newNode(keys(20), nodes(
                newNode(keys(10, 12), nodes(
                        newLeaf(keys(1, 2), values("a", "b")),
                        newLeaf(keys(10, 11), values("k10", "k11")),
                        newLeaf(keys(12, 13, 14), values("k12", "k13", "k14")))),
                newNode(keys(30, 40), nodes(
                        newLeaf(keys(20, 21), values("k20", "k21")),
                        newLeaf(keys(30, 31), values("k30", "k31")),
                        newLeaf(keys(40, 41), values("k40", "k41")))))))));
        // the new tree must still route lookups correctly
        assertThat(tree.lookup(14), is("k14"));
        assertThat(tree.lookup(20), is("k20"));
        assertThat(tree.lookup(1), is("a"));
    }

    ///// Deletion tests

    @Test
    public void deleteFromLeaf() {
        // given
        tree = newTree(newLeaf(keys(1, 2, 3), values("a", "b", "c")));
        // when
        String value = tree.delete(2);
        // then
        assertThat(value, is("b"));
        assertThat(tree, isTree(
                newTree(newLeaf(keys(1, 3), values("a", "c")))));
    }

    @Test
    public void deleteFromChild() {
        // given
        tree = newTree(newNode(
                keys(4), nodes(newLeaf(keys(1, 2, 3), values("a", "b", "c")),
                               newLeaf(keys(4, 5), values("d", "e")))));
        // when
        String value = tree.delete(1);
        // then
        assertThat(value, is("a"));
        assertThat(tree, isTree(newTree(newNode(
                keys(4), nodes(newLeaf(keys(2, 3), values("b", "c")),
                               newLeaf(keys(4, 5), values("d", "e")))))));
    }

    @Test
    public void deleteFromChildStealFromSibling() {
        // given
        tree = newTree(newNode(
                keys(3), nodes(newLeaf(keys(1, 2), values("a", "b")),
                               newLeaf(keys(3, 4, 5), values("c", "d", "e")))));
        // when
        String value = tree.delete(1);
        // then
        assertThat(value, is("a"));
        assertThat(tree, isTree(newTree(newNode(
                keys(4), nodes(newLeaf(keys(2, 3), values("b", "c")),
                               newLeaf(keys(4, 5), values("d", "e")))))));

    }

    @Test
    public void deleteFromChildMergeWithSibling() {
        // given
        tree = newTree(newNode(keys(3, 5),
                               nodes(newLeaf(keys(1, 2), values("a", "b")),
                                     newLeaf(keys(3, 4), values("c", "d")),
                                     newLeaf(keys(5, 6), values("e", "f")))));
        // when
        String value = tree.delete(2);
        // then
        assertThat(value, is("b"));
        assertThat(tree, isTree(newTree(newNode(
                keys(5), nodes(newLeaf(keys(1, 3, 4), values("a", "c", "d")),
                               newLeaf(keys(5, 6), values("e", "f")))))));
    }

}
