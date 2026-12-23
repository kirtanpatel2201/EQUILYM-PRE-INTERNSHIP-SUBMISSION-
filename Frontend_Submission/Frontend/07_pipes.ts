/**
 * Topic: Pipes
 * Sub-topics covered: Built-in pipes, custom pipes, async pipe, pure and impure pipes
 * Reference: https://v17.angular.io/guide/pipes-overview
 * Duration: 1 Day
 *
 * Study notes:
 * - Pipes transform values right inside templates without changing the underlying component data.
 * - Built-in pipes include DatePipe, CurrencyPipe, UpperCasePipe, DecimalPipe, PercentPipe, and AsyncPipe.
 * - Pure pipes (default: pure: true) re-run only when a primitive value or object reference changes.
 * - Impure pipes (pure: false) run on every change-detection cycle—use them sparingly for performance.
 * - The async pipe subscribes to an Observable/Promise and automatically unsubscribes on destroy.
 */

import { Component, Pipe, PipeTransform } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Observable, of } from 'rxjs';
import { delay } from 'rxjs/operators';

export interface CourseItem {
  code: string;
  name: string;
  completed: boolean;
}

// 1. PURE CUSTOM PIPE (default): converts minutes into readable "Xh Ym" format
@Pipe({
  name: 'studyDuration',
  standalone: true,
  pure: true,
})
export class StudyDurationPipe implements PipeTransform {
  transform(totalMinutes: number | null | undefined): string {
    if (totalMinutes == null || totalMinutes < 0 || Number.isNaN(totalMinutes)) {
      return '0m';
    }
    const hours = Math.floor(totalMinutes / 60);
    const minutes = Math.round(totalMinutes % 60);
    if (hours === 0) {
      return `${minutes}m`;
    }
    return minutes === 0 ? `${hours}h` : `${hours}h ${minutes}m`;
  }
}

// 2. IMPURE CUSTOM PIPE: reacts even when an array is mutated in place with .push()
@Pipe({
  name: 'pendingOnly',
  standalone: true,
  pure: false,
})
export class PendingOnlyPipe implements PipeTransform {
  transform(courses: CourseItem[]): CourseItem[] {
    return courses.filter((course) => !course.completed);
  }
}

// 3. DEMO COMPONENT: uses built-in pipes, custom pure/impure pipes, and async pipe
@Component({
  selector: 'app-pipes-demo',
  standalone: true,
  imports: [CommonModule, StudyDurationPipe, PendingOnlyPipe],
  template: `
    <section class="pipes-box">
      <!-- Built-in pipes: uppercase, date, currency, number, percent -->
      <h2>{{ moduleTitle | uppercase }}</h2>
      <p>Exam Date: {{ examDate | date: 'mediumDate' }}</p>
      <p>Workshop Fee: {{ workshopFee | currency: 'INR' : 'symbol' : '1.0-0' }}</p>
      <p>Average Score: {{ averageScore | number: '1.1-2' }}</p>
      <p>Completion: {{ completionRatio | percent: '1.0-0' }}</p>

      <!-- Custom pure pipe -->
      <p>Total Planned Study Time: {{ plannedMinutes | studyDuration }}</p>

      <!-- Async pipe handles subscription & cleanup automatically -->
      <p>
        Mentor Status:
        <strong>{{ (mentorStatus$ | async) ?? 'Checking availability...' }}</strong>
      </p>

      <!-- Impure pipe picks up in-place array push immediately -->
      <h3>Pending Courses (impure pipe)</h3>
      <button type="button" (click)="pushCourseInPlace()">
        Add Pending Course (in-place push)
      </button>

      <ul>
        @for (course of courses | pendingOnly; track course.code) {
          <li>{{ course.code }} - {{ course.name }}</li>
        }
      </ul>
    </section>
  `,
})
export class PipesDemoComponent {
  readonly moduleTitle = 'Angular Pipes Practice';
  readonly examDate = new Date('2026-12-29');
  readonly workshopFee = 450;
  readonly averageScore = 86.348;
  readonly completionRatio = 0.72;
  readonly plannedMinutes = 195;

  // Simulated async API value consumed with `| async`
  readonly mentorStatus$: Observable<string> = of('Online for code reviews').pipe(delay(400));

  courses: CourseItem[] = [
    { code: 'CS301', name: 'Web Application Engineering', completed: true },
    { code: 'CS304', name: 'Software Testing & Quality', completed: false },
  ];

  private nextCourseNum = 310;

  pushCourseInPlace(): void {
    // Mutating the same array reference demonstrates why a pure pipe would miss this update
    this.courses.push({
      code: `CS${this.nextCourseNum++}`,
      name: 'Extra Practice Module',
      completed: false,
    });
  }
}
