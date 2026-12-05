package com.badlogic.gdx.ai.fma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.badlogic.gdx.ai.utils.Location;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

public class FormationScoreReorderStabilityTest {

	private static final float SLOT_SPACING = 10f;

	private static class TestLocation implements Location<Vector2> {
		final Vector2 position = new Vector2();
		float orientation;

		@Override
		public Vector2 getPosition () {
			return position;
		}

		@Override
		public float getOrientation () {
			return orientation;
		}

		@Override
		public void setOrientation (float orientation) {
			this.orientation = orientation;
		}

		@Override
		public Location<Vector2> newLocation () {
			return new TestLocation();
		}

		@Override
		public float vectorToAngle (Vector2 vector) {
			return (float)Math.atan2(vector.y, vector.x);
		}

		@Override
		public Vector2 angleToVector (Vector2 outVector, float angle) {
			return outVector.set((float)Math.cos(angle), (float)Math.sin(angle));
		}
	}

	private static class TestMember implements FormationMember<Vector2> {
		final String id;
		final TestLocation target = new TestLocation();

		TestMember (String id) {
			this.id = id;
			target.position.set(-999f, -999f);
		}

		@Override
		public Location<Vector2> getTargetLocation () {
			return target;
		}

		@Override
		public String toString () {
			return id;
		}
	}

	private static class FixedSlotPattern implements FormationPattern<Vector2> {
		final int maxSlots;
		int numberOfSlots;

		FixedSlotPattern (int maxSlots) {
			this.maxSlots = maxSlots;
		}

		@Override
		public void setNumberOfSlots (int numberOfSlots) {
			this.numberOfSlots = numberOfSlots;
		}

		@Override
		public Location<Vector2> calculateSlotLocation (Location<Vector2> outLocation, int slotNumber) {
			outLocation.getPosition().set(slotNumber * SLOT_SPACING, 0f);
			outLocation.setOrientation(0f);
			return outLocation;
		}

		@Override
		public boolean supportsSlots (int slotCount) {
			return slotCount <= maxSlots;
		}
	}

	private static class RecordingModerator extends FormationMotionModerator<Vector2> {
		int invalidationCount;
		int anchorUpdateCount;
		TestLocation lastAnchor;
		TestLocation lastDrift;

		@Override
		public void updateAnchorPoint (Location<Vector2> anchor) {
			anchorUpdateCount++;
			lastAnchor = (TestLocation)anchor;
		}

		@Override
		public void invalidateAdjustment () {
			invalidationCount++;
		}

		@Override
		public Location<Vector2> calculateDriftOffset (Location<Vector2> centerOfMass,
			Array<SlotAssignment<Vector2>> slotAssignments, FormationPattern<Vector2> pattern) {
			Location<Vector2> result = super.calculateDriftOffset(centerOfMass, slotAssignments, pattern);
			lastDrift = (TestLocation)result;
			return result;
		}
	}

	private static String mapping (Array<SlotAssignment<Vector2>> assignments) {
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < assignments.size; i++) {
			SlotAssignment<Vector2> assignment = assignments.get(i);
			if (i > 0) builder.append(';');
			builder.append(assignment.slotNumber).append('=').append(assignment.member);
		}
		return builder.toString();
	}

	private static void assertFinite (float value) {
		assertTrue("Expected finite value but found " + value, !Float.isNaN(value) && !Float.isInfinite(value));
	}

	@Test
	public void tiedScoresKeepMembersInTheirSlots () {
		SoftRoleSlotAssignmentStrategy<Vector2> strategy = new SoftRoleSlotAssignmentStrategy<Vector2>(
			new SoftRoleSlotAssignmentStrategy.SlotCostProvider<Vector2>() {
				@Override
				public float getCost (FormationMember<Vector2> member, int slotNumber) {
					return 0f;
				}
			});

		Array<SlotAssignment<Vector2>> assignments = new Array<SlotAssignment<Vector2>>();
		TestMember[] members = {new TestMember("a"), new TestMember("b"), new TestMember("c")};
		for (int i = 0; i < members.length; i++)
			assignments.add(new SlotAssignment<Vector2>(members[i], i));

		for (int round = 0; round < 10; round++) {
			strategy.updateSlotAssignments(assignments);
			assertEquals("round " + round, "0=a;1=b;2=c", mapping(assignments));
			for (int i = 0; i < members.length; i++) {
				assertEquals(i, assignments.get(i).slotNumber);
				assertSame(members[i], assignments.get(i).member);
			}
		}
	}

	@Test
	public void equalEaseTiesDoNotMakeRepeatedReorderingOscillate () {
		final float[][] costs = {{1f, 0f}, {1f, 0f}};
		SoftRoleSlotAssignmentStrategy<Vector2> strategy = new SoftRoleSlotAssignmentStrategy<Vector2>(
			new SoftRoleSlotAssignmentStrategy.SlotCostProvider<Vector2>() {
				@Override
				public float getCost (FormationMember<Vector2> member, int slotNumber) {
					return costs[((TestMember)member).id.charAt(0) - 'a'][slotNumber];
				}
			});

		Array<SlotAssignment<Vector2>> assignments = new Array<SlotAssignment<Vector2>>();
		TestMember first = new TestMember("a");
		TestMember second = new TestMember("b");
		assignments.add(new SlotAssignment<Vector2>(first, 0));
		assignments.add(new SlotAssignment<Vector2>(second, 1));

		strategy.updateSlotAssignments(assignments);
		String stableMapping = mapping(assignments);
		for (int round = 0; round < 10; round++) {
			strategy.updateSlotAssignments(assignments);
			assertEquals("mapping changed on round " + round, stableMapping, mapping(assignments));
		}
	}

	@Test
	public void releaseInvalidatesOldAdjustmentWhileKeepingAnchorAndMemberLimit () {
		TestLocation anchor = new TestLocation();
		anchor.position.set(100f, 200f);
		FixedSlotPattern pattern = new FixedSlotPattern(3);
		RecordingModerator moderator = new RecordingModerator();
		Formation<Vector2> formation = new Formation<Vector2>(anchor, pattern,
			new SoftRoleSlotAssignmentStrategy<Vector2>(new SoftRoleSlotAssignmentStrategy.SlotCostProvider<Vector2>() {
				@Override
				public float getCost (FormationMember<Vector2> member, int slotNumber) {
					return 0f;
				}
			}), moderator);

		TestMember a = new TestMember("a");
		TestMember b = new TestMember("b");
		TestMember c = new TestMember("c");
		assertTrue(formation.addMember(a));
		assertTrue(formation.addMember(b));
		assertTrue(formation.addMember(c));
		assertFalse(formation.addMember(new TestMember("overflow")));
		assertEquals(3, formation.getSlotAssignmentCount());
		assertSame(anchor, formation.getAnchorPoint());
		assertEquals(100f, anchor.getPosition().x, 0f);
		assertEquals(200f, anchor.getPosition().y, 0f);

		formation.updateSlots();
		assertEquals(1, moderator.anchorUpdateCount);
		assertEquals(90f, a.target.getPosition().x, 0.001f);
		assertEquals(100f, b.target.getPosition().x, 0.001f);
		assertEquals(110f, c.target.getPosition().x, 0.001f);
		assertEquals(10f, moderator.lastDrift.getPosition().x, 0.001f);

		b.target.getPosition().set(-123f, -456f);
		formation.removeMember(b);

		assertEquals(1, moderator.invalidationCount);
		assertEquals(2, formation.getSlotAssignmentCount());
		assertEquals(5f, moderator.lastDrift.getPosition().x, 0.001f);
		assertEquals("0=a;1=c", mapping(formation.slotAssignments));
		assertSame(a, formation.getSlotAssignmentAt(0).member);
		assertSame(c, formation.getSlotAssignmentAt(1).member);

		formation.updateSlots();
		assertEquals(-123f, b.target.getPosition().x, 0f);
		assertEquals(-456f, b.target.getPosition().y, 0f);
		assertEquals(95f, a.target.getPosition().x, 0.001f);
		assertEquals(105f, c.target.getPosition().x, 0.001f);
		assertEquals(100f, anchor.getPosition().x, 0f);
		assertEquals(200f, anchor.getPosition().y, 0f);

		formation.removeMember(a);
		formation.removeMember(c);
		assertEquals(0, formation.getSlotAssignmentCount());
		assertEquals(3, moderator.invalidationCount);
		assertNotNull(moderator.lastDrift);
		assertEquals(0f, moderator.lastDrift.getPosition().x, 0f);
		assertFinite(moderator.lastDrift.getPosition().x);
		assertFinite(moderator.lastDrift.getPosition().y);

		formation.updateSlots();
		assertEquals(3, moderator.anchorUpdateCount);
		assertSame(anchor, moderator.lastAnchor);
	}
}
