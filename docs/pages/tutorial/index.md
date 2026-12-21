# Tutorial

You'll test the model of a small online shop: customers, orders, money, products and shipments. Each step takes about
three minutes and ends with a test that passes. Every step stands on its own, so skip the ones you don't need.

<div class="op-cards">
<a class="op-card op-card--mint" href="first-test/"><strong>1. Your first test</strong><span>Getters and setters of one class.</span></a>
<a class="op-card op-card--mint" href="reading-failures/"><strong>2. When it fails</strong><span>Read the report, and repeat the run.</span></a>
<a class="op-card op-card--yellow" href="whole-package/"><strong>3. A whole package</strong><span>One test for every class, and filters.</span></a>
<a class="op-card op-card--yellow" href="immutable-classes/"><strong>4. Immutable classes</strong><span>Final fields, constructors and records.</span></a>
<a class="op-card op-card--pink" href="equals-and-hashcode/"><strong>5. equals and hashCode</strong><span>Test the ones you wrote.</span></a>
<a class="op-card op-card--pink" href="identity/"><strong>6. Identity</strong><span>Let OpenPojo write them.</span></a>
<a class="op-card op-card--lavender" href="random-values/"><strong>7. Random values</strong><span>When a type needs valid input.</span></a>
<a class="op-card op-card--lavender" href="your-own-rule/"><strong>8. Your own rule</strong><span>Check what matters to your team.</span></a>
</div>

You need a Java project with JUnit 4 and OpenPojo on the test classpath:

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

Any test framework works; the tutorial uses JUnit 4.
