/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.utils.log;

import com.openpojo.utils.log.LogEvent.Priority;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.ErrorHandler;
import org.apache.logging.log4j.core.Layout;

import java.io.Serializable;
import java.util.List;

/**
 * @author oshoukry
 */
public class MockAppenderLog4J2 implements MockAppender, Appender {

  public MockAppenderLog4J2() {
  }

  private Priority extractPriority(final org.apache.logging.log4j.core.LogEvent event) {
    if (event.getLevel().equals(Level.TRACE)) {
      return Priority.TRACE;
    }
    if (event.getLevel().equals(Level.DEBUG)) {
      return Priority.DEBUG;
    }
    if (event.getLevel().equals(Level.INFO)) {
      return Priority.INFO;
    }
    if (event.getLevel().equals(Level.WARN)) {
      return Priority.WARN;
    }
    if (event.getLevel().equals(Level.ERROR)) {
      return Priority.ERROR;
    }
    if (event.getLevel().equals(Level.FATAL)) {
      return Priority.FATAL;
    }
    throw new IllegalArgumentException("Unknown Logged Level" + event.getLevel());
  }

  public final synchronized void append(final org.apache.logging.log4j.core.LogEvent event) {
    LogEvent le = new LogEvent(event.getLoggerName(), extractPriority(event), event.getMessage().getFormattedMessage());
    EventLogger.registerEvent(this.getClass(), le);
  }

  public String getName() {
    return this.getClass().getName();
  }

  public Layout<? extends Serializable> getLayout() {
    return null;
  }

  public boolean ignoreExceptions() {
    return false;
  }

  public ErrorHandler getHandler() {
    return null;
  }

  public void setHandler(ErrorHandler handler) {
  }

  /**
   * This call is used for asserting on testing to see if you got the right counts for each priority.
   *
   * @param source
   *     The source of the logs
   * @param priority
   *     The priority at which they were sent in as.
   * @return The total count on recieved events.
   */
  public synchronized Integer getCountBySourceByPriority(final String source, final Priority priority) {
    return EventLogger.getCountByAppenderBySourceByPriority(this.getClass(), source, priority);
  }

  /**
   * This call is used for asserting on testing to see if you got the right counts regardless of categories.
   *
   * @param source
   *     The source of the logs
   * @return The total count on recieved events.
   */
  public synchronized Integer getCountBySource(final String source) {
    return EventLogger.getCountBySource(this.getClass(), source);
  }

  /**
   * Get all logged events by priority for a particular source.
   *
   * @param source
   *     The source of the logs.
   * @param priority
   *     The priority at which they were sent in as.
   * @return List of logged events.
   */
  public synchronized List<LogEvent> getLoggedEventsBySourceByPriority(final String source, final Priority priority) {
    return EventLogger.getLoggedEventsByAppenderBySourceByPriority(this.getClass(), source, priority);
  }

  public void resetAppender() {
    EventLogger.resetEvents(this.getClass());
  }

  public State getState() {
    return State.STARTED;
  }

  public void initialize() {

  }

  public void start() {

  }

  public void stop() {

  }

  public boolean isStarted() {
    return true;
  }

  public boolean isStopped() {
    return false;
  }
}
