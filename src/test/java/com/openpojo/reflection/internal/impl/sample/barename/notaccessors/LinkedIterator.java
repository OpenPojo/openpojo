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

package com.openpojo.reflection.internal.impl.sample.barename.notaccessors;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * next() is Iterator's: it moves on to the following node, whatever the field next holds. Since it narrows Iterator's
 * return type, the compiler adds a bridge next() returning Object, which a Node can be assigned to.
 */
public class LinkedIterator implements Iterator<String> {
  private Node next;

  public LinkedIterator() {
  }

  public LinkedIterator(String... items) {
    for (int i = items.length - 1; i >= 0; i--)
      next = new Node(items[i], next);
  }

  public boolean hasNext() {
    return next != null;
  }

  public String next() {
    if (next == null)
      throw new NoSuchElementException();
    Node current = next;
    next = current.following;
    return current.item;
  }

  public void remove() {
    throw new UnsupportedOperationException("remove");
  }

  private static final class Node {
    private final String item;
    private final Node following;

    private Node(String item, Node following) {
      this.item = item;
      this.following = following;
    }
  }
}
