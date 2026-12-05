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

package com.badlogic.gdx.ai.pfa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import com.badlogic.gdx.ai.utils.Collision;
import com.badlogic.gdx.ai.utils.Ray;
import com.badlogic.gdx.ai.utils.RaycastCollisionDetector;
import com.badlogic.gdx.math.Vector2;

public class PathSmootherTest {

	@Test
	public void smoothPath_WhenRayHitsCorner_ExpectedOnlyClearSegmentsAndOriginalEnd () {
		TestSmoothableGraphPath path = createPath("0,0", "1,0", "1,1", "2,1", "2,2");
		RecordingRaycastCollisionDetector detector = new RecordingRaycastCollisionDetector(Arrays.asList(
			new RayPair("0,0", "1,1", false),
			new RayPair("0,0", "2,1", true),
			new RayPair("1,1", "2,2", false)));
		PathSmoother<String, Vector2> smoother = new PathSmoother<String, Vector2>(detector);

		int removedNodes = smoother.smoothPath(path);

		Assert.assertEquals(Arrays.asList("0,0", "1,1", "2,2"), path.getNodes());
		Assert.assertEquals(1, removedNodes);
		Assert.assertEquals(Arrays.asList(
			new RayPair("0,0", "1,1", false),
			new RayPair("0,0", "2,1", true),
			new RayPair("1,1", "2,2", false)), detector.getRayPairs());
	}

	@Test
	public void smoothPath_WhenMultipleCornersBlockLineOfSight_ExpectedEveryCornerAndEndRemain () {
		TestSmoothableGraphPath path = createPath("0,0", "1,0", "1,1", "2,1", "2,2", "3,2", "3,3");
		RecordingRaycastCollisionDetector detector = new RecordingRaycastCollisionDetector(Arrays.asList(
			new RayPair("0,0", "1,1", false),
			new RayPair("0,0", "2,1", true),
			new RayPair("1,1", "2,2", false),
			new RayPair("1,1", "3,2", true),
			new RayPair("2,2", "3,3", false)));
		PathSmoother<String, Vector2> smoother = new PathSmoother<String, Vector2>(detector);

		int removedNodes = smoother.smoothPath(path);

		Assert.assertEquals(2, removedNodes);
		Assert.assertEquals(Arrays.asList("0,0", "1,1", "2,2", "3,3"), path.getNodes());
		Assert.assertEquals(5, detector.getRayPairs().size());
	}

	@Test
	public void smoothPath_WhenInterrupted_ExpectedInputPathUnchangedAndNoRayRepeatedOnResume () {
		TestSmoothableGraphPath path = createPath("0,0", "1,0", "1,1", "2,1", "2,2");
		RecordingRaycastCollisionDetector detector = new RecordingRaycastCollisionDetector(Arrays.asList(
			new RayPair("0,0", "1,1", false),
			new RayPair("0,0", "2,1", true),
			new RayPair("1,1", "2,2", false)), 1L, 30L);
		PathSmoother<String, Vector2> smoother = new PathSmoother<String, Vector2>(detector);
		PathSmootherRequest<String, Vector2> request = new PathSmootherRequest<String, Vector2>();
		request.refresh(path);

		long timeToRun = 25_000_000L;
		Assert.assertFalse(smoother.smoothPath(request, timeToRun));
		Assert.assertEquals(Arrays.asList("0,0", "1,0", "1,1", "2,1", "2,2"), path.getNodes());
		Assert.assertEquals(2, detector.getRayPairs().size());
		Assert.assertEquals(4, request.inputIndex);
		Assert.assertEquals(2, request.outputIndex);

		Assert.assertTrue(smoother.smoothPath(request, Long.MAX_VALUE));
		Assert.assertEquals(Arrays.asList("0,0", "1,1", "2,2"), path.getNodes());
		Assert.assertEquals(Arrays.asList(
			new RayPair("0,0", "1,1", false),
			new RayPair("0,0", "2,1", true),
			new RayPair("1,1", "2,2", false)), detector.getRayPairs());
		Assert.assertEquals("2,2", path.get(path.getCount() - 1));
	}

	private static TestSmoothableGraphPath createPath (String... positions) {
		TestSmoothableGraphPath path = new TestSmoothableGraphPath();
		for (String position : positions) {
			path.add(position);
		}
		return path;
	}

	private static class RecordingRaycastCollisionDetector implements RaycastCollisionDetector<Vector2> {

		private final List<RayPair> expectedRayPairs;
		private final List<RayPair> rayPairs = new ArrayList<RayPair>();
		private final long delayAfterRayCount;
		private final long delayMillis;

		RecordingRaycastCollisionDetector (List<RayPair> expectedRayPairs) {
			this(expectedRayPairs, -1L, 0L);
		}

		RecordingRaycastCollisionDetector (List<RayPair> expectedRayPairs, long delayAfterRayCount, long delayMillis) {
			this.expectedRayPairs = expectedRayPairs;
			this.delayAfterRayCount = delayAfterRayCount;
			this.delayMillis = delayMillis;
		}

		@Override
		public boolean collides (Ray<Vector2> ray) {
			int rayIndex = rayPairs.size();
			if (rayIndex == delayAfterRayCount && delayMillis > 0) {
				try {
					Thread.sleep(delayMillis);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new AssertionError(e);
				}
			}
			RayPair rayPair = new RayPair(ray.start, ray.end, expectedRayPairs.get(rayIndex).collides);
			rayPairs.add(rayPair);
			Assert.assertEquals("Unexpected ray " + rayIndex, expectedRayPairs.get(rayIndex), rayPair);
			return expectedRayPairs.get(rayIndex).collides;
		}

		@Override
		public boolean findCollision (Collision<Vector2> outputCollision, Ray<Vector2> inputRay) {
			throw new UnsupportedOperationException();
		}

		List<RayPair> getRayPairs () {
			return rayPairs;
		}
	}

	private static class RayPair {
		final String start;
		final String end;
		final boolean collides;

		RayPair (String start, String end, boolean collides) {
			this.start = start;
			this.end = end;
			this.collides = collides;
		}

		RayPair (Vector2 start, Vector2 end, boolean collides) {
			this(format(start.x) + "," + format(start.y), format(end.x) + "," + format(end.y), collides);
		}

		private static String format (float value) {
			return value == (long)value ? Long.toString((long)value) : Float.toString(value);
		}

		@Override
		public boolean equals (Object object) {
			if (this == object) return true;
			if (!(object instanceof RayPair)) return false;
			RayPair other = (RayPair)object;
			return start.equals(other.start) && end.equals(other.end) && collides == other.collides;
		}

		@Override
		public int hashCode () {
			int result = start.hashCode();
			result = 31 * result + end.hashCode();
			result = 31 * result + (collides ? 1 : 0);
			return result;
		}

		@Override
		public String toString () {
			return start + " -> " + end + " collides=" + collides;
		}
	}

	private static class TestSmoothableGraphPath implements SmoothableGraphPath<String, Vector2> {

		private final List<String> nodes = new ArrayList<String>();
		private final Vector2 tmpPosition = new Vector2();

		@Override
		public int getCount () {
			return nodes.size();
		}

		@Override
		public String get (int index) {
			return nodes.get(index);
		}

		@Override
		public void add (String node) {
			nodes.add(node);
		}

		@Override
		public void clear () {
			nodes.clear();
		}

		@Override
		public void reverse () {
			String[] reversed = nodes.toArray(new String[nodes.size()]);
			nodes.clear();
			for (int i = reversed.length - 1; i >= 0; i--) {
				nodes.add(reversed[i]);
			}
		}

		@Override
		public Iterator<String> iterator () {
			return nodes.iterator();
		}

		@Override
		public Vector2 getNodePosition (int index) {
			String[] coordinates = nodes.get(index).split(",");
			return tmpPosition.set(Float.parseFloat(coordinates[0]), Float.parseFloat(coordinates[1]));
		}

		@Override
		public void swapNodes (int index1, int index2) {
			nodes.set(index1, nodes.get(index2));
		}

		@Override
		public void truncatePath (int newLength) {
			while (nodes.size() > newLength) {
				nodes.remove(nodes.size() - 1);
			}
		}

		List<String> getNodes () {
			return nodes;
		}
	}
}
