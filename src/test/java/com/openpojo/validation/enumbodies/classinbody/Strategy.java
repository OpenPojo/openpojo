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

package com.openpojo.validation.enumbodies.classinbody;

/**
 * The body of its constant declares an anonymous class, {@code Strategy$1$1}, whose constructor takes the class of
 * the constant, {@code Strategy$1}.
 */
public enum Strategy {
  FAST {
    public Runnable task() {
      return new Runnable() {
        public void run() {
        }
      };
    }
  };

  public abstract Runnable task();
}
