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

package com.openpojo.random.internal.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import com.openpojo.random.RandomSource;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class SerializableComparableObjectTest {

  @Test
  public void shouldWireCompareToOverHashCodeValue() {
    SerializableComparableObject firstInstance = new SerializableComparableObject();
    SerializableComparableObjectStub secondInstance = new SerializableComparableObjectStub();

    secondInstance.hashCode = firstInstance.hashCode() - 1;
    Affirm.affirmEquals("CompareTo should return 1", 1, firstInstance.compareTo(secondInstance));

    secondInstance.hashCode = firstInstance.hashCode() + 1;
    Affirm.affirmEquals("CompareTo should return -1", -1, firstInstance.compareTo(secondInstance));

    secondInstance.hashCode = firstInstance.hashCode();
    Affirm.affirmEquals("CompareTo should return 0", 0, firstInstance.compareTo(secondInstance));
  }

  private class SerializableComparableObjectStub extends SerializableComparableObject {
    private int hashCode;

    public int hashCode() {
      return hashCode;
    }
  }

  @Test
  public void theSeededSourceRepeatsTheHashCode() {
    RandomSource.reseed("an object");
    SerializableComparableObject first = new SerializableComparableObject();
    RandomSource.reseed("an object");

    Assert.assertEquals(first.hashCode(), new SerializableComparableObject().hashCode());
  }

  @Test
  public void aDeserializedCopyEqualsTheOriginal() throws Exception {
    SerializableComparableObject original = new SerializableComparableObject();
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ObjectOutputStream out = new ObjectOutputStream(bytes);
    out.writeObject(original);
    out.close();

    Object copy = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())).readObject();

    Assert.assertEquals(original, copy);
    Assert.assertEquals(original.hashCode(), copy.hashCode());
  }
}
