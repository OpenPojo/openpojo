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

package com.openpojo.reflection.internal.bytecode.asm;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.java.bytecode.asm.ASMDetector;
import com.openpojo.reflection.java.bytecode.asm.ClassReaderFactory;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * Reads a class's bytecode with ASM to tell whether a method reads or writes a field. Each class file is read once,
 * the first time one of its methods is asked about; what is kept for the class is made of JDK types only, so it does
 * not keep OpenPojo's class loader alive.
 * <br>
 * This class is internal to OpenPojo and may change. It needs ASM 9 on the classpath.
 */
public final class FieldAccessReader {
  /** Among the fields a method reads or writes, stands for every field. */
  private static final String EVERY_FIELD = "*";
  /** Keys the fields set to a constant. */
  private static final String CONSTANTS = "constants";
  private static final String READS = "reads ";
  private static final String WRITES = "writes ";
  private static final String CALLS = "calls ";
  /** How ASM's ClassReader starts its message for a class file newer than it reads, followed by the version. */
  private static final String UNSUPPORTED_CLASS_FILE = "Unsupported class file ";

  private static final ClassValue<Map<String, Set<String>>> FIELD_ACCESSES =
      new ClassValue<Map<String, Set<String>>>() {
        @Override
        protected Map<String, Set<String>> computeValue(Class<?> type) {
          final FieldAccesses fieldAccesses = new FieldAccesses(type);
          ClassReaderFactory.getClassReader(type)
              .accept(fieldAccesses, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
          return fieldAccesses.byMethod();
        }
      };

  private FieldAccessReader() {
    throw new UnsupportedOperationException(FieldAccessReader.class.getName() + " should not be constructed!");
  }

  /**
   * @param field
   *     a field.
   * @param methodName
   *     the name of a method of the field's class.
   * @param parameterTypes
   *     its parameters. Every method of the class with this name and these parameters is read, whatever it returns, so
   *     a bridge method the compiler added counts as the method it calls.
   * @return true when the method reads the field, itself or through a method of its class it calls (a lambda body
   * included, a constructor not), when it calls a class of its nest that may reach the instance, whose class file is
   * not read, or when the field is set to a constant, which the compiler puts in its place wherever it is read.
   * @throws ReflectionException
   *     when the class file cannot be read, as for a class defined at run time.
   */
  public static boolean reads(Field field, String methodName, Class<?>[] parameterTypes) {
    final Map<String, Set<String>> fieldAccesses = of(field, methodName, "reads");
    return fieldAccesses.get(CONSTANTS).contains(key(field))
        || uses(fieldAccesses, READS, field, methodName, parameterTypes);
  }

  /**
   * @param field
   *     a field.
   * @param methodName
   *     the name of a method of the field's class.
   * @param parameterTypes
   *     its parameters, as for {@link #reads(Field, String, Class[])}.
   * @return true when the method writes the field, on any instance of the class, itself or through a method of its
   * class it calls (a lambda body included, a constructor not); when it makes an instance of the class, as a wither
   * that returns a copy with the value does; or when it calls a class of its nest that may reach the instance, whose
   * class file is not read.
   * @throws ReflectionException
   *     when the class file cannot be read, as for a class defined at run time.
   */
  public static boolean writes(Field field, String methodName, Class<?>[] parameterTypes) {
    return uses(of(field, methodName, "writes"), WRITES, field, methodName, parameterTypes);
  }

  /**
   * @return what is kept for the class once it is read.
   */
  static Object keptFor(Class<?> clazz) {
    return FIELD_ACCESSES.get(clazz);
  }

  private static Map<String, Set<String>> of(Field field, String methodName, String use) {
    final Class<?> clazz = field.getDeclaringClass();
    try {
      return FIELD_ACCESSES.get(clazz);
    } catch (RuntimeException unreadable) {
      throw ReflectionException.getInstance("Cannot read the bytecode of class [" + clazz.getName() + "] to tell"
          + " whether [" + methodName + "] " + use + " field [" + field.getName() + "]" + why(unreadable), unreadable);
    }
  }

  private static String asmVersionFound() {
    final String version = ASMDetector.getInstance().getVersion().getVersion();
    return version == null ? "an unreadable version" : version;
  }

  /**
   * @return the first number in ASM's message, "Unsupported class file major version 99" or "... version 99.0".
   */
  private static String majorVersionIn(String message) {
    int start = 0;
    while (start < message.length() && !Character.isDigit(message.charAt(start)))
      start++;
    int end = start;
    while (end < message.length() && Character.isDigit(message.charAt(end)))
      end++;
    return message.substring(start, end);
  }

  /**
   * ASM reads class files up to the version it was released with: ASM 9.0 stops at Java 16's.
   */
  private static String why(Throwable unreadable) {
    for (Throwable cause = unreadable; cause != null; cause = cause.getCause()) {
      final String message = cause.getMessage();
      if (cause instanceof IllegalArgumentException && message != null && message.startsWith(UNSUPPORTED_CLASS_FILE))
        return ": its class file is version [" + majorVersionIn(message) + "], newer than ASM ["
            + asmVersionFound() + "] reads. Put a later ASM 9 (org.ow2.asm:asm) on"
            + " the classpath";
    }
    return "";
  }

  /**
   * Starts from every method of the class with this name and these parameters, and follows the methods of the class
   * they call however deep, until one uses the field.
   */
  private static boolean uses(Map<String, Set<String>> fieldAccesses, String use, Field field, String methodName,
                              Class<?>[] parameterTypes) {
    final String fieldKey = key(field);
    final String method = CALLS + methodName + parametersDescriptor(parameterTypes);
    final Deque<String> toVisit = new ArrayDeque<String>();
    for (String key : fieldAccesses.keySet())
      if (key.startsWith(method))
        toVisit.add(key.substring(CALLS.length()));
    final Set<String> visited = new HashSet<String>();
    while (!toVisit.isEmpty()) {
      final String next = toVisit.poll();
      final Set<String> called = fieldAccesses.get(CALLS + next);
      if (!visited.add(next) || called == null)
        continue;
      final Set<String> used = fieldAccesses.get(use + next);
      if (used.contains(fieldKey) || used.contains(EVERY_FIELD))
        return true;
      toVisit.addAll(called);
    }
    return false;
  }


  private static String key(Field field) {
    return field.getName() + ':' + Type.getDescriptor(field.getType());
  }

  private static String parametersDescriptor(Class<?>[] parameterTypes) {
    final StringBuilder descriptor = new StringBuilder("(");
    for (Class<?> parameterType : parameterTypes)
      descriptor.append(Type.getDescriptor(parameterType));
    return descriptor.append(')').toString();
  }

  /**
   * Notes, for each method of the class, which fields of the class it reads and writes itself, or every field when it
   * hands the instance to code whose class file is not read; which methods of the class it calls, lambda bodies
   * included; and which fields are set to a constant.
   */
  private static final class FieldAccesses extends ClassVisitor {
    private static final Set<String> FIELD_HANDLES = new HashSet<String>(Arrays.asList(
        "java/util/concurrent/atomic/AtomicIntegerFieldUpdater", "java/util/concurrent/atomic/AtomicLongFieldUpdater",
        "java/util/concurrent/atomic/AtomicReferenceFieldUpdater", "java/lang/invoke/VarHandle"));

    private final String owner;
    private final String ownerDescriptor;
    private final Set<String> supertypes = new HashSet<String>();
    private final Map<String, Set<String>> calls = new HashMap<String, Set<String>>();
    private final Map<String, Set<String>> fieldsRead = new HashMap<String, Set<String>>();
    private final Map<String, Set<String>> fieldsWritten = new HashMap<String, Set<String>>();
    private final Map<String, Set<String>> staticMembersCalled = new HashMap<String, Set<String>>();
    private final Set<String> staticMembersHandedTheInstance = new HashSet<String>();
    private final Set<String> constants = new HashSet<String>();
    private final Set<String> staticMembers = new HashSet<String>();
    private String topLevel;

    private FieldAccesses(Class<?> type) {
      super(Opcodes.ASM9);
      this.owner = Type.getInternalName(type);
      this.ownerDescriptor = "L" + owner + ";";
      this.topLevel = topLevelOf(owner);
      addSupertypes(type);
    }

    private void addSupertypes(Class<?> type) {
      if (type.getSuperclass() != null && supertypes.add(Type.getInternalName(type.getSuperclass())))
        addSupertypes(type.getSuperclass());
      for (Class<?> anInterface : type.getInterfaces())
        if (supertypes.add(Type.getInternalName(anInterface)))
          addSupertypes(anInterface);
    }

    /**
     * A nested class of Java 11 or later names its nest host, which is visited next; one that names none is top
     * level, whatever its name.
     */
    @Override
    public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
      if ((version & 0xFFFF) >= Opcodes.V11)
        topLevel = owner;
    }

    @Override
    public void visitNestHost(String nestHost) {
      topLevel = nestHost;
    }

    /**
     * The class file names every nested class it refers to, before its methods: a static member class cannot reach an
     * instance of the class it is nested in unless it is handed one.
     */
    @Override
    public void visitInnerClass(String name, String outerName, String innerName, int access) {
      if ((access & Opcodes.ACC_STATIC) != 0 && outerName != null)
        staticMembers.add(name);
    }

    /**
     * A final field of a primitive type or String set to a constant has its value in the class file: the compiler puts
     * that value where the field is read, so no instruction reads it.
     */
    @Override
    public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
      if (value != null)
        constants.add(name + ':' + descriptor);
      return null;
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                     String[] exceptions) {
      final String method = name + descriptor;
      final Set<String> called = new HashSet<String>();
      final Set<String> read = new HashSet<String>();
      final Set<String> written = new HashSet<String>();
      final Set<String> staticMembersItCalls = new HashSet<String>();
      calls.put(method, called);
      fieldsRead.put(method, read);
      fieldsWritten.put(method, written);
      staticMembersCalled.put(method, staticMembersItCalls);
      return new MethodVisitor(Opcodes.ASM9) {
        @Override
        public void visitFieldInsn(int opcode, String insnOwner, String insnName, String insnDescriptor) {
          if (!owner.equals(insnOwner))
            return;
          if (opcode == Opcodes.GETFIELD || opcode == Opcodes.GETSTATIC)
            read.add(insnName + ':' + insnDescriptor);
          else
            written.add(insnName + ':' + insnDescriptor);
        }

        /**
         * Making an instance of another class runs no code until its constructor is called, as a call.
         */
        @Override
        public void visitTypeInsn(int opcode, String type) {
          if (opcode == Opcodes.NEW && owner.equals(type))
            written.add(EVERY_FIELD);
        }

        @Override
        public void visitMethodInsn(int opcode, String insnOwner, String insnName, String insnDescriptor,
                                    boolean isInterface) {
          noteCall(insnOwner, insnName, insnDescriptor,
              opcode == Opcodes.INVOKEVIRTUAL || opcode == Opcodes.INVOKEINTERFACE);
        }

        /**
         * A method handle refers to a field, as a record's toString() does to its components, or to a method.
         */
        @Override
        public void visitInvokeDynamicInsn(String insnName, String insnDescriptor, Handle bootstrapMethod,
                                           Object... bootstrapArguments) {
          for (Object argument : bootstrapArguments)
            if (argument instanceof Handle)
              noteHandle((Handle) argument);
        }

        private void noteHandle(Handle handle) {
          final int tag = handle.getTag();
          if (tag == Opcodes.H_GETFIELD || tag == Opcodes.H_GETSTATIC) {
            if (owner.equals(handle.getOwner()))
              read.add(handle.getName() + ':' + handle.getDesc());
          } else if (tag == Opcodes.H_PUTFIELD || tag == Opcodes.H_PUTSTATIC) {
            if (owner.equals(handle.getOwner()))
              written.add(handle.getName() + ':' + handle.getDesc());
          } else
            noteCall(handle.getOwner(), handle.getName(), handle.getDesc(),
                tag == Opcodes.H_INVOKEVIRTUAL || tag == Opcodes.H_INVOKEINTERFACE);
        }

        /**
         * A call of a method of the class is followed, and so is one the class may override, made on a reference to a
         * supertype. A constructor of the class is not: it works on a new instance, as a wither's copy, which counts
         * as writing every field. A call into code whose class file is not read counts as using every field when it
         * may reach the instance.
         */
        private void noteCall(String callOwner, String callName, String callDescriptor, boolean virtual) {
          if (owner.equals(callOwner)) {
            if ("<init>".equals(callName))
              written.add(EVERY_FIELD);
            else if (!callName.startsWith("<"))
              called.add(callName + callDescriptor);
            return;
          }
          if (virtual && supertypes.contains(callOwner))
            called.add(callName + callDescriptor);
          if (mayReachTheInstance(callOwner, callDescriptor))
            usesEveryField(read, written);
          else if (staticMembers.contains(callOwner) && isInTheNest(callOwner))
            staticMembersItCalls.add(callOwner);
        }
      };
    }

    /**
     * A call into code whose class file is not read may reach the instance, and is taken to read and write every
     * field, when it is handed an instance of the class; when it goes through a field updater or a VarHandle; or when
     * it calls a class of the nest that holds or reaches one: an inner, local or anonymous class, which holds the
     * instance it was made by, or the class the class is nested in. A static nested class, as a value type or an enum,
     * reaches it only if it is handed one, here or anywhere in the class, as by a constructor: casting to it or calling
     * its methods otherwise runs none of the class's code.
     */
    private boolean mayReachTheInstance(String type, String descriptor) {
      final int parametersEnd = descriptor.indexOf(')');
      final boolean handedTheInstance = parametersEnd > 0
          && descriptor.substring(0, parametersEnd).contains(ownerDescriptor);
      if (handedTheInstance && staticMembers.contains(type))
        staticMembersHandedTheInstance.add(type);
      return handedTheInstance || FIELD_HANDLES.contains(type) || isInTheNest(type) && !staticMembers.contains(type);
    }

    private boolean isInTheNest(String type) {
      return !type.equals(owner) && (type.equals(topLevel) || type.startsWith(topLevel + "$"));
    }

    /**
     * Before Java 11, the top-level class of a nested one is the name up to the first $ after the package: a top-level
     * class may have a $ in its package or start with one.
     */
    private static String topLevelOf(String internalName) {
      final int nested = internalName.indexOf('$', internalName.lastIndexOf('/') + 2);
      return nested < 0 ? internalName : internalName.substring(0, nested);
    }

    private static void usesEveryField(Set<String> read, Set<String> written) {
      read.add(EVERY_FIELD);
      written.add(EVERY_FIELD);
    }

    /**
     * @return for each method of the class, under {@code CALLS}, {@code READS} and {@code WRITES} + the method, the
     * methods it calls and the fields it reads and writes itself, or {@code EVERY_FIELD}; and under {@code CONSTANTS},
     * the fields set to a constant. What a method reaches through the methods it calls is worked out when asked.
     */
    private Map<String, Set<String>> byMethod() {
      final Map<String, Set<String>> byMethod = new HashMap<String, Set<String>>();
      for (String method : calls.keySet()) {
        if (!Collections.disjoint(staticMembersCalled.get(method), staticMembersHandedTheInstance))
          usesEveryField(fieldsRead.get(method), fieldsWritten.get(method));
        byMethod.put(CALLS + method, Collections.unmodifiableSet(calls.get(method)));
        byMethod.put(READS + method, Collections.unmodifiableSet(fieldsRead.get(method)));
        byMethod.put(WRITES + method, Collections.unmodifiableSet(fieldsWritten.get(method)));
      }
      byMethod.put(CONSTANTS, Collections.unmodifiableSet(constants));
      return Collections.unmodifiableMap(byMethod);
    }
  }
}
