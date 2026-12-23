/**
 * Topic: Signals
 * Sub-topics covered: signal(), computed(), effect(), reading and updating signals
 * Reference: https://v17.angular.io/guide/signals
 * Duration: 1 Day
 *
 * Study notes:
 * - A signal wraps a value and notifies consumers when that value changes.
 * - Read a signal by calling it as a function: count().
 * - Update writable signals with .set(newValue) or .update(prev => nextValue).
 * - computed() creates a lazy, memoized read-only signal derived from other signals.
 * - effect() runs side effects (logging, localStorage sync) whenever its read signals change.
 */

import { Component, computed, effect, signal } from '@angular/core';

export interface CreditCourse {
  code: string;
  title: string;
  credits: number;
  selected: boolean;
}

@Component({
  selector: 'app-credit-planner',
  standalone: true,
  template: `
    <section class="planner">
      <h2>Semester Credit Planner (Signals)</h2>

      <div class="filters">
        <input
          type="text"
          [value]="searchText()"
          (input)="onSearchInput($event)"
          placeholder="Filter courses..."
        />
        <button type="button" (click)="resetSelections()">Reset</button>
      </div>

      <ul>
        @for (course of visibleCourses(); track course.code) {
          <li>
            <label>
              <input
                type="checkbox"
                [checked]="course.selected"
                (change)="toggleCourse(course.code)"
              />
              {{ course.code }} - {{ course.title }} ({{ course.credits }} cr)
            </label>
          </li>
        }
      </ul>

      <!-- Reading computed signals in the template -->
      <p>
        Selected Courses: <strong>{{ selectedCount() }}</strong> |
        Total Credits: <strong>{{ totalCredits() }}</strong>
      </p>
      <p class="status">{{ creditLoadLabel() }}</p>
    </section>
  `,
  styles: [
    `
      .planner {
        max-width: 520px;
        display: grid;
        gap: 0.75rem;
      }
      .filters {
        display: flex;
        gap: 0.5rem;
      }
      .filters input {
        flex: 1;
        padding: 0.45rem 0.65rem;
      }
      .status {
        font-weight: 600;
        color: #1d4ed8;
      }
    `,
  ],
})
export class CreditPlannerComponent {
  // 1. WRITABLE SIGNALS created with signal()
  readonly searchText = signal<string>('');
  readonly courses = signal<CreditCourse[]>([
    { code: 'CS301', title: 'Web Application Engineering', credits: 4, selected: true },
    { code: 'CS304', title: 'Software Testing & Quality', credits: 3, selected: true },
    { code: 'CS309', title: 'Git & Team Workflows', credits: 2, selected: false },
    { code: 'CS312', title: 'UI Accessibility Lab', credits: 3, selected: false },
  ]);

  // 2. COMPUTED SIGNALS derived lazily and memoized automatically
  readonly visibleCourses = computed(() => {
    const query = this.searchText().trim().toLowerCase();
    if (!query) {
      return this.courses();
    }
    return this.courses().filter(
      (course) =>
        course.title.toLowerCase().includes(query) ||
        course.code.toLowerCase().includes(query)
    );
  });

  readonly selectedCount = computed(
    () => this.courses().filter((course) => course.selected).length
  );

  readonly totalCredits = computed(() =>
    this.courses()
      .filter((course) => course.selected)
      .reduce((sum, course) => sum + course.credits, 0)
  );

  readonly creditLoadLabel = computed(() => {
    const credits = this.totalCredits();
    if (credits === 0) {
      return 'No courses selected yet.';
    }
    return credits > 10 ? 'Heavy semester load' : 'Balanced semester load';
  });

  constructor() {
    // 3. EFFECT: runs in an injection context whenever any signal read inside it changes
    effect(() => {
      const credits = this.totalCredits();
      const count = this.selectedCount();
      console.log(`[CampusDesk] ${count} courses selected (${credits} total credits).`);
    });
  }

  // 4. UPDATING SIGNALS using .set() and .update()
  onSearchInput(event: Event): void {
    const target = event.target as HTMLInputElement;
    this.searchText.set(target.value);
  }

  toggleCourse(courseCode: string): void {
    this.courses.update((current) =>
      current.map((course) =>
        course.code === courseCode ? { ...course, selected: !course.selected } : course
      )
    );
  }

  resetSelections(): void {
    this.searchText.set('');
    this.courses.update((current) =>
      current.map((course) => ({ ...course, selected: false }))
    );
  }
}
