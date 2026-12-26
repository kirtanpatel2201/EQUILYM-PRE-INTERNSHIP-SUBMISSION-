# Frontend Training — Comprehensive Study Guide

**Folder:** `Frontend_Submission/Frontend`  
**Total Files:** 19 Topics (HTML, CSS, TypeScript, Angular 17, PrimeNG 17, Vitest v2, Chrome DevTools, Git & GitHub)

| # | File | Topic | Key Reference | Duration |
| :-: | :--- | :--- | :--- | :---: |
| 01 | `01_html.html` | HTML | https://developer.mozilla.org/en-US/docs/Web/HTML | 1 Day |
| 02 | `02_css.css` | CSS | https://developer.mozilla.org/en-US/docs/Web/CSS | 1 Day |
| 03 | `03_typescript.ts` | TypeScript | https://www.typescriptlang.org/docs/handbook/intro.html | 1 Day |
| 04 | `04_angular_architecture.ts` | Angular architecture | https://v17.angular.io/guide/architecture | 2 Days |
| 05 | `05_components.ts` | Components | https://v17.angular.io/guide/component-overview | 1 Day |
| 06 | `06_directives.ts` | Directives | https://v17.angular.io/guide/attribute-directives | 1 Day |
| 07 | `07_pipes.ts` | Pipes | https://v17.angular.io/guide/pipes-overview | 1 Day |
| 08 | `08_lifecycle_hooks.ts` | Lifecycle hooks | https://v17.angular.io/guide/lifecycle-hooks | 1 Day |
| 09 | `09_signals.ts` | Signals | https://v17.angular.io/guide/signals | 1 Day |
| 10 | `10_forms_and_validation.ts` | Forms and validation | https://v17.angular.io/guide/reactive-forms | 1 Day |
| 11 | `11_routing.ts` | Routing | https://v17.angular.io/guide/routing-overview | 2 Days |
| 12 | `12_http_and_api_integration.ts` | HTTP and API integration | https://v17.angular.io/api/common/http/HttpClient | 2.5 Days |
| 13 | `13_services_and_dependency_injection.ts` | Services and DI | https://v17.angular.io/guide/dependency-injection | 2 Days |
| 14 | `14_primeng_17.ts` | PrimeNG 17 | https://v17.primeng.org/autocomplete | 3–4 Days |
| 15 | `15_vitest_unit_testing.spec.ts` | Vitest unit testing | https://v2.vitest.dev/guide/ | 2 Days |
| 16 | `16_debugging.md` | Debugging | https://developer.chrome.com/docs/devtools/overview | 2 Days |
| 17 | `17_git_fundamentals.md` | Git fundamentals | https://www.geeksforgeeks.org/git/useful-github-commands/ | 1 Day |
| 18 | `18_git_branching.md` | Git branching | — | 1 Day |
| 19 | `19_github_pull_requests.md` | GitHub pull requests | https://docs.github.com/en/pull-requests/get-started/about-pull-requests | 1 Day |

---

## Part 1: Core Web & TypeScript (01–03)

### 01. HTML (`01_html.html`)
- **Semantic Landmarks:** uses `<header>`, `<nav>`, `<main>`, `<section>`, `<article>`, `<aside>`, and `<footer>` instead of meaningless nested `<div>` soup — critical for screen readers, keyboard navigation, and SEO.
- **Forms & Accessibility:** pairs every control with `<label for="...">`, groups logical sections with `<fieldset>`/`<legend>`, showcases semantic input types (`email`, `url`, `date`, `range`, `radio`, `checkbox`, `file`), and applies built-in HTML5 constraints (`required`, `minlength`, `maxlength`, `pattern`).
- **Tables:** includes `<caption>`, `<thead>`, `<tbody>`, `<tfoot>`, `scope="col"` / `scope="row"`, and `colspan` for proper tabular semantics.
- **Common Gotcha:** keep one `<h1>` per page, never skip heading levels, and always provide meaningful `alt` text on informative images.

### 02. CSS (`02_css.css`)
- **Design Tokens & Box Model:** defines `:root` custom properties (`--color-primary`, `--space-md`, `--radius-md`) and sets `box-sizing: border-box` universally so `padding` and `border` never bloat declared widths.
- **Selector Variety:** element, class, ID, attribute (`a[href^="https://"]`), direct child (`>`), adjacent sibling (`+`), pseudo-classes (`:hover`, `:active`, `:focus-visible`, `:nth-child(even)`), and pseudo-element (`::after`).
- **Flexbox vs. CSS Grid:**
  - **Flexbox (1D):** header alignment, wrapping nav links, card footers (`justify-content: space-between`).
  - **CSS Grid (2D):** page shell + fluid card grid using `repeat(auto-fit, minmax(16rem, 1fr))` (adapts smoothly without fragile media-query clutter).
- **Responsive & Accessible Styling:** mobile-first `min-width` breakpoints, fluid `clamp()` typography, `.sr-only` helper for screen-reader text, and `prefers-reduced-motion` support.

### 03. TypeScript (`03_typescript.ts`)
- **Type System Basics:** literal union types (`TaskStatus`, `CourseCode`), labeled tuples (`CourseCreditPair`), enums (`Priority`), and strict null/undefined narrowing in `formatScore`.
- **Interfaces vs. Type Aliases:** use `interface` for extensible object contracts (`BaseEntity`, `Assignment`), `type` for unions/tuples/mapped compositions.
- **Classes & Access Modifiers:** `public`, `private`, `protected`, `readonly`, constructor parameter properties, `override` keyword (safe with `noImplicitOverride: true`).
- **Generics & Utility Types:**
  - `ApiEnvelope<T>` for consistent API responses.
  - `InMemoryRepository<T extends BaseEntity>` with `Partial<Omit<T, 'id' | 'createdAt'>>` and explicit `noUncheckedIndexedAccess` guard inside `update()`.
  - `pickPropertyValues<T, K extends keyof T>` for type-safe property extraction.
- **Exports:** demonstrates both named exports and default export, with a commented import snippet showing how other modules consume them.

---

## Part 2: Angular 17 Fundamentals (04–10)

### 04. Angular Architecture (`04_angular_architecture.ts`)
```text
  main.ts -> bootstrapApplication(CampusDeskShellComponent, campusAppConfig)
                 |
                 +-> ApplicationConfig (root providers: provideHttpClient(), provideRouter(), ...)
                 +-> CampusDeskShellComponent (standalone root shell)
                       +-> AnnouncementBannerComponent (focused UI component)
                             +-> AnnouncementService (@Injectable({ providedIn: 'root' }))
```
- Angular 17 defaults to **standalone components**, eliminating `NgModule` boilerplate while making lazy loading and tree-shaking simpler.
- Keep components thin (presentation + UI state) and move data access/business rules into `@Injectable` services.

### 05. Components (`05_components.ts`)
- **Metadata:** `selector`, `standalone: true`, `imports`, inline `template`, scoped `styles`.
- **All 4 Data Binding Forms:**
  1. Interpolation: `{{ task.title }}`
  2. Property binding: `[disabled]="!allowDelete"`, `[class.done]="task.completed"`, `[attr.aria-label]="..."`
  3. Event binding: `(click)="onToggleClick()"`, `(keyup.enter)="addTask()"`
  4. Two-way binding: `[(ngModel)]="newTaskTitle"` (requires `FormsModule`)
- **Parent ↔ Child Communication:** `@Input({ required: true }) task!: StudyTask`, optional `@Input() allowDelete = true`, and `@Output() toggleStatus = new EventEmitter<number>()` (child notifies parent instead of mutating parent state directly).

### 06. Directives (`06_directives.ts`)
- **Attribute Directives** modify appearance/behavior of an existing host element:
  - Built-in: `[ngClass]` and `[ngStyle]` (from `CommonModule`).
  - Custom: `RowHighlightDirective` (`[appRowHighlight]`) listens to `mouseenter`/`mouseleave` via `@HostListener`.
- **Structural Directives** add/remove DOM elements:
  - Built-in: `*ngIf`, `*ngFor` with `trackBy` (alongside Angular 17's newer `@if` / `@for` control flow).
  - Custom: `*appUnless` uses `TemplateRef` and `ViewContainerRef` to stamp out the template only when the condition is `false`.

### 07. Pipes (`07_pipes.ts`)
- **Built-in Pipes:** `uppercase`, `date: 'mediumDate'`, `currency: 'INR'`, `number`, `percent`, and `async`.
- **Pure vs. Impure Pipes:**
  - **Pure (`pure: true`, default):** `StudyDurationPipe` re-runs *only* when input primitive or reference changes — fast and cacheable.
  - **Impure (`pure: false`):** `PendingOnlyPipe` runs on every change-detection cycle so it detects in-place `.push()` mutations — use sparingly because heavy work hurts performance!
- **`async` Pipe:** subscribes to an `Observable<T>` automatically and unsubscribes on component destroy, preventing memory leaks.

### 08. Lifecycle Hooks (`08_lifecycle_hooks.ts`)
Execution order for the 4 core hooks covered:
1. `constructor` — lightweight DI setup only.
2. `ngOnChanges(changes: SimpleChanges)` — runs whenever an `@Input()` value changes (uses bracket access `changes['sessionLabel']` for `noPropertyAccessFromIndexSignature` safety).
3. `ngOnInit` — runs once after the first `ngOnChanges`; best place for initial subscriptions/data loads.
4. `ngAfterViewInit` — runs once after template DOM and `@ViewChild` references (`noteInput`) are ready to access.
5. `ngOnDestroy` — cleans up `timerSubscription?.unsubscribe()` right before Angular destroys the component.

### 09. Signals (`09_signals.ts`)
- **`signal(initialValue)`:** writable reactive container; read by calling `searchText()`, update with `.set(newVal)` or `.update(prev => nextVal)`.
- **`computed(() => ...)`:** lazy, memoized read-only derived signal (`visibleCourses`, `selectedCount`, `totalCredits`, `creditLoadLabel`). Recalculates *only* when a read dependency changes.
- **`effect(() => ...)`:** runs side effects (logging, syncing `localStorage`) whenever tracked signals change. Must be created inside an **injection context** (like `constructor()`).

### 10. Forms and Validation (`10_forms_and_validation.ts`)
- **Typed Reactive Forms:** `FormBuilder.nonNullable.group(...)` produces a strongly typed `FormGroup<MentorRegistrationForm>` where `.reset()` restores non-null empty strings instead of `null`.
- **Field Declaration Order:** `private readonly fb = inject(FormBuilder);` is declared *before* `readonly signupForm = this.fb.nonNullable.group(...)`.
- **Validators:** built-in (`required`, `email`, `minLength`, `maxLength`, `pattern`) + custom `campusEmailValidator()` returning `{ campusDomain: true }` (or `null` when empty/valid).
- **Angular 17 Gotcha:** literal `@` in templates is escaped as **`&#64;campus.edu`** so Angular 17's `@if`/`@for` control-flow parser doesn't trip on it.

---

## Part 3: Routing, HTTP, DI, PrimeNG 17 & Testing (11–15)

### 11. Routing (`11_routing.ts`)
- Configures static routes, parameterized routes (`/courses/:code`), query params (`?tab=overview`), redirects (`pathMatch: 'full'`), functional route guards (`CanActivateFn` returning `true` or a `UrlTree`), lazy loading (`loadComponent`), and wildcard `**` fallback (**always last!**).
- Uses `paramMap` / `queryParamMap` subscriptions so navigating from `/courses/CS301` to `/courses/CS304` updates the reused component cleanly.
- *Single-file note:* uses `Promise.resolve(CourseDetailPageComponent)` so there are no broken relative imports; the multi-file `import('./...')` syntax is documented right beside it.

### 12. HTTP and API Integration (`12_http_and_api_integration.ts`)
- Full `HttpClient` CRUD (`GET` list with immutable `HttpParams`, `GET/:id`, `POST`, `PUT`, `PATCH`, `DELETE`).
- RxJS v7 error pipeline using `retry(1)`, `map`, `catchError`, and `throwError(() => new Error(message))` (never deprecated `throwError(err)`).
- **Functional Interceptors (`HttpInterceptorFn`)** registered via `provideHttpClient(withInterceptors([...]))`:
  - `authTokenInterceptor`: clones the immutable `HttpRequest` to attach `Authorization` and `X-Client-App` headers.
  - `errorLoggingInterceptor`: filters with `event instanceof HttpResponse` so completed calls log once (not twice on `Sent` + `Response`).

### 13. Services and Dependency Injection (`13_services_and_dependency_injection.ts`)
- Contrasts **root singleton** (`@Injectable({ providedIn: 'root' })`), **`InjectionToken`** (`CAMPUS_API_CONFIG` with factory), and **component-scoped provider** (`providers: [LocalFilterStateService]`, giving each component instance its own filter state).
- Encapsulates `BehaviorSubject` privately and exposes read-only `resources$ = this.resourcesSubject.asObservable()` consumed via the `async` pipe.

### 14. PrimeNG 17 (`14_primeng_17.ts`)
- Integrates `ButtonModule`, `TableModule` (sorting + built-in pagination + empty message), `DialogModule`, `DropdownModule`, `ToastModule`, `InputTextModule`, `TagModule`, and `MessageService` (`primeng/api`).
- **Remember in `app.config.ts`:** include `provideAnimations()` / `provideAnimationsAsync()` so Dialog/Dropdown/Toast animations work smoothly.
- **PrimeNG 17 Severity Gotchas Verified & Fixed:**
  - `MessageService.add(...)` uses **`severity: 'warn'`** (NOT `'warning'`).
  - `<p-tag>` uses `'warning'` (PrimeNG 17.18+).
  - Default `<p-button>` omits `severity="primary"` for compatibility across all v17 minor/patch releases.

### 15. Vitest v2 Unit Testing (`15_vitest_unit_testing.spec.ts`)
- Covers `describe`, `it`, `expect`, `beforeEach`, `afterEach`, `vi.fn()`, `vi.spyOn()`, `vi.restoreAllMocks()`, service tests, and Angular `TestBed` component tests with a mocked service.
- **Vitest v2 API Check Verified:** uses the simplified single-parameter generic `vi.fn<(text: string) => void>()` (Vitest v1 used two parameters).
- Includes a commented `vitest.config.ts` snippet using V8 coverage with 80% thresholds (moved to `//` line comments so `**/*.d.ts` can't prematurely close a block comment).

---

## Part 4: Workflow & Tooling Guides (16–19)
- **`16_debugging.md`:** DevTools shortcuts, `console.table`/`warn`/`error`/`assert`, conditional breakpoints, logpoints, Fetch/XHR Network inspection, status-code cheat sheet, and reading stack traces from the top app frame.
- **`17_git_fundamentals.md`:** Git config, clone, staging/committing/diffing, `fetch` vs. `pull`, fast-forward vs. three-way merges, step-by-step merge conflict resolution, and safe undo commands (`git restore`, `git revert`).
- **`18_git_branching.md`:** Branch naming prefixes (`feat/`, `fix/`, `refactor/`, `test/`, `docs/`, `hotfix/`), `git switch -c`, upstream tracking, `--prune`, and complete feature-branch lifecycle.
- **`19_github_pull_requests.md`:** Selecting `base` vs. `compare`, writing clear PR descriptions, reviewing diffs (`Comment` / `Approve` / `Request changes`), handling feedback, and merge/squash/rebase strategies.

---

## Interview & Self-Review Checklist
- [ ] Why prefer Flexbox for 1D bars and CSS Grid for 2D page/card layouts?
- [ ] Difference between `pure: true` and `pure: false` pipes in Angular?
- [ ] Why must `effect()` and `inject()` run in an injection context?
- [ ] Why escape `@` as `&#64;` inside Angular 17 templates?
- [ ] Difference between `routerLink`, `paramMap`, `queryParamMap`, and `CanActivateFn`?
- [ ] Why are `HttpRequest` and `HttpParams` immutable in Angular?
- [ ] Why did PrimeNG 17 `MessageService` need `'warn'` instead of `'warning'`?
- [ ] What changed in `vi.fn<...>()` generics between Vitest v1 and v2?
