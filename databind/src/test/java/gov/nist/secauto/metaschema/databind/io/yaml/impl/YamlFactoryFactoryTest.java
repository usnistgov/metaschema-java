/*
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

package gov.nist.secauto.metaschema.databind.io.yaml.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import gov.nist.secauto.metaschema.core.configuration.DefaultConfiguration;
import gov.nist.secauto.metaschema.databind.io.DeserializationFeature;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;

class YamlFactoryFactoryTest {

  private static JsonNode parseValue(String scalar) throws IOException {
    ObjectMapper mapper = new ObjectMapper(
        YamlFactoryFactory.newParserFactoryInstance(new DefaultConfiguration<DeserializationFeature<?>>()));
    return mapper.readTree("value: " + scalar + "\n").get("value");
  }

  /**
   * Under YAML 1.2, which OSCAL references for its YAML representation, only
   * {@code true} and {@code false} are booleans. Boolean-like words from
   * YAML 1.1 must remain strings.
   */
  @ParameterizedTest
  @ValueSource(strings = { "yes", "no", "on", "off", "Yes", "No", "On", "Off", "YES", "NO", "ON", "OFF" })
  void testBooleanLikeWordsParseAsStrings(String scalar) throws IOException {
    JsonNode value = parseValue(scalar);
    assertTrue(value.isTextual(), () -> scalar + " should parse as a string, but was " + value.getNodeType());
    assertEquals(scalar, value.textValue());
  }

  @ParameterizedTest
  @ValueSource(strings = { "true", "false" })
  void testTrueFalseParseAsBooleans(String scalar) throws IOException {
    JsonNode value = parseValue(scalar);
    assertTrue(value.isBoolean(), () -> scalar + " should parse as a boolean, but was " + value.getNodeType());
    assertEquals(Boolean.parseBoolean(scalar), value.booleanValue());
  }
}
