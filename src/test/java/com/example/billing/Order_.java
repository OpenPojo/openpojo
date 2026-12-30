/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

package com.example.billing;

import java.math.BigDecimal;

import com.example.jpa.SingularAttribute;

/**
 * The shape of the class a JPA metamodel generator writes for {@link Order}, without its {@code @StaticMetamodel}
 * annotation: the build of these samples does not have the JPA API.
 */
public abstract class Order_ {
  public static volatile SingularAttribute<Order, Long> id;
  public static volatile SingularAttribute<Order, Customer> customer;
  public static volatile SingularAttribute<Order, BigDecimal> total;

  public static final String ID = "id";
  public static final String CUSTOMER = "customer";
  public static final String TOTAL = "total";
}
