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

/**
 * Sealed hierarchies with every kind of permitted subclass (#196). Each permits clause is left out, so the compiler
 * permits the subtypes declared here.
 */
public final class SealedSamples {

  private SealedSamples() {
  }

  /**
   * Permits a final class, a record, an enum, a non-sealed interface, a non-sealed abstract class and a sealed
   * interface.
   */
  public sealed interface AVehicle {
  }

  public static final class ACar implements AVehicle {
    private String model;

    public String getModel() {
      return model;
    }

    public void setModel(String model) {
      this.model = model;
    }
  }

  public record ABoat(int length) implements AVehicle {
  }

  public enum ABicycle implements AVehicle {
    ROAD, MOUNTAIN
  }

  public non-sealed interface AnAircraft extends AVehicle {
    String callSign();
  }

  public abstract static non-sealed class ATruck implements AVehicle {
    private int axles;

    public int getAxles() {
      return axles;
    }

    public void setAxles(int axles) {
      this.axles = axles;
    }
  }

  public sealed interface ATrain extends AVehicle {
  }

  public static final class AFreightTrain implements ATrain {
  }

  /**
   * Permits a final class and a sealed abstract class.
   */
  public abstract static sealed class AnAnimal {
    private String name;

    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = name;
    }
  }

  public static final class ADog extends AnAnimal {
  }

  public abstract static sealed class ABird extends AnAnimal {
  }

  public static final class AParrot extends ABird {
  }

  /**
   * Its only permitted subclass cannot be constructed.
   */
  public sealed interface AnUnbuildable {
  }

  public static final class ABrokenPart implements AnUnbuildable {
    public ABrokenPart() {
      throw new IllegalStateException("broken on purpose");
    }
  }

  /**
   * One of its permitted subclasses cannot be constructed, the other can.
   */
  public sealed interface AHalfBuildable {
  }

  public static final class AnotherBrokenPart implements AHalfBuildable {
    public AnotherBrokenPart() {
      throw new IllegalStateException("broken on purpose");
    }
  }

  public static final class AWorkingPart implements AHalfBuildable {
  }

  /**
   * A sealed abstract class with an equals and hashCode of its own.
   */
  public abstract static sealed class ASealedValue {
    private String name;

    @Override
    public boolean equals(Object other) {
      return other instanceof ASealedValue && java.util.Objects.equals(name, ((ASealedValue) other).name);
    }

    @Override
    public int hashCode() {
      return java.util.Objects.hashCode(name);
    }
  }

  public static final class AFinalValue extends ASealedValue {
  }

  /**
   * A sealed interface whose record refers back to it.
   */
  public sealed interface ATree {
  }

  public record ANode(ATree child) implements ATree {
  }

  public record ALeaf(int value) implements ATree {
  }

  /**
   * Its constants have bodies, which makes it sealed and, with its abstract method, abstract.
   */
  public enum AnOperation {
    PLUS {
      int apply(int a, int b) {
        return a + b;
      }
    },
    MINUS {
      int apply(int a, int b) {
        return a - b;
      }
    };

    abstract int apply(int a, int b);
  }

  /**
   * A sealed class that is not abstract, so it is made as itself.
   */
  public static sealed class AConcreteSealedPojo {
    private String name;

    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = name;
    }
  }

  public static final class AConcretePermittedPojo extends AConcreteSealedPojo {
  }

  public static class AGarage {
    private AVehicle vehicle;
    private AnAnimal pet;
    private ASealedShape sign;

    public AVehicle getVehicle() {
      return vehicle;
    }

    public void setVehicle(AVehicle vehicle) {
      this.vehicle = vehicle;
    }

    public AnAnimal getPet() {
      return pet;
    }

    public void setPet(AnAnimal pet) {
      this.pet = pet;
    }

    public ASealedShape getSign() {
      return sign;
    }

    public void setSign(ASealedShape sign) {
      this.sign = sign;
    }
  }

  public record ARecordOfSealedTypes(ASealedShape shape, AnAnimal animal) {
  }
}
