/*******************************************************************************
 * Copyright 2014 See AUTHORS file.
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

package com.badlogic.gdx.ai.msg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.badlogic.gdx.ai.DefaultTimepiece;
import com.badlogic.gdx.ai.GdxAI;

/** Tests for the {@link MessageDispatcher} covering delayed telegram ordering and target re-validation.
 *
 * @author davebaol */
public class MessageDispatcherTest {

	@Before
	public void resetTimepiece () {
		GdxAI.setTimepiece(new DefaultTimepiece());
	}

	@Test
	public void testSameTimestampDelayedMessagesAreDispatchedInFifoOrder () {
		MessageDispatcher dispatcher = new MessageDispatcher();
		List<Integer> received = new ArrayList<Integer>();
		Telegraph receiver = recordingTelegraph(received);

		// All these telegrams expire at exactly the same time
		for (int i = 0; i < 8; i++) {
			dispatcher.dispatchMessage(1f, null, receiver, i);
		}

		GdxAI.getTimepiece().update(1.5f);
		dispatcher.update();

		assertEquals(Arrays.asList(0, 1, 2, 3, 4, 5, 6, 7), received);
	}

	@Test
	public void testDelayedMessagesAreDispatchedByTimestampThenFifo () {
		MessageDispatcher dispatcher = new MessageDispatcher();
		List<Integer> received = new ArrayList<Integer>();
		Telegraph receiver = recordingTelegraph(received);

		dispatcher.dispatchMessage(2f, null, receiver, 0);
		dispatcher.dispatchMessage(1f, null, receiver, 1);
		dispatcher.dispatchMessage(2f, null, receiver, 2);
		dispatcher.dispatchMessage(1f, null, receiver, 3);

		GdxAI.getTimepiece().update(3f);
		dispatcher.update();

		assertEquals(Arrays.asList(1, 3, 0, 2), received);
	}

	@Test
	public void testExpiredDelayedMessageWithInvalidTargetIsDroppedAndObserved () {
		MessageDispatcher dispatcher = new MessageDispatcher();
		List<Integer> received = new ArrayList<Integer>();
		Telegraph receiver = recordingTelegraph(received);
		RecordingValidator validator = new RecordingValidator(false);
		dispatcher.setDelayedMessageTargetValidator(validator);

		dispatcher.dispatchMessage(1f, null, receiver, 42);

		GdxAI.getTimepiece().update(1.5f);
		dispatcher.update();

		assertTrue(received.isEmpty());
		assertEquals(1, validator.validityChecks);
		assertEquals(0, validator.confirmed);
		assertEquals(1, validator.invalidated);

		// The dropped telegram must have been removed from the queue
		dispatcher.update();
		assertEquals(1, validator.validityChecks);
	}

	@Test
	public void testExpiredDelayedMessageWithValidTargetIsDispatchedAndObserved () {
		MessageDispatcher dispatcher = new MessageDispatcher();
		List<Integer> received = new ArrayList<Integer>();
		Telegraph receiver = recordingTelegraph(received);
		RecordingValidator validator = new RecordingValidator(true);
		dispatcher.setDelayedMessageTargetValidator(validator);

		dispatcher.dispatchMessage(1f, null, receiver, 42);

		GdxAI.getTimepiece().update(1.5f);
		dispatcher.update();

		assertEquals(Arrays.asList(42), received);
		assertEquals(1, validator.validityChecks);
		assertEquals(1, validator.confirmed);
		assertEquals(0, validator.invalidated);
	}

	@Test
	public void testImmediateMessageBypassesTargetValidation () {
		MessageDispatcher dispatcher = new MessageDispatcher();
		List<Integer> received = new ArrayList<Integer>();
		Telegraph receiver = recordingTelegraph(received);
		RecordingValidator validator = new RecordingValidator(false);
		dispatcher.setDelayedMessageTargetValidator(validator);

		dispatcher.dispatchMessage(0f, null, receiver, 42);

		assertEquals(Arrays.asList(42), received);
		assertEquals(0, validator.validityChecks);
		assertEquals(0, validator.confirmed);
		assertEquals(0, validator.invalidated);
	}

	@Test
	public void testBroadcastMessageBypassesTargetValidation () {
		MessageDispatcher dispatcher = new MessageDispatcher();
		List<Integer> received = new ArrayList<Integer>();
		dispatcher.addListener(recordingTelegraph(received), 42);
		RecordingValidator validator = new RecordingValidator(false);
		dispatcher.setDelayedMessageTargetValidator(validator);

		// Immediate broadcast
		dispatcher.dispatchMessage(42);
		// Delayed broadcast
		dispatcher.dispatchMessage(1f, 42);

		GdxAI.getTimepiece().update(1.5f);
		dispatcher.update();

		assertEquals(Arrays.asList(42, 42), received);
		assertEquals(0, validator.validityChecks);
		assertEquals(0, validator.confirmed);
		assertEquals(0, validator.invalidated);
	}

	@Test
	public void testDelayedMessageIsDispatchedWhenNoValidatorIsSet () {
		MessageDispatcher dispatcher = new MessageDispatcher();
		List<Integer> received = new ArrayList<Integer>();
		Telegraph receiver = recordingTelegraph(received);

		dispatcher.dispatchMessage(1f, null, receiver, 42);

		GdxAI.getTimepiece().update(1.5f);
		dispatcher.update();

		assertEquals(Arrays.asList(42), received);
		assertFalse(dispatcher.isDebugEnabled());
	}

	private static Telegraph recordingTelegraph (final List<Integer> received) {
		return new Telegraph() {
			@Override
			public boolean handleMessage (Telegram msg) {
				received.add(msg.message);
				return true;
			}
		};
	}

	private static class RecordingValidator implements DelayedMessageTargetValidator {
		private final boolean valid;
		int validityChecks;
		int confirmed;
		int invalidated;

		RecordingValidator (boolean valid) {
			this.valid = valid;
		}

		@Override
		public boolean isTargetValid (Telegram telegram) {
			validityChecks++;
			return valid;
		}

		@Override
		public void onTargetConfirmed (Telegram telegram) {
			confirmed++;
		}

		@Override
		public void onTargetInvalidated (Telegram telegram) {
			invalidated++;
		}
	}

}
