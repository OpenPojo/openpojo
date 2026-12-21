---
hide:
  - navigation
  - toc
---

<div class="op-hero" markdown>
<img class="op-hero__logo" src="assets/logo.svg" alt="">
<div markdown>
<h1>OpenPojo</h1>
<p class="op-hero__tagline">POJO testing and identity management, made trivial.</p>

[Start the tutorial](tutorial/index.md){ .md-button .md-button--primary }
[Cheat sheet](reference/cheat-sheet.md){ .md-button }
</div>
</div>

One test checks every class in a package. Add a class, or a field, and it's tested:

```java
--8<-- "tutorial/WholePackageTest.java:core"
```

<div class="op-cards">
<a class="op-card op-card--mint" href="tutorial/"><strong>New here?</strong><span>A tutorial in eight short steps, about three minutes each.</span></a>
<a class="op-card op-card--yellow" href="reference/cheat-sheet/"><strong>Need it now?</strong><span>Every common snippet on one page.</span></a>
<a class="op-card op-card--pink" href="troubleshooting/"><strong>A test failed?</strong><span>Find the message you got, and the fix.</span></a>
<a class="op-card op-card--lavender" href="guides/upgrading/"><strong>On 0.9.1?</strong><span>Upgrade in three steps.</span></a>
</div>

## What it does

<div class="op-features">
<div><strong>Tests getters and setters</strong><span>Fills each field with random values, and checks that accessors store and return them.</span></div>
<div><strong>Tests equals and hashCode</strong><span>Whether you wrote them, your IDE did, Lombok did, or they're a record's.</span></div>
<div><strong>Writes equals and hashCode for you</strong><span>Mark the fields that identify an object with <code>@BusinessKey</code>.</span></div>
<div><strong>Reports everything at once</strong><span>One failure lists every problem, with the seed that repeats the run.</span></div>
</div>

<ul class="op-facts">
<li>Java 8 to 27</li>
<li>Records and sealed types</li>
<li>No required dependencies</li>
<li>JUnit, TestNG or any test framework</li>
<li>Apache 2.0</li>
</ul>
