---
hide:
  - navigation
  - toc
---

<div class="op-hero" markdown>
<img class="op-hero__logo" src="assets/logo.svg" alt="">
<div markdown>
<h1>OpenPojo</h1>
<p class="op-hero__tagline">One test checks every POJO in a package.</p>

[Get started](tutorial/index.md){ .md-button .md-button--primary }
[How it works](how-it-works/index.md){ .md-button }
</div>
</div>

```java
--8<-- "tutorial/WholePackageTest.java:core"
```

```mermaid
flowchart LR
  P["com.example.shop"] --> C["Customer, Order, …"]
  C --> R["Rules<br/><small>is it built right?</small>"]
  C --> T["Testers<br/><small>does it behave?</small>"]
  R --> X(["One report"])
  T --> X
  classDef r fill:#73ffa5,stroke:#111,color:#111
  classDef t fill:#ffe598,stroke:#111,color:#111
  classDef x fill:#fca8e6,stroke:#111,color:#111
  class R r
  class T t
  class X x
```

Add a field and forget its setter: the test fails. You never touch the test.

<div class="op-cards">
<a class="op-card op-card--mint" href="tutorial/"><strong>Learn</strong><span>6 steps, 15 minutes.</span></a>
<a class="op-card op-card--yellow" href="how-it-works/"><strong>How it works</strong><span>The parts, in diagrams.</span></a>
<a class="op-card op-card--pink" href="troubleshooting/"><strong>A test failed?</strong><span>Find your message.</span></a>
<a class="op-card op-card--lavender" href="guides/upgrading/"><strong>On 0.9.1?</strong><span>Upgrade in 3 steps.</span></a>
</div>

<ul class="op-facts">
<li>Java 8 to 27</li>
<li>Records and sealed types</li>
<li>No required dependencies</li>
<li>Any test framework</li>
<li>Apache 2.0</li>
</ul>
