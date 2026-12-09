# DBT Programming Exercise: B+ Tree

Your task is to implement a B+ tree data structure. This document covers:
- Grading scheme and submission rules
- Code template structure
- Implementation hints and algorithms
- Testing with JUnit
- Submission to the evaluation server


# Grading and Rules

This exercise is a **qualification requirement** for the final exam (not part of your final grade). You must score **at least 75 points** out of 100 to qualify.

**Deadline:** 11.02.2027, 09:00

**Scoring scale:** The evaluation tool scores this exercise out of **20 points**. The course team transfers these points to ISIS and converts them to the 100-point scale used for the qualification requirement:

> **ISIS grade = (your points on the evaluation tool / 20) × 100**

For example, 15 points on the evaluation tool correspond to 75/100, the minimum needed to qualify.

Your first submission can receive full points. Each resubmission applies a penalty multiplier:

| Attempt | Penalty factor | Max points possible (ISIS, out of 100) | Max points on evaluation tool (out of 20) |
|---:|---:|---:|---:|
| 1 | 1 | 100 | 20 |
| 2 | 0.95 | 95 | 19 |
| 3 | 0.9 | 90 | 18 |
| 4 | 0.85 | 85 | 17 |
| 5 | 0.8 | 80 | 16 |
| 6 | 0.75 | 75 | 15 |
| 6+ | 0 | `fail` | `fail` |

## Allowed Resources

- Work on this task **alone**, not in groups
- Complete this exercise **without Large Language Models (LLMs)**. Working through the algorithms yourself is the best way to learn them and prepare for the final exam.
- You may use course materials and other resources

If you have any questions, please use the Discussion Forum. However, be aware that it is forbidden to post any solutions of your tasks in the forum.
Reach out via email for in-detail questions that expose your solution.

# Code template

The implementation consists of four classes: `BPlusTree`, `Node`, `InnerNode`, and `LeafNode`.

**Requirement:** Java 11

## `Node` class
This abstract class is the base class for inner nodes and leaf nodes. It stores an array of Integer keys and has abstract accessor methods for the node's payload (values for leaf nodes, child nodes for inner nodes).

```java
public abstract class Node {
    protected Integer[] keys;
    public Node(Integer[] keys, int capacity) { … }
    public Integer[] getKeys() { … }
    public void setKeys(Integer[] keys) { … }
    public abstract Object[] getPayload();
    public abstract void setPayload(Object[] payload);
}
```
**Note:** The class enforces `keys.length == capacity`.

## `InnerNode` class
This class implements the inner nodes of the B+ tree. It extends the Node class and stores an array of child node references.

```java
public class InnerNode extends Node {
    private Node[] children;
    public InnerNode(Integer[] keys, Node[] children, int capacity) { … }
    public Node[] getChildren() { … }
    public void setChildren(Node[] children) { … }
    …
}
```

**Note:** The class enforces `children.length == capacity + 1 == keys.length + 1`.

## `LeafNode` class
This class implements the leaf nodes of the B+ tree (value storage). It extends the Node class and stores an array of String values.

```java
public class LeafNode extends Node {
    private String[] values;
    public LeafNode(Integer[] keys, String[] values, int capacity) { … }
    public String[] getValues() { … }
    public void setValues(String[] values) { … }
    …
}
```


**Note:** The class enforces `values.length == capacity == keys.length`.

<div style="color: #8a6d3b; background-color: #fcf8e3; border-color: #faebcc; padding: 10px">


**Important:** This class does not have a pointer to the next leaf (intentionally omitted for this exercise).

</div>

## `BPlusTree` class

This class implements the B+ tree. It provides public methods to lookup, insert, and delete key/value pairs.

```java
public class BPlusTree {
    private int capacity;
    private Node root;
    public BPlusTree(Node root, int capacity) { … }
    public String lookup(Integer key) { … }
    public void insert(int key, String value) { … }
    public String delete(Integer key) { … }
    …
}
```

**Note:** The class enforces that capacity is an even number. You are responsible for enforcing these B+ tree conditions:

+ The keys in each node are sorted.
+ Each node (except the root) should contain at least `capacity/2` keys.
+ For each `innerNode`, the following conditions must hold:


Given:

+ `Integer[] keys = innerNode.getKeys();`
+ `Node[] children = innerNode.getChildren();`

Then:
+ If `keys[i] == null` then `children[i+1] == null`.
+ All keys in `children[i].getKeys()` are smaller than `keys[i]`.
+ All keys in `children[j].getKeys()` are greater or equal to `keys[i] if j > i`.


## Helper classes

Two helper classes are provided:
- `BPlusTreePrinter` - Creates a String representation of a B+ tree
- `BPlusTreeUtilities` - Factory methods for creating trees, nodes, and key/value arrays

# Implementation hints

<div style="color: #a94442; background-color: #f2dede; border-color: #ebccd1; padding: 10px">

**Note:** Our implementation is based on this paper: https://dl.acm.org/doi/pdf/10.1145/356770.356776 (see Section 3). Since the paper does not cover all edge cases, we provide specific algorithms below.

**Warning:** Different approaches to B+ tree operations produce different results. Use **only** the algorithms provided below and in the paper above—other implementations will fail the test cases.

</div>

Each operation (lookup, insertion, deletion) follows three steps:
1. Traverse the B+ tree to find the leaf that should contain the key.
2. Manipulate the leaf (lookup the value, insert the key/value pair, or delete the key/value pair).
3. Propagate changes up the tree if necessary.

The public methods are already implemented. You need to implement four private helper methods that encapsulate these steps:

```java
private LeafNode findLeafNode(Integer key, Node node, Deque<InnerNode> parents) {
    if (node instanceof LeafNode) { return (LeafNode) node; }
    else {
        InnerNode innerNode = (InnerNode) node;
        if (parents != null) { parents.push(innerNode); }
        // TODO: traverse inner nodes to find leaf node
    }
}

private String lookupInLeafNode(Integer key, LeafNode node) {
    // TODO: lookup value in leaf node
}

private void insertIntoLeafNode(Integer key, String value, LeafNode node, Deque<InnerNode> parents) {
    // TODO: insert value into leaf node (and propagate changes up)
}

private String deleteFromLeafNode(Integer key, LeafNode node, Deque<InnerNode> parents) {
    // TODO: delete value from leaf node (and propagate changes up)
}
```

Implementing these four methods correctly is sufficient to pass the exercise. You may add helper methods or extend the `Node`, `LeafNode`, and `InnerNode` classes if needed. **Do not modify existing code.**


## Splitting during insertion

When inserting a key into a completely full node, apply the following process:

### Any node
+ Insert key `i` into full node `N` with capacity `n` (n is always even).
+ Virtually insert the key—the node now has `n+1` keys (odd number).
+ Split the node:
    + First `n/2` keys → left node
    + Last `n/2` keys → right node
    + Middle key `m` → parent node
+ The resulting tree maintains the B+ tree property: all keys in child nodes are sorted, and keys in the left child are less than the parent key, while keys in the right child are greater than or equal to it.

### Special handling for leaves
+ The B+ tree requires that every key exists in a leaf node.
+ Therefore, the middle key `m` is also inserted as the first key in the right leaf (duplicated).

### Stealing and merging during deletion

When a node has fewer than `capacity/2` keys after deletion, restore balance in this order:
1. Try to steal from left sibling
2. Try to steal from right sibling
3. Try to merge with right sibling
4. Merge with left sibling

<div style="color: #8a6d3b; background-color: #fcf8e3; border-color: #faebcc; padding: 10px">


**Important:** Your solution only needs to support deletion in B+ trees with height ≤ 2 (as defined in lecture). Taller trees may require key rotations after deletion, which you do not need to implement.

**Note:** Siblings are nodes that share a common parent node.

</div>

## Deletion Algorithm Details

After deleting key `i` from node `N` with capacity `n`:
- If the node has fewer than `n/2` keys, it is underfilled (remember, n is even).

**Stealing from siblings:**
- **From left sibling:** Replace the parent key with the moved key.
- **From right sibling:** If the parent key ≤ the moved key, replace the parent key with the smallest key in the right sibling.

**Merging with siblings:**
- **With right sibling:** Remove the appropriate key from the parent node to maintain B+ tree properties.
- **With left sibling:** Remove the appropriate key from the parent node to maintain B+ tree properties.

# Testing Your Code

Ensure your implementation passes all local tests before submission. The code template includes a test class (`BPlusTreeTest`) with unit tests to guide your implementation.

**Important:** The evaluation server runs many additional tests covering edge cases. Passing all local tests does not guarantee full points, but it provides a foundation for writing additional tests.

All unit tests follow this pattern:

```java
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
```

**Test structure:**
- **Given:** Create a tree with default capacity 4 using `BPlusTreeUtilities` helpers (`newTree`, `newLeaf`, `newNode`, `keys`, `values`, `nodes`)
- **When:** Perform an operation (e.g., delete a key and store the returned value)
- **Then:** Verify the resulting tree structure matches the expected tree using the `isTree` matcher, and verify the returned value

For more information about JUnit, see: https://junit.org/junit4/

# Project Setup and Working with IntelliJ
We recommend using IntelliJ to implement the exercise, though Eclipse or the command line are also options. The free Community Edition is sufficient, or you can get a student license for the full version.

Download IntelliJ: https://www.jetbrains.com/idea/

## Importing the code template as a new project
After downloading and extracting the code template:
1. Import it as a new project

![](media/dbt-000.png)

2. Select the `pom.xml` file and click Open

![](media/dbt-001.png)

3. Click OK and select "Open as Project"

## Running unit tests
1. Open the file `BPlusTreeTest.java`
2. Click the green double triangle icon next to the class declaration to run all tests
3. View test results at the bottom of the window

Your goal is to pass all tests.

![](media/dbt-002.png)


## Creating a solution JAR
Once satisfied with your implementation, package it as a JAR file for submission:
1. In the menu, select View → Tool Windows → Maven Projects
2. (Optional) Activate skip tests mode if tests are failing
3. Execute the package lifecycle command
4. If compilation succeeds, find the JAR file in `target/dbt-bplustree-1.0-SNAPSHOT.jar`

![](media/dbt-003.png)


## Upload the solution JAR
Upload your JAR to the evaluation server:


**Course page:** https://evaltoolnew.dima.tu-berlin.de/courses/WS2026/DBT-PROGRAMMING%20EXERCISES?year=2026


**Warning: In order to access the eval tool server, you should be either in campus (connected to eduroam) or should be using VPN. Check the following link to learn how to set up your VPN and access TU Berlin intranet: https://www.tu.berlin/campusmanagement/angebot/vpn-mit-cisco-secure-client**


1. Upload your JAR file
2. Select "Submit a solution"

![](media/dbt-004.png)
![](media/dbt-005.png)
![](media/dbt-007.png)


3. Click Submit—the solution will be graded automatically

After grading completes:
- Status shows "ready"
- Your grade is displayed
- You can view detailed feedback or submit another solution

![](media/dbt-009.png)


<div style="color: #8a6d3b; background-color: #fcf8e3; border-color: #faebcc; padding: 10px">


**Reminder:** You can submit up to 5 times, but submissions after the first incur penalties (see grading table above).

</div>


If the status shows "scheduled", the evaluation server is busy. Refresh the page periodically to check for your result.

# Working with feedback

Clicking the feedback action shows detailed results for each failed test: what the test did, what was expected, and what actually happened.

Feedback structure corresponds to the test pattern (Given-When-Then):
- **"I started with..."** → Given section (initial tree)
- **"I tried to..."** → When section (operation performed)
- **"I expected..."** → Then section (expected vs. actual result)

**Tree printing conventions:**
- Arrays use square brackets with null values omitted: `[119,143,166,178]` (full array), `[dmi,JOe,,]` (half-full, note the commas)
- Leaves print in one line: `[104,117,,] => [dmi,JOe,,]` (two keys and values)
- Inner nodes print keys on one line, followed by indented children

```
I started with the tree:
[119,143,166,178] =>
[104,117,,] => [dmi,JOe,,]
[119,134,,] => [Iqb,Oap,,]
[143,155,,] => [JJY,EZW,,]
[166,174,,] => [itj,TGc,,]
[178,188,201,214] => [AqR,mNg,rJG,pao]
I tried to insert the pair: 223 => msw
I expected the resulting tree to be:
[166,,,] =>
[119,143,,] =>
[104,117,,] => [dmi,JOe,,]
[119,134,,] => [Iqb,Oap,,]
[143,155,,] => [JJY,EZW,,]
[178,201,,] =>
[166,174,,] => [itj,TGc,,]
[178,188,,] => [AqR,mNg,,]
[201,214,223,] => [rJG,pao,msw,]
However, the actual tree was:
[119,143,166,178] =>
[104,117,,] => [dmi,JOe,,]
[119,134,,] => [Iqb,Oap,,]
[143,155,,] => [JJY,EZW,,]
[166,174,,] => [itj,TGc,,]
[178,188,201,214] => [AqR,mNg,rJG,pao]
```

**Example:** The expected tree above corresponds to this B+ tree structure:

![](media/dbt-010.png)

**Note:** Test keys and values are randomized for each test run. The feedback also includes stack traces for any exceptions thrown during grading, and a summary section showing your score breakdown:
```
Lookup in leaves: FAILED
Lookup in inner nodes: FAILED
Insertion: FAILED
Insertion with splits: FAILED
Deletion: FAILED
Deletion with stealing: FAILED
Deletion with merging: FAILED
Multiple operations with different capacities: FAILED
Group achieved 0 points.
```

**Scoring:** The evaluation tool awards up to 20 points in total:
- Lookup in leaves: 2
- Lookup in inner nodes: 2
- Insertion: 4
- Insertion with splits: 2
- Deletion: 4
- Deletion with stealing: 2
- Deletion with merging: 2
- Multiple operations with different capacities: 2

# FAQ

Check these frequently asked questions before posting in the forum:

### Q: I cannot access the evaluation tool website.
You can access it in two ways: either by being connected to eduroam in the campus, or by using VPN.
Refer to following link to set up your VPN: https://www.tu.berlin/campusmanagement/angebot/vpn-mit-cisco-secure-client

### Q: Should I do key redistribution after an operation for optimization.
You should only do redistribution when it is really necessary (i.e., in case of overflow or underflow)


### Q: If we have a B+ tree with only one key, and if we delete it, what is the resulting data structure?
Resulting data structure is a B+ tree with an empty node.


### Q: What is the result of a `lookup()` operation for a non-existent key?
It should return `null`.

### Q: How are my evaluation tool points converted to the grade in ISIS?
The evaluation tool scores the exercise out of 20 points. The course team converts your points to the 100-point scale with: ISIS grade = (points / 20) × 100. For example, 18 points correspond to 90/100. Qualification requires 75/100, which is 15 points on the evaluation tool. The "maximum possible grade 100.00" label on the evaluation tool page is not the scale used for grading.

### Q: Can we assume there are no duplicate keys inserted?
Yes. The `insert` method returns `void` and the procedure for an existing key was not specified, so the tests do not insert duplicate keys.

### Q: What happens when the root is full and splits during insertion?
The root object stays the root. Apply the insertion algorithm: the keys are moved into new child nodes, and the middle key goes into the root. You do not replace the root object itself.

### Q: When can we not merge with the right sibling during deletion?
Only when the right sibling does not exist. In that case, merge with the left sibling instead.

### Q: I get "HTTP ERROR 400 Unable to parse form content" when logging in to the evaluation tool.
Your password probably contains special characters, such as umlauts (ä, ö, ü, ß). The evaluation tool's backend cannot parse them. Change your password to one without these characters and log in again.

### Q: The registration email link says "server not found".
The link in the email may point to an old domain. Use the course page link from this README instead: https://evaltoolnew.dima.tu-berlin.de/courses/WS2026/DBT-PROGRAMMING%20EXERCISES?year=2026. If the server is still unreachable while connected to eduroam or the VPN, the server may be down. Check for announcements from the course team.
