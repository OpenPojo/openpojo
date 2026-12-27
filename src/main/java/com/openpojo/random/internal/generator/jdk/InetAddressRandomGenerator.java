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

package com.openpojo.random.internal.generator.jdk;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collection;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.random.exception.RandomGeneratorException;

/**
 * Makes an IPv4 or IPv6 address from random bytes, and a socket address from one and a random port. No name lookup is
 * done.
 *
 * @author oshoukry
 */
public final class InetAddressRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { InetAddress.class, Inet4Address.class, Inet6Address.class,
      InetSocketAddress.class, SocketAddress.class };
  private static final int IPV4_LENGTH = 4;
  private static final int IPV6_LENGTH = 16;
  private static final int NO_SCOPE_ID = -1;
  private static final int PORTS = 65536;
  private static final InetAddressRandomGenerator INSTANCE = new InetAddressRandomGenerator();

  public static InetAddressRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    if (type == InetSocketAddress.class || type == SocketAddress.class)
      return new InetSocketAddress(anyAddress(), RandomSource.getRandom().nextInt(PORTS));
    if (type == Inet4Address.class)
      return ipv4();
    if (type == Inet6Address.class)
      return ipv6();
    return anyAddress();
  }

  private static InetAddress anyAddress() {
    return RandomSource.getRandom().nextBoolean() ? ipv4() : ipv6();
  }

  private static InetAddress ipv4() {
    try {
      return InetAddress.getByAddress(randomBytes(IPV4_LENGTH));
    } catch (UnknownHostException wrongLength) {
      throw RandomGeneratorException.getInstance("Failed to make an IPv4 address", wrongLength);
    }
  }

  private static InetAddress ipv6() {
    try {
      return Inet6Address.getByAddress(null, randomBytes(IPV6_LENGTH), NO_SCOPE_ID);
    } catch (UnknownHostException wrongLength) {
      throw RandomGeneratorException.getInstance("Failed to make an IPv6 address", wrongLength);
    }
  }

  private static byte[] randomBytes(final int length) {
    final byte[] bytes = new byte[length];
    RandomSource.getRandom().nextBytes(bytes);
    return bytes;
  }

  private InetAddressRandomGenerator() {
  }
}
