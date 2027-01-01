/*
 *
 * Portions of this software was developed by employees of the National Institute
 * of Standards and Technology (NIST), an agency of the Federal Government and is
 * being made available as a public service. Pursuant to title 17 United States
 * Code Section 105, works of NIST employees are not subject to copyright
 * protection in the United States. This software may be subject to foreign
 * copyright. Permission in the United States and in foreign countries, to the
 * extent that NIST may hold copyright, to use, copy, modify, create derivative
 * works, and distribute this software and its documentation without fee is hereby
 * granted on a non-exclusive basis, provided that this notice and disclaimer
 * of warranty appears in all copies.
 *
 * THE SOFTWARE IS PROVIDED 'AS IS' WITHOUT ANY WARRANTY OF ANY KIND, EITHER
 * EXPRESSED, IMPLIED, OR STATUTORY, INCLUDING, BUT NOT LIMITED TO, ANY WARRANTY
 * THAT THE SOFTWARE WILL CONFORM TO SPECIFICATIONS, ANY IMPLIED WARRANTIES OF
 * MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE, AND FREEDOM FROM
 * INFRINGEMENT, AND ANY WARRANTY THAT THE DOCUMENTATION WILL CONFORM TO THE
 * SOFTWARE, OR ANY WARRANTY THAT THE SOFTWARE WILL BE ERROR FREE.  IN NO EVENT
 * SHALL NIST BE LIABLE FOR ANY DAMAGES, INCLUDING, BUT NOT LIMITED TO, DIRECT,
 * INDIRECT, SPECIAL OR CONSEQUENTIAL DAMAGES, ARISING OUT OF, RESULTING FROM,
 * OR IN ANY WAY CONNECTED WITH THIS SOFTWARE, WHETHER OR NOT BASED UPON WARRANTY,
 * CONTRACT, TORT, OR OTHERWISE, WHETHER OR NOT INJURY WAS SUSTAINED BY PERSONS OR
 * PROPERTY OR OTHERWISE, AND WHETHER OR NOT LOSS WAS SUSTAINED FROM, OR AROSE OUT
 * OF THE RESULTS OF, OR USE OF, THE SOFTWARE OR SERVICES PROVIDED HEREUNDER.
 */

package gov.nist.secauto.metaschema.cli.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gov.nist.secauto.metaschema.cli.processor.CLIProcessor.CallingContext;
import gov.nist.secauto.metaschema.cli.processor.command.ICommand;
import gov.nist.secauto.metaschema.cli.processor.command.ICommandExecutor;

import org.apache.commons.cli.CommandLine;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

import edu.umd.cs.findbugs.annotations.NonNull;

/**
 * Regression test for duplicate invalid-command messages (downstream:
 * usnistgov/oscal-cli#312). {@code handleInvalidCommand} generated the
 * message and {@code processCommand()} generated it again for the same
 * {@link ExitStatus}, printing e.g. "The source to validate must be
 * provided." twice.
 */
class CLIProcessorDuplicateMessageTest {
  private static final String MESSAGE = "The source to validate must be provided.";
  private static MockedAppender mockedAppender;
  private static Logger logger;

  @BeforeAll
  static void setupClass() {
    mockedAppender = new MockedAppender();
    logger = (Logger) LogManager.getLogger(AbstractExitStatus.class);
    logger.addAppender(mockedAppender);
    mockedAppender.start();
  }

  @AfterAll
  static void teardownClass() {
    logger.removeAppender(mockedAppender);
    mockedAppender.stop();
  }

  @BeforeEach
  void setup() {
    mockedAppender.events.clear();
  }

  @Test
  void invalidArgumentMessageIsGeneratedExactlyOnce() {
    CLIProcessor processor = new CLIProcessor("test-cli");
    processor.addCommandHandler(new ThrowingCommand());

    ExitStatus status = processor.process("validate");

    assertEquals(ExitCode.INVALID_COMMAND, status.getExitCode());
    long occurrences = mockedAppender.getEvents().stream()
        .map(event -> event.getMessage().getFormattedMessage())
        .filter(MESSAGE::equals)
        .count();
    assertEquals(1, occurrences,
        "invalid-command message must be generated exactly once, but was generated "
            + occurrences + " times");
    assertTrue(mockedAppender.getEvents().stream()
        .anyMatch(event -> event.getMessage().getFormattedMessage().contains(MESSAGE)));
  }

  private static class ThrowingCommand implements ICommand {
    @Override
    public @NonNull String getName() {
      return "validate";
    }

    @Override
    public @NonNull String getDescription() {
      return "test command";
    }

    @Override
    public @NonNull Collection<ICommand> getSubCommands() {
      return Collections.emptyList();
    }

    @Override
    public boolean isSubCommandRequired() {
      return false;
    }

    @Override
    public void validateOptions(@NonNull CallingContext callingContext,
        @NonNull CommandLine cmdLine) throws InvalidArgumentException {
      throw new InvalidArgumentException(MESSAGE);
    }

    @Override
    public @NonNull ICommandExecutor newExecutor(@NonNull CallingContext callingContext,
        @NonNull CommandLine cmdLine) {
      throw new UnsupportedOperationException("executor must not be reached");
    }
  }

  private static class MockedAppender extends AbstractAppender {
    private final List<LogEvent> events = new LinkedList<>();

    MockedAppender() {
      super("MockedAppender", null, null, false, null);
    }

    List<LogEvent> getEvents() {
      return events;
    }

    @Override
    public void append(LogEvent event) {
      events.add(event.toImmutable());
    }
  }
}
