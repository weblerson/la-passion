---
name: drawio-svg-diagrams
description: >-
  Create, update, validate, and rasterize draw.io diagrams saved as *.drawio.svg
  (dual SVG image + embedded mxfile XML editable in VS Code hediet.vscode-drawio).
  Use whenever creating or modifying architecture, user flow, or service diagrams
  in docs/diagrams/.
---

# `*.drawio.svg` Dual Diagram Workflow

Every diagram in `docs/diagrams/` MUST be saved as **`<name>.drawio.svg`** (one diagram per file) so it serves simultaneously as:
1. An editable diagram source in VS Code (`hediet.vscode-drawio` reads and updates the embedded `content="<mxfile>..."` XML automatically);
2. A standalone vector SVG image viewable directly in browsers, Markdown previews, GitHub, and AI image readers, or rasterized to PNG via `rsvg-convert` for embedding into Google Docs.

## File Structure

```xml
<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg"
     xmlns:xlink="http://www.w3.org/1999/xlink"
     version="1.1"
     width="1650px" height="1100px" viewBox="-0.5 -0.5 1650 1100"
     content="&lt;mxfile ...&gt;...&lt;/mxfile&gt;">
  <defs>
    <marker id="lp-arrow" ...>...</marker>
  </defs>
  <rect x="0" y="0" width="100%" height="100%" fill="#ffffff"/>
  <!-- Rendered SVG shapes, labels, and orthogonal connector paths matching mxCell geometry -->
</svg>
```

## Authoring & Maintenance Rules

1. **One Diagram per `.drawio.svg` File:** Keep each diagram (`01-componentized-architecture.drawio.svg`, `02-end-user-and-demo-flow.drawio.svg`, `03-backend-service-and-clustering-flow.drawio.svg`, etc.) in its own `.drawio.svg` file so its top-level SVG graphics represent that exact diagram completely.
2. **Keep `content` `<mxfile>` and SVG Vectors Synchronized:**
   - When editing in VS Code (`hediet.vscode-drawio`), VS Code regenerates both the `<mxfile>` XML in `content="..."` and the rendered SVG automatically on save.
   - When modifying diagrams programmatically, always regenerate both the escaped `<mxfile>` `content` attribute and the corresponding SVG shapes/edges (`<rect>`, `<ellipse>`, `<polygon>`, `<path>`, `<text>`), never leaving stale SVG visuals or stale `content` XML.
3. **Validation Gate (`make check-diagrams` & `.githooks/pre-commit`):**
   - Verifies well-formed `<svg>` root with non-empty visual primitives (`<rect>`, `<path>`, `<polygon>`, `<ellipse>`, `<text>`).
   - Unpacks `<mxfile>` from `svg.attrib["content"]`, checking `<diagram>` presence, unique `mxCell` IDs, and valid `source`/`target` edge endpoints.
4. **Exporting to PNG for Google Docs (Optional):**
   ```bash
   rsvg-convert -f png -d 150 -p 150 docs/diagrams/<name>.drawio.svg -o <out>.png
   ```
   *(Required before referencing figures in `docs/article/*.md`, since Google Docs embeds `.png`/`.jpg` rather than `.svg`.)*
