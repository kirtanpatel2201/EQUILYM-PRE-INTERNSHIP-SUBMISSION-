/**
 * Topic: Lifecycle hooks
 * Sub-topics covered: ngOnInit, ngOnChanges, ngAfterViewInit, ngOnDestroy
 * Reference: https://v17.angular.io/guide/lifecycle-hooks
 * Duration: 1 Day
 *
 * Execution order for the main hooks covered here:
 *   1. constructor       -> basic DI and field setup (avoid DOM work or heavy API calls here)
 *   2. ngOnChanges       -> runs whenever an @Input() reference changes
 *   3. ngOnInit          -> runs once after the first ngOnChanges; ideal for initial data loading
 *   4. ngAfterViewInit   -> runs once after template & @ViewChild DOM elements are initialized
 *   5. ngOnDestroy       -> runs right before Angular removes the component; clean up subscriptions/timers
 */

import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnChanges,
  OnDestroy,
  OnInit,
  SimpleChanges,
  ViewChild,
} from '@angular/core';
import { Subscription, interval } from 'rxjs';

@Component({
  selector: 'app-study-timer',
  standalone: true,
  template: `
    <section class="timer-card">
      <h3>Focus Session: {{ sessionLabel }}</h3>
      <p>Elapsed Seconds: <strong>{{ elapsedSeconds }}</strong></p>

      <label for="session-note">Session Note:</label>
      <input #noteInput id="session-note" type="text" placeholder="What are you studying?" />

      <h4>Hook Log</h4>
      <ul>
        @for (entry of hookLog; track $index) {
          <li>{{ entry }}</li>
        }
      </ul>
    </section>
  `,
  styles: [
    `
      .timer-card {
        border: 1px solid #cbd5e1;
        border-radius: 8px;
        padding: 1rem;
        background: #ffffff;
        max-width: 480px;
      }
      ul {
        font-size: 0.85rem;
        color: #475569;
        padding-left: 1.2rem;
      }
    `,
  ],
})
export class StudyTimerComponent
  implements OnChanges, OnInit, AfterViewInit, OnDestroy
{
  @Input() sessionLabel = 'General Revision';

  // Available only once Angular renders the view (inside ngAfterViewInit)
  @ViewChild('noteInput') noteInput?: ElementRef<HTMLInputElement>;

  elapsedSeconds = 0;
  hookLog: string[] = [];

  private timerSubscription?: Subscription;

  // 1. ngOnChanges: reacts whenever the parent passes a new value for @Input() properties
  ngOnChanges(changes: SimpleChanges): void {
    const labelChange = changes['sessionLabel'];
    if (labelChange) {
      const prev = String(labelChange.previousValue ?? 'none');
      const curr = String(labelChange.currentValue ?? '');
      this.record(`ngOnChanges: sessionLabel "${prev}" -> "${curr}"`);
      if (!labelChange.firstChange) {
        this.elapsedSeconds = 0;
      }
    }
  }

  // 2. ngOnInit: runs once to initialize component state and start subscriptions
  ngOnInit(): void {
    this.record('ngOnInit: starting 1-second focus timer');
    this.timerSubscription = interval(1000).subscribe(() => {
      this.elapsedSeconds += 1;
    });
  }

  // 3. ngAfterViewInit: safe point to interact with DOM elements queried via @ViewChild
  ngAfterViewInit(): void {
    this.record('ngAfterViewInit: focusing session note input');
    this.noteInput?.nativeElement.focus();
  }

  // 4. ngOnDestroy: unsubscribe to prevent memory leaks when the component leaves the DOM
  ngOnDestroy(): void {
    this.timerSubscription?.unsubscribe();
    this.record('ngOnDestroy: timer subscription cleaned up');
  }

  private record(message: string): void {
    this.hookLog = [...this.hookLog, message];
  }
}
