/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * A capture has to work whatever ran before it in the same JVM, and leave Log4j 2 as it found it.
 */
public class SpyAppenderTest {
  private static final String LOGGER_NAME = SpyAppenderTest.class.getName() + ".madeBeforeTheCapture";
  /** Not ERROR, the level Log4j 2's root has when nobody sets one: a level that is put back has to show. */
  private static final Level LEVEL_BEFORE_THE_CAPTURE = Level.WARN;

  private final SpyAppender spyAppender = new SpyAppender();
  private Level levelBeforeTheTest;
  private Logger madeBeforeTheCapture;

  @Before
  public void makeALoggerWhileDebugIsOff() {
    levelBeforeTheTest = root().getLevel();
    setRootLevel(LEVEL_BEFORE_THE_CAPTURE);
    madeBeforeTheCapture = LogManager.getLogger(LOGGER_NAME);
  }

  @After
  public void putTheRootLevelBack() {
    setRootLevel(levelBeforeTheTest);
  }

  @Test
  public void aLoggerMadeBeforeTheCaptureStartedIsCaptured() {
    spyAppender.startCaptureForLogger(LOGGER_NAME);
    try {
      madeBeforeTheCapture.debug("a line at debug");

      assertThat(spyAppender.getEventsForLogger(LOGGER_NAME).size(), is(1));
    } finally {
      spyAppender.stopCaptureForLogger(LOGGER_NAME);
    }
  }

  @Test
  public void stoppingTheCapturePutsTheLevelBack() {
    spyAppender.startCaptureForLogger(LOGGER_NAME);
    spyAppender.stopCaptureForLogger(LOGGER_NAME);

    assertThat("the level of the configuration", root().getLevel(), is(LEVEL_BEFORE_THE_CAPTURE));
    assertThat("debug for a logger that is already made", madeBeforeTheCapture.isDebugEnabled(), is(false));
  }

  @Test
  public void aLoggerMadeAfterTheCaptureStoppedIsAtTheLevelFromBefore() {
    String madeAfter = SpyAppenderTest.class.getName() + ".madeAfterTheCapture";
    spyAppender.startCaptureForLogger(madeAfter);
    spyAppender.stopCaptureForLogger(madeAfter);

    assertThat(LogManager.getLogger(madeAfter).isDebugEnabled(), is(false));
  }

  @Test
  public void twoCapturesStoppedInTheOrderTheyStartedPutTheLevelBack() {
    String first = SpyAppenderTest.class.getName() + ".first";
    String second = SpyAppenderTest.class.getName() + ".second";
    spyAppender.startCaptureForLogger(first);
    spyAppender.startCaptureForLogger(second);
    spyAppender.stopCaptureForLogger(first);
    spyAppender.stopCaptureForLogger(second);

    assertThat(root().getLevel(), is(LEVEL_BEFORE_THE_CAPTURE));
  }

  @Test
  public void twoCapturesStoppedInReverseOrderPutTheLevelBack() {
    String first = SpyAppenderTest.class.getName() + ".first";
    String second = SpyAppenderTest.class.getName() + ".second";
    spyAppender.startCaptureForLogger(first);
    spyAppender.startCaptureForLogger(second);
    spyAppender.stopCaptureForLogger(second);
    spyAppender.stopCaptureForLogger(first);

    assertThat(root().getLevel(), is(LEVEL_BEFORE_THE_CAPTURE));
  }

  @Test
  public void stoppingTheCaptureTakesTheSpyOffTheConfiguration() {
    spyAppender.startCaptureForLogger(LOGGER_NAME);
    spyAppender.stopCaptureForLogger(LOGGER_NAME);

    assertThat(aSpyIsOnTheRoot(), is(false));
  }

  @Test
  public void theFirstStopEndsTheOtherCapturesOfTheSpy() {
    String first = SpyAppenderTest.class.getName() + ".first";
    String second = SpyAppenderTest.class.getName() + ".second";
    Logger secondLogger = LogManager.getLogger(second);
    spyAppender.startCaptureForLogger(first);
    spyAppender.startCaptureForLogger(second);
    secondLogger.error("a line at error, while both captures are open");
    spyAppender.stopCaptureForLogger(first);
    secondLogger.error("a line at error, after the first capture stopped");
    spyAppender.stopCaptureForLogger(second);

    assertThat("only the line from before the first stop", spyAppender.getEventsForLogger(second).size(), is(1));
  }

  private static boolean aSpyIsOnTheRoot() {
    for (Appender appender : root().getAppenders().values())
      if (appender instanceof SpyAppender)
        return true;
    return false;
  }

  private static void setRootLevel(Level level) {
    root().setLevel(level);
    context().updateLoggers();
  }

  private static LoggerConfig root() {
    return context().getConfiguration().getRootLogger();
  }

  private static LoggerContext context() {
    return (LoggerContext) LogManager.getContext(false);
  }
}
