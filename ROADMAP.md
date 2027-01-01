# Roadmap

What the fullstack4j libraries still need, and why. What is released stands in the
[releases](https://github.com/danielbartl/fullstack4j-spring-boot-starter/releases).

| ID | Item | Module | Status |
| --- | --- | --- | --- |
| D1 | Use case diagram in the system document | `fullstack4j-spring-boot-starter-test` | In 0.8.2 |
| D2 | Data diagram in the system document | `fullstack4j-spring-boot-starter-test` | In 0.8.2 |

## D1 and D2: two more diagrams in the system document

The [fullstack4j skill](https://github.com/danielbartl/fullstack4j-skill)'s `doc` command builds
[the system document](README.md#the-system-document) with the test starter. Until 0.8.1 the document drew one
diagram: how the components depend on each other. Two more answer what people ask first about a system. The idea comes
from the [AI Unified Process](https://unifiedprocess.ai), which keeps a use case diagram and an entity model.

- **D1, use cases: who does what.** The actors on one side, what they can do on the other, grouped by capability.
  It is drawn from the briefs in `docs/briefs` and, once a component has one, its spec. The start page shows the
  whole system, a component's page its own part. A line leads from an actor to a capability, as a line to each use
  case would be a tangle. A use case that a brief's step gives to only some of them ("the administrator asks for
  every ticket") has their names in it; where a step doesn't say clearly who does it, none stand there.
- **D2, data: what belongs to what.** The entities of each component and how they relate, inside the component and
  by id across components. Each component's page shows its own, drawn from the compiled entity classes: only the code
  knows the relations reliably. What the spec says under *Entities* stands above it, and is all there is before
  there is code. An id whose field isn't named after its entity, such as `createdBy`, stays a plain field: the
  document doesn't guess what it points to.

What holds for both:

- They are drawn anew on every run, into `target/fullstack4j-docs`. Nobody maintains them by hand, and no diagram
  file goes into `docs`.
- They are SVG written by the starter itself, like the diagram of the components: no dependency, no script.
- They show only what is there. Before there is code, the use cases come from the briefs, and a capability that isn't
  built yet looks planned.
- A project without briefs or entities gets no empty diagram.
- The same content stands next to each diagram as text, for screen readers and for searching.

The change is in the package `…springboot.test.docs` (`SystemDocument`, `Sources`, `Diagram`). Afterwards: the README's
page table, and the skill's description of `doc`.
