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

import org.junit.Assert;
import org.junit.Test;

public class StableBinaryHeapTest {

	@Test
	public void pop_WhenValuesAreEqual_ExpectedNodesOrderedByStableOrder () {
		StableBinaryHeap<TestNode> heap = new StableBinaryHeap<>();
		TestNode lowerNode = new TestNode(1, 2f);
		TestNode middleNode = new TestNode(2, 2f);
		TestNode higherNode = new TestNode(3, 1f);

		heap.add(middleNode);
		heap.add(lowerNode);
		heap.add(higherNode);

		Assert.assertSame(higherNode, heap.pop());
		Assert.assertSame(lowerNode, heap.pop());
		Assert.assertSame(middleNode, heap.pop());
		Assert.assertEquals(0, heap.size);
	}

	@Test
	public void remove_WhenNodeIsOpen_ExpectedRemainingHeapToStayOrdered () {
		StableBinaryHeap<TestNode> heap = new StableBinaryHeap<>();
		TestNode first = new TestNode(1, 1f);
		TestNode second = new TestNode(2, 1f);
		TestNode third = new TestNode(3, 1f);
		TestNode fourth = new TestNode(4, 3f);

		heap.add(fourth);
		heap.add(third);
		heap.add(second);
		heap.add(first);
		heap.remove(third);

		Assert.assertSame(first, heap.pop());
		Assert.assertSame(second, heap.pop());
		Assert.assertSame(fourth, heap.pop());
		Assert.assertEquals(0, heap.size);
	}

	@Test
	public void add_WhenCapacityIsExceeded_ExpectedHeapToStayOrdered () {
		StableBinaryHeap<TestNode> heap = new StableBinaryHeap<>(2);

		for (int stableOrder = 20; stableOrder >= 1; stableOrder--) {
			heap.add(new TestNode(stableOrder, stableOrder));
		}

		Assert.assertEquals(20, heap.size);
		for (int expectedValue = 1; expectedValue <= 20; expectedValue++) {
			Assert.assertEquals(expectedValue, heap.pop().getValue(), 0f);
		}
		Assert.assertEquals(0, heap.size);
	}

	private static class TestNode extends StableBinaryHeap.Node {
		private final int stableOrder;
		private final float value;

		TestNode (int stableOrder, float value) {
			this.stableOrder = stableOrder;
			this.value = value;
		}

		@Override
		protected float getValue () {
			return value;
		}

		@Override
		protected int getStableOrder () {
			return stableOrder;
		}
	}
}
