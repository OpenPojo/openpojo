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

package com.openpojo.random.internal.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.exception.RandomGeneratorException;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.internal.impl.ParameterizableFactory;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class RandomGeneratorAdapterTest {

  @Test(expected = RandomGeneratorException.class)
  public void getTypesShouldThrowException() {
    final RandomGeneratorAdapter randomGeneratorAdapter = new RandomGeneratorAdapter(null, null, null);
    randomGeneratorAdapter.getTypes();
  }


  @Test(expected = RandomGeneratorException.class)
  public void doGenerateOnNonRegisteredTypeShouldThrowException() {
    final RandomGeneratorAdapter randomGeneratorAdapter = new RandomGeneratorAdapter(null, null, null);
    randomGeneratorAdapter.doGenerate(anyClass());

  }

  @Test
public void plainGeneratorIsAskedForRegisteredTypeAndAdapterIsNotParameterizable() throws Exception {
  RecordingGenerator plain = new RecordingGenerator();
  RandomGeneratorAdapter adapter = new RandomGeneratorAdapter(List.class, ArrayList.class, plain);
  Assert.assertFalse(adapter instanceof ParameterizableRandomGenerator);
  adapter.doGenerate(parameterizedNames());
  Assert.assertEquals(1, plain.counter);
  Assert.assertEquals(ArrayList.class, plain.lastType);
}

@Test
public void parameterizableGeneratorReceivesParameterizedTypeAndAdapterIsParameterizable() throws Exception {
  RecordingParameterizableGenerator parameterizable = new RecordingParameterizableGenerator();
  ParameterizableRandomGeneratorAdapter adapter =
      new ParameterizableRandomGeneratorAdapter(List.class, ArrayList.class, parameterizable);
  Parameterizable type = parameterizedNames();
  Assert.assertTrue(adapter instanceof ParameterizableRandomGenerator);
  adapter.doGenerate(type);
  Assert.assertEquals(1, parameterizable.parameterizedCounter);
  Assert.assertSame(type, parameterizable.lastParameterizedType);
}

private Parameterizable parameterizedNames() throws Exception {
  return ParameterizableFactory.getInstance(Holder.class.getDeclaredField("names").getGenericType());
}

private static class Holder {
  List<String> names;
}

private static class RecordingGenerator implements RandomGenerator {
  private Class<?> lastType;
  private int counter;
  @Override
  public Collection<Class<?>> getTypes() {
    return null;
  }
  @Override
  public Object doGenerate(Class<?> type) {
    counter++;
    lastType = type;
    return null;
  }
}

private static class RecordingParameterizableGenerator extends RecordingGenerator
    implements ParameterizableRandomGenerator {
  private Parameterizable lastParameterizedType;
  private int parameterizedCounter;
  @Override
  public Object doGenerate(Parameterizable type) {
    parameterizedCounter++;
    lastParameterizedType = type;
    return null;
  }
}

private Class<?> anyClass() {
    return this.getClass();
  }
}
