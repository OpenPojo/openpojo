/*
 * Copyright (c) 2010-2026 Osman Shoukry
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied.
 *
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.openpojo.log.utils;

/**
 * This utility class is used by the logger to format log messages.
 *
 * @author oshoukry
 * @deprecated OpenPojo's logging is not part of the API from 2.0, which logs through the JDK's own logging. Nothing
 *     replaces it before then, and it works as before until 2.0. Removed in 2.0.
 */
@Deprecated
public final class MessageFormatter {

  /**
   * This utility method is used by the Logger, and will fall back on a default message if we don't have any.
   *
   * @param message
   *     The message to use with tokens.
   * @param args
   *     The objects to print inside the tokens
   * @return A formatted string ready for logging.
   */
  public static String format(final String message, final Object... args) {
    return com.openpojo.log.internal.MessageFormatter.format(message, args);
  }

  public static String format(final Object message) {
    return com.openpojo.log.internal.MessageFormatter.format(message);
  }

  private MessageFormatter() {
    throw new UnsupportedOperationException(MessageFormatter.class.getName() +  " should not be constructed!");
  }
}
