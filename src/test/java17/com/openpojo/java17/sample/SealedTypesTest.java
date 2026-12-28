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

package com.openpojo.java17.sample;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.java17.sample.SealedSamples.ABicycle;
import com.openpojo.java17.sample.SealedSamples.AConcreteSealedPojo;
import com.openpojo.java17.sample.SealedSamples.ALeaf;
import com.openpojo.java17.sample.SealedSamples.ANode;
import com.openpojo.java17.sample.SealedSamples.AnOperation;
import com.openpojo.java17.sample.SealedSamples.ABoat;
import com.openpojo.java17.sample.SealedSamples.ACar;
import com.openpojo.java17.sample.SealedSamples.ADog;
import com.openpojo.java17.sample.SealedSamples.AFreightTrain;
import com.openpojo.java17.sample.SealedSamples.AGarage;
import com.openpojo.java17.sample.SealedSamples.AHalfBuildable;
import com.openpojo.java17.sample.SealedSamples.AParrot;
import com.openpojo.java17.sample.SealedSamples.ARecordOfSealedTypes;
import com.openpojo.java17.sample.SealedSamples.ATruck;
import com.openpojo.java17.sample.SealedSamples.AVehicle;
import com.openpojo.java17.sample.SealedSamples.AWorkingPart;
import com.openpojo.java17.sample.SealedSamples.AnAircraft;
import com.openpojo.java17.sample.SealedSamples.AnAnimal;
import com.openpojo.java17.sample.SealedSamples.AnUnbuildable;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.internal.construct.PermittedSubclasses;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.filters.FilterEnum;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.JavaTypes;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * A sealed class or interface is made from one of its permitted subclasses, chosen at random (#196).
 */
public class SealedTypesTest {
  private static final int DRAWS = 300;

  @Test
  public void theGettersAndSettersOfASealedAbstractClassAreTested() {
    validateGettersAndSetters(ASealedAbstractPojo.class);
    validateGettersAndSetters(AnAnimal.class);
  }

  @Test
  public void fieldsOfSealedTypesGetValues() {
    validateGettersAndSetters(AGarage.class);
  }

  @Test
  public void aRecordWithSealedComponentsPassesTheGetterTester() {
    ValidatorBuilder.create().with(new GetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(ARecordOfSealedTypes.class));
  }

  @Test
  public void aSealedInterfaceIsMadeFromEveryKindOfPermittedSubclass() {
    Set<String> kinds = new HashSet<String>();
    for (int i = 0; i < DRAWS; i++)
      kinds.add(kindOf(RandomFactory.getRandomValue(AVehicle.class)));

    Assert.assertEquals(new HashSet<String>(List.of("car", "boat", "bicycle", "aircraft", "truck", "train")), kinds);
  }

  @Test
  public void aSealedInterfaceIsMadeFromEachOfItsPermittedSubclasses() {
    Assert.assertEquals(Set.of(ACircle.class, ASquare.class), classesDrawn(ASealedShape.class));
  }

  @Test
  public void aSealedAbstractClassIsMadeFromEachOfItsPermittedSubclasses() {
    Assert.assertEquals(Set.of(ADog.class, AParrot.class), classesDrawn(AnAnimal.class));

    Set<Class<?>> leastComplete = new HashSet<Class<?>>();
    Set<Class<?>> mostComplete = new HashSet<Class<?>>();
    PojoClass animal = PojoClassFactory.getPojoClass(AnAnimal.class);
    for (int i = 0; i < DRAWS; i++) {
      leastComplete.add(InstanceFactory.getLeastCompleteInstance(animal).getClass());
      mostComplete.add(InstanceFactory.getMostCompleteInstance(animal).getClass());
    }
    Assert.assertEquals(Set.of(ADog.class, AParrot.class), leastComplete);
    Assert.assertEquals(Set.of(ADog.class, AParrot.class), mostComplete);
  }

  @Test
  public void aPermittedSubclassThatCannotBeMadeIsPassedOver() {
    Assert.assertEquals(Set.of(AWorkingPart.class), classesDrawn(AHalfBuildable.class));
  }

  @Test
  public void aSealedTypeNoPermittedSubclassCanMakeIsRefusedByName() {
    try {
      RandomFactory.getRandomValue(AnUnbuildable.class);
    } catch (ReflectionException refusal) {
      Assert.assertTrue(refusal.getMessage(), refusal.getMessage().contains(AnUnbuildable.class.getName()));
      Assert.assertTrue(refusal.getMessage(), refusal.getMessage().contains(SealedSamples.ABrokenPart.class.getName()));
      Assert.assertTrue(describe(refusal), describe(refusal).contains("IllegalStateException: broken on purpose"));
      return;
    }
    Assert.fail("A sealed interface whose only permitted subclass throws was made");
  }

  @Test
  public void whenNoPermittedSubclassCanBeMadeAnUnusableAsmIsTheCauseAndTheOtherFailuresAreSuppressed() {
    try {
      PermittedSubclasses.makeOne(AVehicle.class, new PermittedSubclasses.Maker() {
        public Object make(Class<?> permittedSubclass) {
          if (permittedSubclass == ATruck.class)
            throw ASMNotLoadedException.getInstance("no ASM");
          throw new IllegalStateException("cannot make " + permittedSubclass.getName());
        }
      });
    } catch (ReflectionException expected) {
      Assert.assertTrue(String.valueOf(expected.getCause()), expected.getCause() instanceof ASMNotLoadedException);
      Assert.assertEquals(5, expected.getSuppressed().length);
      return;
    }
    Assert.fail("A sealed interface was made when no permitted subclass could be");
  }

  @Test
  public void whenNoPermittedSubclassCanBeMadeAClassASMCouldNotOpenIsTheCauseToo() {
    // The permitted subclasses are tried in a random order, so one run could have the truck first by chance.
    for (int run = 0; run < 20; run++) {
      try {
        PermittedSubclasses.makeOne(AVehicle.class, new PermittedSubclasses.Maker() {
          public Object make(Class<?> permittedSubclass) {
            if (permittedSubclass == ATruck.class)
              throw ASMReadException.getInstance("ASM cannot open it");
            throw new IllegalStateException("cannot make " + permittedSubclass.getName());
          }
        });
        Assert.fail("A sealed interface was made when no permitted subclass could be");
      } catch (ReflectionException expected) {
        Assert.assertTrue(String.valueOf(expected.getCause()), expected.getCause() instanceof ASMReadException);
        Assert.assertEquals(5, expected.getSuppressed().length);
      }
    }
  }

  @Test
  public void whenNoPermittedSubclassCanBeMadeTheFirstFailureIsTheCauseAndTheOthersAreSuppressed() {
    try {
      PermittedSubclasses.makeOne(AVehicle.class, new PermittedSubclasses.Maker() {
        public Object make(Class<?> permittedSubclass) {
          throw new IllegalStateException("cannot make " + permittedSubclass.getName());
        }
      });
    } catch (ReflectionException expected) {
      Assert.assertTrue(String.valueOf(expected.getCause()), expected.getCause() instanceof IllegalStateException);
      Assert.assertEquals(5, expected.getSuppressed().length);
      for (Class<?> tried : AVehicle.class.getPermittedSubclasses())
        Assert.assertTrue(expected.getMessage(), expected.getMessage().contains(tried.getName()));
      return;
    }
    Assert.fail("A sealed interface was made when no permitted subclass could be");
  }

  @Test
  public void whenTheMakerReturnsNullForEveryPermittedSubclassNoneIsMade() {
    Assert.assertNull(PermittedSubclasses.makeOne(AVehicle.class, new PermittedSubclasses.Maker() {
      public Object make(Class<?> permittedSubclass) {
        return null;
      }
    }));
  }

  @Test
  public void aSealedAbstractClassIsNotBuiltFromArgumentsMeantForItsOwnConstructor() {
    try {
      InstanceFactory.getInstance(PojoClassFactory.getPojoClass(AnAnimal.class));
    } catch (ReflectionException expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().contains(AnAnimal.class.getName()));
      Assert.assertTrue(expected.getMessage(), expected.getMessage().contains("sealed"));
      return;
    }
    Assert.fail("A sealed abstract class was built from arguments for its own constructor");
  }

  @Test
  public void equalsAndHashCodeTesterOnASealedAbstractClassSaysWhatToDo() {
    try {
      ValidatorBuilder.create().with(new EqualsAndHashCodeTester()).build()
          .validate(PojoClassFactory.getPojoClass(SealedSamples.ASealedValue.class));
    } catch (Throwable expected) {
      String report = describe(expected);
      Assert.assertTrue(report, report.contains(SealedSamples.ASealedValue.class.getName()));
      Assert.assertTrue(report, report.contains("it is sealed"));
      Assert.assertTrue(report, report.contains("FilterNonConcrete"));
      return;
    }
    Assert.fail("EqualsAndHashCodeTester passed on a sealed abstract class it cannot build");
  }

  @Test
  public void aPermittedSubclassAlreadyBeingMadeIsPassedOverForAnother() {
    for (int i = 0; i < DRAWS; i++) {
      ANode node = RandomFactory.getRandomValue(ANode.class);
      Assert.assertTrue(String.valueOf(node.child()), node.child() instanceof ALeaf);
    }
  }

  @Test
  public void anEnumWhoseConstantsHaveBodiesIsMadeFromItsConstants() {
    Assert.assertTrue(AnOperation.class.isSealed());
    Assert.assertFalse(PermittedSubclasses.areNeededFor(AnOperation.class));
    Set<Object> drawn = new HashSet<Object>();
    for (int i = 0; i < DRAWS; i++)
      drawn.add(RandomFactory.getRandomValue(AnOperation.class));
    Assert.assertEquals(Set.of(AnOperation.PLUS, AnOperation.MINUS), drawn);
  }

  @Test
  public void theClassOfAConstantOfASealedEnumIsRecognisedLeftOutAndMadeAsThatConstant() {
    Class<?> classOfPlus = AnOperation.PLUS.getClass();

    Assert.assertTrue(JavaTypes.isEnumConstantBody(classOfPlus));
    Assert.assertFalse(new FilterEnum().include(PojoClassFactory.getPojoClass(classOfPlus)));
    Assert.assertSame(AnOperation.PLUS, RandomFactory.getRandomValue(classOfPlus));
    Assert.assertSame(AnOperation.MINUS, RandomFactory.getRandomValue(AnOperation.MINUS.getClass()));
  }

  @Test
  public void aSealedClassThatIsNotAbstractIsMadeAsItself() {
    Assert.assertFalse(PermittedSubclasses.areNeededFor(AConcreteSealedPojo.class));
    Assert.assertEquals(Set.of(AConcreteSealedPojo.class), classesDrawn(AConcreteSealedPojo.class));
  }

  @Test
  public void theSeedRepeatsWhichPermittedSubclassIsChosen() {
    Assert.assertEquals(classSequence("repeat"), classSequence("repeat"));
  }

  private static List<Class<?>> classSequence(String key) {
    RandomSource.reseed(key);
    List<Class<?>> drawn = new ArrayList<Class<?>>();
    for (int i = 0; i < 50; i++)
      drawn.add(RandomFactory.getRandomValue(AVehicle.class).getClass());
    return drawn;
  }

  private static Set<Class<?>> classesDrawn(Class<?> sealed) {
    Set<Class<?>> drawn = new HashSet<Class<?>>();
    for (int i = 0; i < DRAWS; i++)
      drawn.add(RandomFactory.getRandomValue(sealed).getClass());
    return drawn;
  }

  private static String kindOf(AVehicle vehicle) {
    if (vehicle instanceof ACar)
      return "car";
    if (vehicle instanceof ABoat)
      return "boat";
    if (vehicle instanceof ABicycle)
      return "bicycle";
    if (vehicle instanceof AnAircraft && Proxy.isProxyClass(vehicle.getClass()))
      return "aircraft";
    if (vehicle instanceof ATruck && vehicle.getClass() != ATruck.class)
      return "truck";
    if (vehicle instanceof AFreightTrain)
      return "train";
    return "unexpected " + vehicle.getClass();
  }

  private static String describe(Throwable failure) {
    StringBuilder report = new StringBuilder();
    for (Throwable cause = failure; cause != null; cause = cause.getCause())
      report.append(cause).append('\n');
    return report.toString();
  }

  private static void validateGettersAndSetters(Class<?> type) {
    ValidatorBuilder.create().with(new GetterTester()).with(new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(type));
  }
}
