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

package com.openpojo.validation.utils;


import com.openpojo.business.identity.IdentityHandler;

/**
 * @author oshoukry
 * @deprecated A helper of OpenPojo's own testers, not part of the API from 2.0. For identity of your own, implement
 *     {@code IdentityHandler} and register it with {@code IdentityFactory.registerIdentityHandler(..)}. Removed in 2.0.
 */
@Deprecated
public class IdentityHandlerStub implements IdentityHandler {
  private final com.openpojo.validation.internal.utils.IdentityHandlerStub stub;

  public IdentityHandlerStub(Object ... instances) {
    stub = new com.openpojo.validation.internal.utils.IdentityHandlerStub(instances);
  }

  public boolean handlerFor(final Object object) {
    return stub.handlerFor(object);
  }

  public void validate(final Object object) {
  }

  public void setAreEqualReturn(final Boolean areEqualReturn) {
    stub.setAreEqualReturn(areEqualReturn);
  }

  public Boolean getAreEqualReturn() {
    return stub.getAreEqualReturn();
  }

  public boolean areEqual(final Object first, final Object second) {
    return stub.areEqual(first, second);
  }

  public void setHashCodeReturn(final Integer hashCodeReturn) {
    stub.setHashCodeReturn(hashCodeReturn);
  }

  public Integer getHashCodeReturn() {
    return stub.getHashCodeReturn();
  }

  public int generateHashCode(final Object object) {
    return stub.generateHashCode(object);
  }

  public void setToStringReturn(String toStringReturn) {
    stub.setToStringReturn(toStringReturn);
  }

  public String getToStringReturn() {
    return stub.getToStringReturn();
  }

  public String toString(final Object object) {
    return stub.toString(object);
  }
}
