/*******************************************************************************
 * Copyright 2026 See AUTHORS file.
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *   http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 ******************************************************************************/

package com.badlogic.gdx.ai.pfa.indexed;

/** A binary heap whose elements have a stable ordering even when their heap values are equal.
 * 
 * @param <T> the type of heap node
 */
class StableBinaryHeap<T extends StableBinaryHeap.Node> {

	/** The base class for elements stored in a {@link StableBinaryHeap}. */
	static abstract class Node {
		int index;

		protected abstract float getValue ();

		protected abstract int getStableOrder ();
	}

	int size;

	private Node[] nodes;

	StableBinaryHeap () {
		this(16);
	}

	StableBinaryHeap (int capacity) {
		nodes = new Node[capacity];
	}

	void add (T node) {
		if (size == nodes.length) {
			Node[] newNodes = new Node[size << 1];
			System.arraycopy(nodes, 0, newNodes, 0, size);
			nodes = newNodes;
		}
		nodes[size] = node;
		node.index = size;
		size++;
		siftUp(size - 1);
	}

	@SuppressWarnings("unchecked")
	T pop () {
		Node removed = nodes[0];
		size--;
		if (size > 0) {
			nodes[0] = nodes[size];
			nodes[0].index = 0;
			siftDown(0);
		}
		nodes[size] = null;
		removed.index = -1;
		return (T)removed;
	}

	void remove (T node) {
		int index = node.index;
		size--;
		if (index == size) {
			nodes[size] = null;
			node.index = -1;
			return;
		}

		Node moved = nodes[size];
		nodes[index] = moved;
		moved.index = index;
		nodes[size] = null;
		if (index > 0 && comesBefore(moved, nodes[(index - 1) >>> 1])) {
			siftUp(index);
		} else {
			siftDown(index);
		}
		node.index = -1;
	}

	void clear () {
		for (int i = 0; i < size; i++) {
			nodes[i].index = -1;
			nodes[i] = null;
		}
		size = 0;
	}

	private void siftUp (int index) {
		Node node = nodes[index];
		while (index > 0) {
			int parentIndex = (index - 1) >>> 1;
			Node parent = nodes[parentIndex];
			if (!comesBefore(node, parent)) break;
			nodes[index] = parent;
			parent.index = index;
			index = parentIndex;
		}
		nodes[index] = node;
		node.index = index;
	}

	private void siftDown (int index) {
		Node node = nodes[index];
		int half = size >>> 1;
		while (index < half) {
			int leftIndex = (index << 1) + 1;
			int rightIndex = leftIndex + 1;
			Node child = nodes[leftIndex];
			if (rightIndex < size && comesBefore(nodes[rightIndex], child)) {
				child = nodes[rightIndex];
				leftIndex = rightIndex;
			}
			if (!comesBefore(child, node)) break;
			nodes[index] = child;
			child.index = index;
			index = leftIndex;
		}
		nodes[index] = node;
		node.index = index;
	}

	private boolean comesBefore (Node a, Node b) {
		if (a.getValue() < b.getValue()) return true;
		if (a.getValue() > b.getValue()) return false;
		return a.getStableOrder() < b.getStableOrder();
	}
}
