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

package com.openpojo.utils.log;

import java.io.Serializable;
import java.util.*;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;

import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.ErrorHandler;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;

/**
 * @author oshoukry
 */
@SuppressWarnings("ReturnOfNull")
public class SpyAppender implements Appender {
  private String name;
  private Map<LoggerConfig, Level> priorLevels = new HashMap<LoggerConfig, Level>();
  private Map<String, List<LogEvent>> eventMap = new LinkedHashMap<String, List<LogEvent>>();

  public List<LogEvent> getEventsForLogger(Class<?> clazz) {
    return getEventsForLogger(clazz.getName());
  }

  public List<LogEvent> getEventsForLogger(String loggerName) {
    List<LogEvent> events = new ArrayList<LogEvent>();
    final List<LogEvent> loggingEvents = eventMap.get(loggerName);
    if (loggingEvents != null)
      for (LogEvent event : loggingEvents)
        events.add(event);
    return events;
  }

  public void startCaptureForLogger(Class<?> clazz) {
    startCaptureForLogger(clazz.getName());
  }

  /**
   * A capture works on the logger configuration the name resolves to: the root's, unless one is configured for the
   * logger or for a parent of it. The captures of one spy on the same logger configuration share its appender and its
   * level: the level is read at the first start and put back at the first stop, in whatever order the captures are
   * stopped, and that first stop ends them all.
   */
  public void startCaptureForLogger(String loggerName) {
    LoggerConfig loggerConfig = getConfiguration().getLoggerConfig(loggerName);
    if (!priorLevels.containsKey(loggerConfig))
      priorLevels.put(loggerConfig, loggerConfig.getLevel());
    loggerConfig.addAppender(this, Level.ALL, null);
    setLogLevel(loggerConfig, Level.ALL);
  }

  private Configuration getConfiguration() {
    return getContext().getConfiguration();
  }

  private LoggerContext getContext() {
    return (LoggerContext) LogManager.getContext(false);
  }

  public void stopCaptureForLogger(Class<?> clazz) {
    stopCaptureForLogger(clazz.getName());
  }

  public void stopCaptureForLogger(String loggerName) {
    LoggerConfig loggerConfig = getConfiguration().getLoggerConfig(loggerName);
    loggerConfig.removeAppender(this.getName());
    if (priorLevels.containsKey(loggerConfig))
      setLogLevel(loggerConfig, priorLevels.remove(loggerConfig));
  }

  /**
   * A logger that is already made keeps the level it was made with until the context updates its loggers.
   */
  private void setLogLevel(LoggerConfig loggerConfig, Level level) {
    loggerConfig.setLevel(level);
    getContext().updateLoggers();
  }

  public void append(org.apache.logging.log4j.core.LogEvent event) {
    synchronized (this) {
      LogEvent.Priority priority = getPriority(event.getLevel());
      String loggerName = event.getLoggerName();
      LogEvent logEvent = new LogEvent(loggerName, priority, event.getMessage().getFormattedMessage());
      if (eventMap.get(loggerName) != null)
        eventMap.get(loggerName).add(logEvent);
      else {
        List<LogEvent> events = new ArrayList<LogEvent>();
        events.add(logEvent);
        eventMap.put(loggerName, events);
      }
    }
  }

  private LogEvent.Priority getPriority(Level level) {
    if (level.equals(Level.TRACE))
      return LogEvent.Priority.TRACE;

    if (level.equals(Level.DEBUG))
      return LogEvent.Priority.DEBUG;

    if (level.equals(Level.INFO))
      return LogEvent.Priority.INFO;

    if (level.equals(Level.WARN))
      return LogEvent.Priority.WARN;

    if (level.equals(Level.ERROR))
      return LogEvent.Priority.ERROR;

    if (level.equals(Level.FATAL))
      return LogEvent.Priority.FATAL;

    throw new RuntimeException("Unknown logging level [" + level + "]");
  }

  public void close() {
  }

  public String getName() {
    return this.name;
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


  public void setName(String name) {
    this.name = name;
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
