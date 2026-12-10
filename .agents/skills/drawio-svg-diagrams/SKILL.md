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

1. **One Diagram per `.drawio.svg` File + `1:1` `PT-BR` Mirror:**
   - Save canonical English diagrams in `docs/diagrams/<name>.drawio.svg`.
   - Maintain a synchronized Brazilian Portuguese (`PT-BR`) mirror at `docs/diagrams/pt-br/<name>.pt-br.drawio.svg` with identical layout/structure and localized text.
2. **Presentation-Ready Clarity ("Less Is More" for Defense Board / *Banca*):**
   - Keep **100% of components, layers, and flow steps** ("sem tirar nada"), never dropping modules or edges.
   - Replace dense code jargon (SQL syntax, annotations like `@TenantId`, HTTP error codes, regex/range bounds, long method signatures) with **short, descriptive plain-language roles** (1 crisp title + 1–2 concise lines per node) so non-specialists can read every box cleanly on slides, projectors, and A4 pages.
3. **Keep `content` `<mxfile>` and SVG Vectors Synchronized:**
   - When editing in VS Code (`hediet.vscode-drawio`), VS Code regenerates both the `<mxfile>` XML in `content="..."` and the rendered SVG automatically on save.
   - When modifying diagrams programmatically, always regenerate both the escaped `<mxfile>` `content` attribute and the corresponding SVG shapes/edges (`<rect>`, `<ellipse>`, `<polygon>`, `<path>`, `<text>`), never leaving stale SVG visuals or stale `content` XML.
4. **Validation Gate (`make check-diagrams` & `.githooks/pre-commit`):**
   - Verifies well-formed `<svg>` root with non-empty visual primitives (`<rect>`, `<path>`, `<polygon>`, `<ellipse>`, `<text>`).
   - Unpacks `<mxfile>` from `svg.attrib["content"]`, checking `<diagram>` presence, unique `mxCell` IDs, valid `source`/`target` edge endpoints, and `1:1` EN/`PT-BR` mirror parity.
5. **Exporting `PT-BR` Mirrors to PNG for Google Docs:**
   ```bash
   rsvg-convert -z 2 docs/diagrams/pt-br/<name>.pt-br.drawio.svg -o <out>.png
   ```
   - Always render PNGs from the **`PT-BR`** mirrors (`docs/diagrams/pt-br/*.pt-br.drawio.svg`), never from English engineering diagrams, when embedding figures in Google Docs.
   - Upload/replace via `gdocs mutate insert-image-from-file` or `gdocs mutate replace-image-safe`. Omit `--alt-title`/`--alt-description` if the CLI reports `suggestion mode is not available`, and pace consecutive image uploads (~20 s apart if needed) to avoid Drive per-minute `RATE_LIMIT_EXCEEDED`.
