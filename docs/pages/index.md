---
hide:
  - navigation
  - toc
---

<div class="op-hero">
<div class="op-hero__copy">
<h1 class="op-hero__title"><span class="op-hero__name">OpenPojo</span>
One test checks every <span class="op-mark">POJO</span> in a package.</h1>
<p class="op-hero__actions">
<a class="md-button md-button--primary" href="tutorial/">Get started <span aria-hidden="true">&rarr;</span></a>
<a class="md-button" href="how-it-works/">How it works</a>
</p>
<ul class="op-facts">
<li>Java 8 to 27</li>
<li>Records and sealed types</li>
<li>No required dependencies</li>
<li>Any test framework</li>
<li>Apache 2.0</li>
</ul>
</div>
<div class="op-hero__art" aria-hidden="true">
<svg class="op-stack" viewBox="30 30 325 325">
<circle class="op-stack__disc" cx="192.5" cy="192.5" r="152"/>
<path class="op-stack__layer op-stack__layer--1" d="M67 209H317L291 272H93Z"/>
<path class="op-stack__layer op-stack__layer--2" d="M99 169H285L271 209H113Z"/>
<path class="op-stack__layer op-stack__layer--3" d="M130 129H254L240 169H144Z"/>
<path class="op-stack__layer op-stack__layer--4" d="M161 89H223L207 129H177Z"/>
</svg>
<span class="op-tag op-tag--mint">getName()</span>
<span class="op-tag op-tag--yellow">setName(v)</span>
<span class="op-tag op-tag--pink">equals()</span>
<span class="op-tag op-tag--lavender">hashCode()</span>
</div>
</div>

<div class="op-demo" markdown>
<div class="op-window" markdown>
<div class="op-window__bar"><span class="op-window__file">WholePackageTest.java</span><span class="op-window__pass">passes</span></div>

```java
--8<-- "tutorial/WholePackageTest.java:core"
```

</div>
<figure class="op-flow" aria-label="A package's classes go through rules and testers into one report">
<div class="op-flow__node op-flow__node--pkg"><code>com.example.shop</code><span>Customer, Order, &hellip;</span></div>
<div class="op-flow__wire"></div>
<div class="op-flow__fork">
<div class="op-flow__node op-flow__node--mint"><strong>Rules</strong><span>is it built right?</span></div>
<div class="op-flow__node op-flow__node--yellow"><strong>Testers</strong><span>does it behave?</span></div>
</div>
<div class="op-flow__wire"></div>
<div class="op-flow__node op-flow__node--pink op-flow__node--report"><strong>One report</strong></div>
</figure>
</div>

<p class="op-punchline">Add a field and forget its setter: <span class="op-mark op-mark--pink">the test fails.</span>
You never touch the test.</p>

<div class="op-cards op-cards--home">
<a class="op-card op-card--mint" href="tutorial/"><strong>Learn</strong><span>6 steps, 15 minutes.</span></a>
<a class="op-card op-card--yellow" href="how-it-works/"><strong>How it works</strong><span>The parts, in diagrams.</span></a>
<a class="op-card op-card--pink" href="troubleshooting/"><strong>A test failed?</strong><span>Find your message.</span></a>
<a class="op-card op-card--lavender" href="guides/upgrading/"><strong>On 0.9.1?</strong><span>Upgrade in 3 steps.</span></a>
</div>
