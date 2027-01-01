/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package dev.jbaby.fullstack4j.springboot.test.docs;

/**
 * The system document's stylesheet, and the fixed text about the rules.
 *
 * @author Daniel Bartl
 */
final class Style {

	private Style() {
	}

	static final String CSS = """
			:root { --ink: #1f2328; --muted: #59636e; --line: #d1d9e0; --soft: #f6f8fa; --accent: #0969da;
			  --paper: #ffffff; --planned: #8c959f; --sketched: #9a6700; --specified: #0969da; --built: #1a7f37; --failing: #cf222e;
			  color-scheme: light dark; }
			@media (prefers-color-scheme: dark) {
			  :root { --ink: #e6edf3; --muted: #9198a1; --line: #3d444d; --soft: #151b23; --accent: #4493f8;
			    --paper: #0d1117; }
			  body { background: var(--paper); }
			}
			* { box-sizing: border-box; }
			body { margin: 0; color: var(--ink); font: 16px/1.55 system-ui, -apple-system, "Segoe UI", sans-serif; }
			nav.site { display: flex; flex-wrap: wrap; gap: .25rem 1rem; align-items: center; padding: .75rem 1.5rem;
			  border-bottom: 1px solid var(--line); background: var(--soft); position: sticky; top: 0; z-index: 1; }
			nav.site .brand { font-weight: 700; color: var(--ink); text-decoration: none; margin-right: .5rem; }
			nav.site ul { display: flex; flex-wrap: wrap; gap: .25rem; list-style: none; margin: 0; padding: 0; }
			nav.site a { color: var(--muted); text-decoration: none; padding: .2rem .55rem; border-radius: .4rem; }
			nav.site a[aria-current] { color: var(--ink); background: var(--line); }
			main { max-width: 72rem; margin: 0 auto; padding: 1.5rem; }
			footer { max-width: 72rem; margin: 2rem auto; padding: 1rem 1.5rem; color: var(--muted); font-size: .85rem;
			  border-top: 1px solid var(--line); }
			h1 { font-size: 2rem; line-height: 1.2; display: flex; gap: .75rem; align-items: center; flex-wrap: wrap; }
			h2 { margin-top: 2.5rem; padding-bottom: .3rem; border-bottom: 1px solid var(--line); }
			h3 { margin-top: 1.75rem; }
			a { color: var(--accent); }
			code { font-size: .9em; background: var(--soft); padding: .1em .3em; border-radius: .3em;
			  overflow-wrap: anywhere; }
			.lead { font-size: 1.15rem; color: var(--muted); max-width: 50rem; }
			.note { color: var(--muted); font-style: italic; }
			.summary { display: flex; gap: 1rem; flex-wrap: wrap; }
			table { border-collapse: collapse; width: 100%; margin: 1rem 0; }
			th, td { text-align: left; vertical-align: top; padding: .5rem .6rem; border-bottom: 1px solid var(--line); }
			thead th { font-size: .85rem; color: var(--muted); }
			.chip { display: inline-block; font-size: .75rem; font-weight: 600; line-height: 1.6; padding: 0 .55rem;
			  border-radius: 999px; color: #fff; white-space: nowrap; vertical-align: middle; }
			.chip.planned, .chip.declared { background: var(--planned); }
			.chip.sketched { background: var(--sketched); }
			.chip.no_spec { background: #bc4c00; }
			.chip.layout { background: var(--planned); }
			.chip.specified { background: var(--specified); }
			.chip.built, .chip.proved { background: var(--built); }
			.chip.failing { background: var(--failing); }
			.requirements ul, ul.gaps { list-style: none; padding: 0; }
			.requirements li, ul.gaps > li { padding: .35rem 0; border-bottom: 1px dashed var(--line); }
			.requirements h4 { margin-bottom: .25rem; }
			.id { font-family: ui-monospace, monospace; font-size: .85rem; color: var(--muted); }
			.screens { display: grid; grid-template-columns: repeat(auto-fill, minmax(22rem, 1fr)); gap: 1rem; }
			figure { margin: 0; border: 1px solid var(--line); border-radius: .5rem; overflow: hidden; background: var(--soft); }
			figure img { display: block; width: 100%; height: 15rem; object-fit: cover; object-position: top left; }
			figcaption { padding: .5rem .75rem; font-size: .9rem; }
			figcaption span { display: block; color: var(--muted); font-size: .8rem; }
			details { border: 1px solid var(--line); border-radius: .5rem; padding: .5rem 1rem; margin: .75rem 0; }
			summary { cursor: pointer; font-weight: 600; }
			dl.layers dt, dl dt { font-weight: 600; margin-top: .5rem; }
			dl dd { margin-left: 1rem; }
			dl.fits { display: grid; grid-template-columns: max-content 1fr; gap: .4rem 1.5rem; }
			dl.fits dt { margin: 0; } dl.fits dd { margin: 0; }
			svg.diagram { max-width: 100%; height: auto; }
			svg.diagram .edge { fill: none; stroke: var(--muted); stroke-width: 1.4; }
			svg.diagram marker path { fill: var(--muted); }
			svg.diagram .node { fill: var(--soft); stroke: var(--line); stroke-width: 1.5; }
			svg.diagram .node.planned { stroke: var(--planned); stroke-dasharray: 4 3; }
			svg.diagram .node.sketched { stroke: var(--sketched); stroke-dasharray: 6 3; }
			svg.diagram .node.specified { stroke: var(--specified); }
			svg.diagram .node.built { stroke: var(--built); }
			svg.diagram text { fill: var(--ink); font: 600 14px system-ui, sans-serif; text-anchor: middle; }
			svg.diagram a:hover .node { stroke-width: 3; }
			svg.diagram.use-cases { display: block; max-width: none; }
			svg.diagram .figure { fill: none; stroke: var(--ink); stroke-width: 1.6; stroke-linecap: round; }
			svg.diagram .case { fill: var(--paper); stroke: var(--muted); stroke-width: 1.2; }
			svg.diagram .case.planned { stroke-dasharray: 4 3; }
			svg.diagram text.small { font-size: 13px; font-weight: 500; }
			svg.diagram text.by { font-size: 12px; font-weight: 400; fill: var(--muted); }
			svg.diagram.use-cases a text { fill: var(--accent); }
			svg.diagram.use-cases a:hover text { text-decoration: underline; }
			svg.diagram.data { display: block; max-width: none; }
			svg.diagram.data .node.other { stroke-dasharray: 4 3; }
			svg.diagram .part .node { fill: var(--paper); }
			svg.diagram .rule { stroke: var(--line); stroke-width: 1; }
			svg.diagram text.field, svg.diagram text.kind, svg.diagram text.count, svg.diagram text.role {
			  font-size: 13px; font-weight: 400; }
			svg.diagram text.field { text-anchor: start; }
			svg.diagram text.kind { text-anchor: end; fill: var(--muted); }
			svg.diagram text.more { fill: var(--muted); font-style: italic; }
			svg.diagram text.count { text-anchor: start; fill: var(--muted); }
			svg.diagram text.count, svg.diagram text.role { paint-order: stroke; stroke: var(--paper); stroke-width: 5; }
			svg.diagram.data a text:first-of-type { fill: var(--accent); }
			svg.diagram.data a:hover text:first-of-type { text-decoration: underline; }
			.wide { overflow-x: auto; margin: 1rem 0; }
			table.matrix td { text-align: center; }
			table.matrix td.yes { color: var(--built); font-weight: 700; }
			table.matrix td.no { color: var(--muted); font-size: .85rem; }
			table.matrix td.self { background: var(--soft); }
			table.dsm thead th span { writing-mode: vertical-rl; transform: rotate(180deg); }
			@media print { nav.site { position: static; } details { border: 0; } details > * { display: block; } }
			""";

	static final String RULES = """
			<h2>The rules every component follows</h2>
			<p>Spring Modulith and the fullstack4j rules check these on every build:</p>
			<ul>
			<li>A business component is one capability, named as one lowercase word, split into
			<code>boundary</code>, <code>control</code> and <code>entity</code>.</li>
			<li>Within a component, dependencies point from boundary to control to entity.</li>
			<li>Other components use a component's control and entity, never its boundary, and there are no
			cycles between components.</li>
			<li>Transactions, authorization, listeners and schedules live in the boundary.</li>
			<li>Pages reach data only through their boundary's facade, and every public method of a facade
			has a caller.</li>
			<li>Events are records; only the component that owns an event publishes it.</li>
			<li>No class is named <code>*Service</code>, <code>*Impl</code>, <code>*Manager</code> or
			<code>*Dto</code>; no test is disabled; sample data stays in test code.</li>
			<li>Every requirement has a test, and every test names a requirement.</li>
			</ul>
			""";

}
