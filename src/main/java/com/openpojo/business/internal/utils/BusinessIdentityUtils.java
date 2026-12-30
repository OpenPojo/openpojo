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

package com.openpojo.business.internal.utils;

import java.lang.reflect.Array;

import com.openpojo.business.internal.cache.BusinessKeyField;

/**
 * This class is just a utility class that holds a few utilities needed by various classes in the business package.
 *
 * @author oshoukry
 */
public class BusinessIdentityUtils {
  private BusinessIdentityUtils() {
    throw new UnsupportedOperationException(BusinessIdentityUtils.class.getName() + " should not be constructed!");
  }

  /**
   * This method checks if two objects are of the same class.
   *
   * @param first
   *     First object to check.
   * @param second
   *     Second object to check.
   * @return True if both have the same class, false otherwise.
   */
  public static boolean sameClass(final Object first, final Object second) {
    return first.getClass() == second.getClass();
  }

  /**
   * This method checks if two object point to the same instance.
   *
   * @param first
   *     First object to check.
   * @param second
   *     Second object to check.
   * @return True if both first and second point to the same instance, false otherwise.
   */
  public static boolean sameInstance(final Object first, final Object second) {
    return first == second;
  }

  /**
   * Perform Equality between two PojoFields' instances.
   * This is different from regular equals implementation that it will return true
   * if both fields are null, as well as it takes into account case based equality for character sequences.
   *
   * @param pojoField
   *     The pojoField to perform the equality on.
   * @param first
   *     The first instance that contains this PojoField.
   * @param second
   *     The second instance that contains this PojoField.
   * @param caseSensitive
   *     Whether or not to compare ignoring case.
   * @return True if they are equal or if they are both null.
   */
  public static boolean areEqual(final BusinessKeyField pojoField, final Object first, final Object second, final boolean
      caseSensitive) {
    return areValuesEqual(pojoField.get(first), pojoField.get(second), caseSensitive);
  }

  /**
   * The same comparison as {@link #areEqual(BusinessKeyField, Object, Object, boolean)}, of values already read.
   */
  static boolean areValuesEqual(final Object first, final Object second, final boolean caseSensitive) {
    if (first == second)
      return true;

    if (first == null || second == null) {
      return false;
    }

    if (first.getClass().isArray() && second.getClass().isArray()) {
      if (Array.getLength(first) != Array.getLength(second)) {
        return false;
      }

      boolean runningEquality = true;
      for (int idx = 0; idx < Array.getLength(first); idx++) {
        runningEquality = runningEquality
            && areValuesEqual(Array.get(first, idx), Array.get(second, idx), caseSensitive);
      }
      return runningEquality;
    }

    if (!caseSensitive && isCharacterBased(first) && isCharacterBased(second)) {
      return first.toString().equalsIgnoreCase(second.toString());
    }

    return first.equals(second);
  }

  /**
   * Generate HashCode on field value.
   *
   * @param pojoField
   *     The pojoField to get the hashCode for.
   * @param instance
   *     The instance to pull the field value out of.
   * @param caseSensitive
   *     Whether or not to ignore case while generating hash code.
   * @return The generated HashCode.
   */
  public static int getHashCode(final BusinessKeyField pojoField, final Object instance, final boolean caseSensitive) {
    return getValueHashCode(pojoField.get(instance), caseSensitive);
  }

  /**
   * The same hash code as {@link #getHashCode(BusinessKeyField, Object, boolean)}, of a value already read.
   */
  static int getValueHashCode(final Object data, final boolean caseSensitive) {
    if (data == null) {
      return 0;
    }

    return doHashCode(data, caseSensitive);
  }

  private static int doHashCode(Object data, boolean caseSensitive) {
    if (data == null) {
      return 1;
    }

    if (data.getClass().isArray()) {
      final int prime = 31;
      int result = 1;

      for (int idx = 0; idx < Array.getLength(data); idx++) {
        result = prime * result + doHashCode(Array.get(data, idx), caseSensitive);
      }

      return result;
    }

    if (!caseSensitive && isCharacterBased(data)) {
      return hashIgnoringCase(data.toString());
    }

    return data.hashCode();
  }

  /**
   * The hash code of the folded text, as {@link #foldCase(String)} folds it, calculated without building that text.
   *
   * @param text
   *     The text to hash.
   * @return The hash code of the folded text.
   */
  private static int hashIgnoringCase(final String text) {
    int hash = 0;
    for (int idx = 0; idx < text.length(); idx++) {
      final char character = text.charAt(idx);
      if (Character.isSurrogate(character)) {
        return foldCase(text).hashCode(); // a supplementary letter folds as a pair of chars, not char by char
      }
      hash = 31 * hash + Folded.CHARS[character];
    }
    return hash;
  }

  /**
   * Each char folded, at the index of the char: far faster than folding every char of every key hashed. In a class of
   * its own, so the JVM builds it when the first case-insensitive text is hashed, and never in a JVM that hashes none
   * (#317).
   * <br>
   * The loop that fills it is here, so PIT leaves it out as code only a static initialiser runs. {@code fold} is not:
   * JDK 11 runs a call into a class that is still being initialised slowly, and the table took 21 ms to build where it
   * takes 4. {@code CHARS} is not private, or every char hashed would be read through a generated accessor on Java 8.
   */
  private static final class Folded {
    static final char[] CHARS = foldEveryChar();

    private static char[] foldEveryChar() {
      final char[] folded = new char[Character.MAX_VALUE + 1];
      for (int character = 0; character < folded.length; character++) {
        folded[character] = (char) fold(character);
      }
      return folded;
    }
  }

  private static int fold(final int codePoint) {
    return Character.toLowerCase(Character.toUpperCase(codePoint));
  }

  /**
   * Folds case as {@link String#equalsIgnoreCase(String)} does, whatever the default locale, so well-formed texts equal
   * ignoring case fold to the same text. It folds code points, not chars: newer JDKs also ignore the case of
   * supplementary characters, where JDK 8 and 11 find them different.
   *
   * @param text
   *     The text to fold.
   * @return The folded text.
   */
  private static String foldCase(final String text) {
    final StringBuilder folded = new StringBuilder(text.length());
    int codePoint;
    for (int idx = 0; idx < text.length(); idx += Character.charCount(codePoint)) {
      codePoint = text.codePointAt(idx);
      folded.appendCodePoint(fold(codePoint));
    }
    return folded.toString();
  }

  /**
   * This method holds the logic needed to determine that a type is of character
   * (i.e. its contents can be pulled out using toString)
   *
   * @param data
   *     The data to be checked.
   * @return True if data is of type Character or CharSequence, false otherwise.
   */
  private static boolean isCharacterBased(final Object data) {
    return data instanceof Character || data instanceof CharSequence;
  }
}
