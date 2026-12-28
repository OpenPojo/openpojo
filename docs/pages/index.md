---
hide:
  - navigation
  - toc
---

<div class="op-hero">
<div class="op-hero__copy">
<p class="op-hero__name"><img src="assets/logo.svg" alt="" width="28" height="28"> OpenPojo</p>
<h1 class="op-hero__title">One test checks every <span class="op-mark">POJO</span> in a package.</h1>
<p class="op-hero__actions">
<a class="md-button md-button--primary" href="tutorial/">Get started <span aria-hidden="true">&rarr;</span></a>
<a class="md-button" href="how-it-works/">How it works</a>
</p>
<dl class="op-titleblock">
<div><dt>Java</dt><dd>8 to 27</dd></div>
<div><dt>Types</dt><dd>Records, sealed</dd></div>
<div><dt>Dependencies</dt><dd>None required</dd></div>
<div><dt>Test framework</dt><dd>Any</dd></div>
<div><dt>License</dt><dd>Apache 2.0</dd></div>
<div><dt>Scale</dt><dd>1 test : 1 package</dd></div>
</dl>
</div>
<figure class="op-drawing">
<svg viewBox="0 0 640 400" role="group" aria-labelledby="op-fig1">
<g class="op-drawing__construction" aria-hidden="true">
<circle cx="327" cy="195" r="160"/>
<path d="M327 28V362"/>
<path class="op-drawing__hidden" d="M312 107V131M342 107V131M279 171V195M375 171V195M248 235V259M406 235V259"/>
</g>
<g class="op-drawing__dimension" aria-hidden="true">
<path d="M202 266V384M452 266V384"/>
<path d="M212 376H442"/>
<path class="op-drawing__arrow" d="M202 376l12-4v8zM452 376l-12-4v8z"/>
<rect x="294" y="367" width="66" height="18"/>
<text x="327" y="380">1 TEST</text>
</g>
<rect class="op-drawing__scan" x="150" y="30" width="354" height="1.5" aria-hidden="true"/>
<a class="op-part op-part--1" xlink:href="how-it-works/reflection/" aria-label="1, Reflection: PojoClassFactory">
<path class="op-part__shape" d="M202 259H452L426 322H228Z"/>
<path class="op-part__leader" d="M215 290L141 318"/>
<circle class="op-part__balloon" cx="130" cy="318" r="11"/>
<text class="op-part__no" x="130" y="322">1</text>
<text class="op-part__name" x="112" y="314" text-anchor="end">REFLECTION</text>
<text class="op-part__class" x="112" y="330" text-anchor="end">PojoClassFactory</text>
</a>
<a class="op-part op-part--2" xlink:href="how-it-works/identity/" aria-label="2, Identity: BusinessIdentity">
<g transform="translate(0 -24)"><path class="op-part__shape" d="M234 219H420L406 259H248Z"/></g>
<path class="op-part__leader" d="M413 215L499 236"/>
<circle class="op-part__balloon" cx="510" cy="236" r="11"/>
<text class="op-part__no" x="510" y="240">2</text>
<text class="op-part__name" x="528" y="232">IDENTITY</text>
<text class="op-part__class" x="528" y="248">BusinessIdentity</text>
</a>
<a class="op-part op-part--3" xlink:href="how-it-works/random-values/" aria-label="3, Random values: RandomFactory">
<g transform="translate(0 -48)"><path class="op-part__shape" d="M265 179H389L375 219H279Z"/></g>
<path class="op-part__leader" d="M272 151L141 122"/>
<circle class="op-part__balloon" cx="130" cy="122" r="11"/>
<text class="op-part__no" x="130" y="126">3</text>
<text class="op-part__name" x="112" y="118" text-anchor="end">RANDOM VALUES</text>
<text class="op-part__class" x="112" y="134" text-anchor="end">RandomFactory</text>
</a>
<a class="op-part op-part--4" xlink:href="how-it-works/validation/" aria-label="4, Validation: ValidatorBuilder">
<g transform="translate(0 -72)"><path class="op-part__shape" d="M296 139H358L342 179H312Z"/></g>
<path class="op-part__leader" d="M350 87L499 58"/>
<circle class="op-part__balloon" cx="510" cy="58" r="11"/>
<text class="op-part__no" x="510" y="62">4</text>
<text class="op-part__name" x="528" y="54">VALIDATION</text>
<text class="op-part__class" x="528" y="70">ValidatorBuilder</text>
</a>
</svg>
<figcaption id="op-fig1"><span>Fig. 1</span> OpenPojo, exploded: four parts, one test</figcaption>
</figure>
</div>

<div class="op-demo" markdown>
<div class="op-window" markdown>
<div class="op-window__bar"><span class="op-window__file"><b>Detail A</b> PojoTest.java</span><span class="op-window__pass">Passes</span></div>

```java
--8<-- "PojoTest.java:test"
```

</div>
<figure class="op-flow" aria-label="A package's classes go through rules and testers into one report">
<div class="op-flow__node op-flow__node--pkg"><code>com.example.shop</code><span>Customer, Order</span></div>
<div class="op-flow__wire"></div>
<div class="op-flow__fork">
<div class="op-flow__node op-flow__node--mint"><strong>Rules</strong><span>is it built right?</span></div>
<div class="op-flow__node op-flow__node--yellow"><strong>Testers</strong><span>does it behave?</span></div>
</div>
<div class="op-flow__wire"></div>
<div class="op-flow__node op-flow__node--pink op-flow__node--report"><strong>One report</strong></div>
<figcaption><span>Fig. 2</span> What the test does</figcaption>
</figure>
</div>

<p class="op-punchline"><span class="op-punchline__label">Note</span> Add a field and forget its setter:
<span class="op-mark op-mark--pink">the test fails.</span> You didn't touch the test.</p>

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

<div class="op-cards op-cards--home">
<a class="op-card op-card--mint" href="tutorial/"><strong>Learn</strong><span>6 steps, 15 minutes.</span></a>
<a class="op-card op-card--yellow" href="how-it-works/"><strong>How it works</strong><span>The parts, in diagrams.</span></a>
<a class="op-card op-card--pink" href="troubleshooting/"><strong>A test failed?</strong><span>Find your message.</span></a>
<a class="op-card op-card--lavender" href="guides/upgrading/"><strong>On 0.9.1?</strong><span>Upgrade in 3 steps.</span></a>
</div>
