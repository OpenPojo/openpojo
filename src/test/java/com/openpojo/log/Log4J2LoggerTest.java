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

package com.openpojo.log;

import com.openpojo.log.common.AbstractLoggerBase;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.log.impl.SLF4JLogger;
import com.openpojo.utils.log.MockAppender;
import com.openpojo.utils.log.MockAppenderLog4J2;
import com.openpojo.validation.affirm.Affirm;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class Log4J2LoggerTest extends AbstractLoggerBase {
  private static final String LOGCATEGORY = Log4J2LoggerTest.class.getName();
  private static final int LOGLEVELS = 6; // TRACE, DEBUG, INFO, WARN, ERROR, FATAL
  MockAppenderLog4J2 mockAppenderLog4J2;
  private Level rootLevelBeforeTheTest;

  @Override
  public String getCategory() {
    return LOGCATEGORY;
  }

  @Override
  public int getLogLevelsCount() {
    return LOGLEVELS;
  }

  @Override
  public Class<? extends MockAppender> getMockAppender() {
    return MockAppenderLog4J2.class;
  }

  @Before
  public final void setUp() {
    mockAppenderLog4J2 = new MockAppenderLog4J2();
    Configuration configuration = getConfiguration();
    rootLevelBeforeTheTest = configuration.getRootLogger().getLevel();
    configuration.getRootLogger().addAppender(mockAppenderLog4J2, Level.ALL, null);
    configuration.getRootLogger().setLevel(Level.ALL);
    getContext().updateLoggers();
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
  }

  @After
  public final void tearDown() {
    Configuration configuration = getConfiguration();
    configuration.getRootLogger().removeAppender(mockAppenderLog4J2.getName());
    configuration.getRootLogger().setLevel(rootLevelBeforeTheTest);
    getContext().updateLoggers();
    LoggerFactory.autoDetect();
  }

  private Configuration getConfiguration() {
    return getContext().getConfiguration();
  }

  private LoggerContext getContext() {
    return (LoggerContext) LogManager.getContext(false);
  }

  @Test
  public void shouldLogInVariousLevels() {
    testWithLogLevel(LogLevel.TRACE);
//    testWithLogLevel(LogLevel.DEBUG);
//    testWithLogLevel(LogLevel.WARN);
//    testWithLogLevel(LogLevel.INFO);
//    testWithLogLevel(LogLevel.ERROR);
//    testWithLogLevel(LogLevel.FATAL);
  }

  @Test
  public void testToString() {
    Logger log = LoggerFactory.getLogger(getCategory());
    Affirm.affirmTrue(String.format("toString() failed on [%s], got [%s]!", SLF4JLogger.class.getName(), log.toString()),
        log.toString().startsWith("com.openpojo.log.impl.Log4J2Logger [@")
            && log.toString().contains(": logger=com.openpojo.log.Log4J2LoggerTest:")
            && log.toString().endsWith("]"));
  }
}
