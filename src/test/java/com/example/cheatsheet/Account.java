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
package com.example.cheatsheet;

import java.nio.file.attribute.FileTime;

/**
 * Uses each naming the cheat sheet's validator is configured for.
 */
public class Account {
  private String mName;
  private boolean extensions;
  private String email;
  private FileTime lastLogin;

  public String getName() {
    return mName;
  }

  public void setName(String name) {
    mName = name;
  }

  public boolean hasExtensions() {
    return extensions;
  }

  public void setExtensions(boolean extensions) {
    this.extensions = extensions;
  }

  public String getEmail() {
    return email;
  }

  public Account withEmail(String email) {
    this.email = email;
    return this;
  }

  public FileTime getLastLogin() {
    return lastLogin;
  }

  public void setLastLogin(FileTime lastLogin) {
    this.lastLogin = lastLogin;
  }
}
