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

package com.openpojo.validation.test.impl.sampleclasses.twovalues;

/**
 * A final field of a type whose random values differ until the field's getter has run: every Token made after that
 * equals the one the getter returned, so the constructor argument has no other value. The tokens made and the
 * instances built since then are counted.
 */
public final class AFinalFieldOfATypeThatStopsVarying {
  private static Integer idTheGetterReturned;
  private static int nextId;
  private static int tokensMadeSince;
  private static int instancesBuiltSince;
  private final Token token;

  public AFinalFieldOfATypeThatStopsVarying(Token token) {
    if (idTheGetterReturned != null)
      instancesBuiltSince++;
    this.token = token;
  }

  public Token getToken() {
    idTheGetterReturned = token.id;
    return token;
  }

  public static void startVarying() {
    idTheGetterReturned = null;
    tokensMadeSince = 0;
    instancesBuiltSince = 0;
  }

  public static int countTokensMadeSinceTheGetterRan() {
    return tokensMadeSince;
  }

  public static int countInstancesBuiltSinceTheGetterRan() {
    return instancesBuiltSince;
  }

  public static final class Token {
    private final int id;

    public Token() {
      if (idTheGetterReturned == null) {
        id = nextId++;
      } else {
        id = idTheGetterReturned;
        tokensMadeSince++;
      }
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Token && id == ((Token) other).id;
    }

    @Override
    public int hashCode() {
      return id;
    }
  }
}
