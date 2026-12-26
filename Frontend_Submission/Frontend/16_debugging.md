# Debugging with Chrome DevTools

- **Sub-topics covered:** Breakpoints, console, network requests, stack traces, browser DevTools
- **Reference:** https://developer.chrome.com/docs/devtools/overview
- **Duration:** 2 Days

---

## 1. Opening Browser DevTools

- **Windows / Linux:** `F12` or `Ctrl + Shift + I`
- **Quick Element Inspect:** Right-click any element → **Inspect**
- **Command Menu:** `Ctrl + Shift + P` inside DevTools to jump to any panel quickly

---

## 2. Console Panel

Use the right console method instead of spamming plain `console.log()` everywhere:

```javascript
const submissions = [
  { id: 1, title: 'HTML Portal', status: 'graded', score: 92 },
  { id: 2, title: 'CSS Dashboard', status: 'pending', score: null },
];

console.table(submissions);                // Clean table view for arrays/objects
console.warn('Pending submission found');  // Yellow warning banner
console.error('API returned 500');         // Red error with stack trace
console.group('Filter Check');
console.log('Total items:', submissions.length);
console.groupEnd();
```

Useful Console shortcuts while debugging:
- `$_` returns the value of the last evaluated expression.
- `$0` references the DOM element currently selected in the **Elements** panel.
- `console.assert(condition, 'message')` logs an error only when the assertion fails.

---

## 3. Breakpoints (Sources Panel)

1. Open **Sources**, press `Ctrl + P`, and type the component/script filename (e.g., `10_forms_and_validation.ts` via source maps).
2. Click a line number to set a **regular breakpoint**.
3. Right-click a line number to add:
   - **Conditional breakpoint:** pauses only when an expression is true (e.g., `task.id === 3`).
   - **Logpoint:** prints a value without editing source code or reloading.
4. When paused, use the debugger controls:
   - **Resume (`F8`)** — run to the next breakpoint
   - **Step Over (`F10`)** — run the current line without entering function calls
   - **Step Into (`F11`)** — jump inside the called function
   - **Step Out (`Shift + F11`)** — finish the current function and return to the caller
5. Inspect **Scope** (local/closure variables) and **Watch** (custom expressions) while paused.

> Tip: You can also write the `debugger;` statement temporarily while tracking a tricky flow, and remove it before committing.

---

## 4. Network Requests (Network Panel)

1. Keep the **Network** tab open **before** reproducing the bug (tick **Preserve log** if the page redirects).
2. Filter by **Fetch/XHR** to focus on API calls instead of fonts/images.
3. Click any request and inspect:
   - **Headers:** request URL, method (`GET`/`POST`/`PUT`/`DELETE`), HTTP status code, `Authorization` header
   - **Payload:** query params or JSON body sent by the frontend
   - **Preview / Response:** exact JSON returned by the backend
   - **Timing:** DNS, TLS, waiting (TTFB), and download time
4. Quick status code cheat sheet:
   - `400` Bad Request → check request payload fields/types
   - `401` Unauthorized → missing or expired auth token
   - `403` Forbidden → valid user, insufficient permissions
   - `404` Not Found → wrong URL path or missing resource ID
   - `500` Internal Server Error → check backend logs / stack trace
5. Right-click a request → **Copy → Copy as cURL** to share or replay the exact failing call.

---

## 5. Reading Stack Traces

When an error appears in the Console:

```text
TypeError: Cannot read properties of undefined (reading 'title')
    at CourseDetailPageComponent.render (course-detail.component.ts:42:29)
    at loadCourse (course-api.service.ts:18:14)
    at Observable._subscribe (rxjs.js:91:12)
```

How to read it fast:
1. Read the **error type and message** first (`Cannot read properties of undefined`).
2. Start at the **top frame belonging to your own code** (skip `node_modules/` / Angular internals initially).
3. Click the filename:line:column link (`course-detail.component.ts:42:29`) to jump straight into Sources.
4. Set a breakpoint one line above and inspect why the value was `undefined` (often missing optional chaining or async data not loaded yet).

---

## 6. Quick Debugging Checklist

- Reproduce the issue reliably in one or two steps.
- Check the **Console** for errors/warnings and read the top application frame.
- Check **Network** to confirm whether the bug is bad frontend input, missing headers, or a backend response issue.
- Use a **breakpoint** instead of guessing what a variable holds.
- Check **Elements / Styles** (box model diagram + Computed tab) for CSS alignment bugs.
- Remove stray `console.log` and `debugger;` statements before creating a PR.
