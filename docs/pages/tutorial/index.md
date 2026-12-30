# Learn

Six steps on a small shop's model. Each ends with a passing test.

<div class="op-cards">
<a class="op-card op-card--mint" href="first-test/"><strong>1. First test</strong><span>Getters, setters, failures.</span></a>
<a class="op-card op-card--mint" href="whole-package/"><strong>2. A whole package</strong><span>One test, every class.</span></a>
<a class="op-card op-card--yellow" href="immutable-classes/"><strong>3. Immutable classes</strong><span>Constructors and records.</span></a>
<a class="op-card op-card--yellow" href="equals-and-hashcode/"><strong>4. equals and hashCode</strong><span>Test the ones you wrote.</span></a>
<a class="op-card op-card--pink" href="identity/"><strong>5. Identity</strong><span>Or never write them.</span></a>
<a class="op-card op-card--lavender" href="extending/"><strong>6. Extend it</strong><span>Your types, your rules.</span></a>
</div>

The classes and tests these pages show are in
[src/test/java/com/example](https://github.com/OpenPojo/openpojo/tree/master/src/test/java/com/example), most of them
under `tutorial`; the record of step 3 is in
[src/test/java17/com/example](https://github.com/OpenPojo/openpojo/tree/master/src/test/java17/com/example).

=== "Maven"

    ```xml
    <dependency>
      <groupId>com.openpojo</groupId>
      <artifactId>openpojo</artifactId>
      <version>1.0.0</version>
      <scope>test</scope>
    </dependency>
    ```

=== "Gradle"

    ```groovy
    testImplementation 'com.openpojo:openpojo:1.0.0'
    ```
