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

/** A {@code DelayedMessageTargetValidator} is used by the {@link MessageDispatcher} to re-confirm the target of a delayed
 * telegram when it expires, right before it is dispatched. This is useful to avoid delivering messages to receivers that are no
 * longer valid targets, e.g. a unit that died while the message was flying.
 * <p>
 * The validator is only consulted for delayed telegrams having an explicit receiver. Immediate telegrams and broadcast telegrams
 * (those without an explicit receiver) are dispatched as usual, without any validation.
 * 
 * @author davebaol */
public interface DelayedMessageTargetValidator {

	/** Returns whether the receiver of the given expired telegram is still a valid target.
	 * @param telegram the expired delayed telegram
	 * @return {@code true} if the telegram has to be dispatched to its receiver; {@code false} if it has to be dropped */
	public boolean isTargetValid (Telegram telegram);

	/** Called right before the given expired telegram is dispatched because its target has been confirmed to be still valid.
	 * @param telegram the expired delayed telegram that is about to be dispatched */
	public void onTargetConfirmed (Telegram telegram);

	/** Called when the given expired telegram is dropped because its target is no longer valid. The telegram is then released to
	 * the internal pool without being dispatched and no return receipt is sent, even if one was requested.
	 * @param telegram the expired delayed telegram that has been dropped */
	public void onTargetInvalidated (Telegram telegram);

}
