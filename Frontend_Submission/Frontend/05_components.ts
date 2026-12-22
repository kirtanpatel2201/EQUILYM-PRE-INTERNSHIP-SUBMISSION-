/**
 * Topic: Components
 * Sub-topics covered: Component metadata, templates, data binding, inputs and outputs
 * Reference: https://v17.angular.io/guide/component-overview
 * Duration: 1 Day
 *
 * Study notes:
 * - @Component metadata defines selector, standalone flag, imports, template, and scoped styles.
 * - Four binding forms:
 *     1. Interpolation:    {{ expression }}
 *     2. Property binding: [property]="expression"
 *     3. Event binding:    (event)="handler($event)"
 *     4. Two-way binding:  [(ngModel)]="value" (requires FormsModule)
 * - @Input() receives data from a parent component; @Output() + EventEmitter sends events back up.
 */

import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';

export interface StudyTask {
  id: number;
  title: string;
  courseCode: string;
  completed: boolean;
}

// 1. CHILD COMPONENT: demonstrates @Input, @Output, metadata, and template bindings
@Component({
  selector: 'app-study-task-card',
  standalone: true,
  template: `
    <div class="task-card" [class.done]="task.completed">
      <div class="task-info">
        <!-- Interpolation -->
        <h3>{{ task.title }}</h3>
        <span class="badge">{{ task.courseCode }}</span>
      </div>

      <!-- Property binding ([disabled], [attr.aria-label]) + Event binding ((click)) -->
      <div class="task-actions">
        <button
          type="button"
          [attr.aria-label]="'Toggle completion for ' + task.title"
          (click)="onToggleClick()"
        >
          {{ task.completed ? 'Mark Pending' : 'Mark Done' }}
        </button>

        <button
          type="button"
          class="danger"
          [disabled]="!allowDelete"
          (click)="onRemoveClick()"
        >
          Remove
        </button>
      </div>
    </div>
  `,
  styles: [
    `
      .task-card {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 1rem;
        padding: 0.9rem 1rem;
        border: 1px solid #cbd5e1;
        border-radius: 8px;
        background: #ffffff;
      }
      .task-card.done h3 {
        text-decoration: line-through;
        color: #64748b;
      }
      .badge {
        font-size: 0.8rem;
        color: #1d4ed8;
        font-weight: 600;
      }
      .task-actions {
        display: flex;
        gap: 0.5rem;
      }
      .danger {
        color: #b91c1c;
      }
    `,
  ],
})
export class StudyTaskCardComponent {
  // Required input: parent must supply a StudyTask object
  @Input({ required: true }) task!: StudyTask;

  // Optional input with a default value
  @Input() allowDelete = true;

  // Outputs: child notifies parent about user actions instead of mutating parent state directly
  @Output() toggleStatus = new EventEmitter<number>();
  @Output() removeTask = new EventEmitter<number>();

  onToggleClick(): void {
    this.toggleStatus.emit(this.task.id);
  }

  onRemoveClick(): void {
    this.removeTask.emit(this.task.id);
  }
}

// 2. PARENT COMPONENT: demonstrates two-way binding [(ngModel)] and child component communication
@Component({
  selector: 'app-study-board',
  standalone: true,
  imports: [FormsModule, StudyTaskCardComponent],
  template: `
    <section class="board">
      <h2>{{ boardTitle }}</h2>

      <!-- Two-way data binding with [(ngModel)] -->
      <div class="add-row">
        <input
          type="text"
          [(ngModel)]="newTaskTitle"
          placeholder="Add a quick study task..."
          (keyup.enter)="addTask()"
        />
        <button type="button" (click)="addTask()" [disabled]="!newTaskTitle.trim()">
          Add Task
        </button>
      </div>

      <p class="summary">
        Completed: {{ completedCount }} / {{ tasks.length }}
      </p>

      <div class="task-list">
        @for (item of tasks; track item.id) {
          <app-study-task-card
            [task]="item"
            [allowDelete]="!item.completed"
            (toggleStatus)="handleToggle($event)"
            (removeTask)="handleRemove($event)"
          />
        } @empty {
          <p>All caught up! Add a new task above.</p>
        }
      </div>
    </section>
  `,
  styles: [
    `
      .board {
        max-width: 640px;
        display: grid;
        gap: 0.75rem;
      }
      .add-row {
        display: flex;
        gap: 0.5rem;
      }
      .add-row input {
        flex: 1;
        padding: 0.5rem 0.75rem;
      }
      .summary {
        margin: 0;
        color: #475569;
        font-size: 0.9rem;
      }
      .task-list {
        display: grid;
        gap: 0.5rem;
      }
    `,
  ],
})
export class StudyBoardComponent {
  readonly boardTitle = 'CampusDesk Daily Study Board';
  newTaskTitle = '';

  tasks: StudyTask[] = [
    { id: 1, title: 'Revise component data binding', courseCode: 'CS301', completed: true },
    { id: 2, title: 'Practice Input and Output emitters', courseCode: 'CS301', completed: false },
  ];

  get completedCount(): number {
    return this.tasks.filter((task) => task.completed).length;
  }

  addTask(): void {
    const trimmed = this.newTaskTitle.trim();
    if (!trimmed) {
      return;
    }
    const nextId = this.tasks.length > 0 ? Math.max(...this.tasks.map((t) => t.id)) + 1 : 1;
    this.tasks = [
      ...this.tasks,
      { id: nextId, title: trimmed, courseCode: 'CS301', completed: false },
    ];
    this.newTaskTitle = '';
  }

  handleToggle(taskId: number): void {
    this.tasks = this.tasks.map((task) =>
      task.id === taskId ? { ...task, completed: !task.completed } : task
    );
  }

  handleRemove(taskId: number): void {
    this.tasks = this.tasks.filter((task) => task.id !== taskId);
  }
}
