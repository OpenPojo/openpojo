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

package com.openpojo.registry;

/**
 * This is the internal parent interface for all services registered in the registry. Under construction please don't
 * use.
 *
 * @author oshoukry
 * @deprecated Never finished, and not part of the API from 2.0. Removed in 2.0.
 */
@Deprecated
public interface Service {

  /**
   * The name of the service.
   *
   * @return the name of the service.
   */
  String getName();

}
