---
name: gdocs-abnt-academic-style
description: >-
  Enforce ABNT academic page margins (Top 3 cm, Right 2 cm, Left 3 cm, Bottom 2 cm)
  and uniform Times New Roman typography on remote Google Docs. Use after creating
  or syncing an academic Google Doc (e.g. via `gdocs mutate sync`) or whenever page
  layout and font formatting must match ABNT standards.
---

# Google Docs ABNT Page Layout & Typography

Apply standard Brazilian academic (ABNT) page geometry (`3, 2, 3, 2` cm) and
uniform `Times New Roman` typography to a paginated Google Doc.

## Target Geometry & Typography

- **Page Size:** A4 (`595.3 pt × 841.9 pt`) with `--pageless=false`
- **Margins (`3, 2, 3, 2`):**
  - `marginTop`: `3.0 cm` = `85.04 pt`
  - `marginRight`: `2.0 cm` = `56.69 pt`
  - `marginLeft`: `3.0 cm` = `85.04 pt`
  - `marginBottom`: `2.0 cm` = `56.69 pt`
- **Font Family:** `Times New Roman` across `NORMAL_TEXT`, `TITLE`, `SUBTITLE`,
  `HEADING_1`–`HEADING_6`, body paragraphs, lists, and tables.

## Procedure

1. **Inspect Current Style & Margins:**
   ```bash
   gdocs readonly style <DOC_ID>
   ```
2. **Apply ABNT `3, 2, 3, 2` Page Margins (`updateDocumentStyle`):**
   Use `gdocs mutate batch <DOC_ID> -f margins.json` with a `raw` request:
   ```json
   [
     {
       "op": "raw",
       "raw_request": {
         "updateDocumentStyle": {
           "documentStyle": {
             "marginTop": { "magnitude": 85.04, "unit": "PT" },
             "marginRight": { "magnitude": 56.69, "unit": "PT" },
             "marginLeft": { "magnitude": 85.04, "unit": "PT" },
             "marginBottom": { "magnitude": 56.69, "unit": "PT" }
           },
           "fields": "marginTop,marginRight,marginLeft,marginBottom"
         }
       }
     }
   ]
   ```
3. **Apply `Times New Roman` to All Named Styles:**
   Run `gdocs mutate format-named-styles <DOC_ID>` for `NORMAL_TEXT`, `TITLE`,
   `SUBTITLE`, and `HEADING_1` through `HEADING_6` with `--font-family "Times New Roman"`.
4. **Normalize Existing Document Runs:**
   Inspect the document body end index via `gdocs readonly info <DOC_ID> --json`
   and apply `updateTextStyle` (`weightedFontFamily.fontFamily = "Times New Roman"`,
   `fields = "weightedFontFamily"`) across the full body range `[1, maxEndIndex - 1)`
   (note: `updateTextStyle` automatically traverses nested table cells in the range)
   so no explicit run overrides remain in `Arial` or `Roboto`.
5. **Verify:**
   Confirm `Margin Top` (`85.0 pt`), `Margin Bottom` (`56.7 pt`), `Margin Left`
   (`85.0 pt`), and `Margin Right` (`56.7 pt`) via `gdocs readonly style <DOC_ID>`,
   and inspect `gdocs readonly info <DOC_ID> --json` to confirm `Times New Roman`.
