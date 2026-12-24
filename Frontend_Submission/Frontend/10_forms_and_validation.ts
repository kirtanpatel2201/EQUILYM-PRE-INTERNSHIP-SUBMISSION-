/**
 * Topic: Forms and validation
 * Sub-topics covered: Reactive forms, FormGroup, FormControl, FormBuilder, validators
 * References:
 *   - https://v17.angular.io/guide/reactive-forms
 *   - https://v17.angular.io/guide/form-validation
 * Duration: 1 Day
 *
 * Study notes:
 * - Reactive forms keep form state explicitly in TypeScript using FormGroup and FormControl.
 * - FormBuilder reduces boilerplate while keeping strong types (nonNullable.group).
 * - Built-in Validators cover required, email, minLength, maxLength, and pattern.
 * - Custom ValidatorFn functions enforce domain rules (like campus email domain or matching fields).
 */

import { Component, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';

// Custom control-level validator: allows only @campus.edu email addresses
export function campusEmailValidator(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value = String(control.value ?? '').trim().toLowerCase();
    if (!value) {
      return null; // Let Validators.required handle empty input
    }
    return value.endsWith('@campus.edu') ? null : { campusDomain: true };
  };
}

// Strongly typed FormGroup shape (standalone example using FormControl directly)
export interface MentorRegistrationForm {
  fullName: FormControl<string>;
  email: FormControl<string>;
  rollCode: FormControl<string>;
  track: FormControl<string>;
  githubUrl: FormControl<string>;
}

@Component({
  selector: 'app-mentor-signup-form',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <section class="form-wrapper">
      <h2>Register for Frontend Mentoring</h2>

      <form [formGroup]="signupForm" (ngSubmit)="onSubmit()" novalidate>
        <div class="field">
          <label for="fullName">Full Name *</label>
          <input id="fullName" type="text" formControlName="fullName" />
          @if (showError('fullName', 'required')) {
            <small class="error">Name is required.</small>
          } @else if (showError('fullName', 'minlength')) {
            <small class="error">Enter at least 3 characters.</small>
          }
        </div>

        <div class="field">
          <label for="email">College Email *</label>
          <input id="email" type="email" formControlName="email" placeholder="name@campus.edu" />
          @if (showError('email', 'required')) {
            <small class="error">Email is required.</small>
          } @else if (showError('email', 'email')) {
            <small class="error">Enter a valid email address.</small>
          } @else if (showError('email', 'campusDomain')) {
            <small class="error">Use your &#64;campus.edu email address.</small>
          }
        </div>

        <div class="field">
          <label for="rollCode">Roll Code *</label>
          <input id="rollCode" type="text" formControlName="rollCode" placeholder="CS2041" />
          @if (showError('rollCode', 'pattern')) {
            <small class="error">Format must be 2 uppercase letters + 4 digits (e.g. CS2041).</small>
          }
        </div>

        <div class="field">
          <label for="track">Learning Track *</label>
          <select id="track" formControlName="track">
            <option value="">-- Select track --</option>
            <option value="angular">Angular 17 &amp; TypeScript</option>
            <option value="ui">HTML, CSS &amp; PrimeNG</option>
            <option value="testing">Vitest &amp; Debugging</option>
          </select>
          @if (showError('track', 'required')) {
            <small class="error">Please pick a track.</small>
          }
        </div>

        <div class="field">
          <label for="githubUrl">GitHub Profile URL</label>
          <input id="githubUrl" type="url" formControlName="githubUrl" placeholder="https://github.com/username" />
          @if (showError('githubUrl', 'pattern')) {
            <small class="error">URL must start with https://github.com/</small>
          }
        </div>

        <div class="actions">
          <button type="submit" [disabled]="signupForm.invalid">Submit Request</button>
          <button type="button" (click)="resetForm()">Reset</button>
        </div>
      </form>

      @if (submittedMessage) {
        <p class="success">{{ submittedMessage }}</p>
      }
    </section>
  `,
  styles: [
    `
      .form-wrapper {
        max-width: 480px;
      }
      .field {
        display: grid;
        gap: 0.25rem;
        margin-bottom: 0.9rem;
      }
      input,
      select {
        padding: 0.5rem 0.65rem;
        border: 1px solid #cbd5e1;
        border-radius: 6px;
      }
      .error {
        color: #b91c1c;
        font-size: 0.85rem;
      }
      .success {
        margin-top: 0.75rem;
        color: #15803d;
        font-weight: 600;
      }
      .actions {
        display: flex;
        gap: 0.5rem;
      }
    `,
  ],
})
export class MentorSignupFormComponent {
  // Declare FormBuilder before using it in the field initializer below
  private readonly fb = inject(FormBuilder);

  submittedMessage = '';

  // FormBuilder.nonNullable.group creates a strongly typed FormGroup
  readonly signupForm: FormGroup<MentorRegistrationForm> = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(60)]],
    email: ['', [Validators.required, Validators.email, campusEmailValidator()]],
    rollCode: ['', [Validators.required, Validators.pattern(/^[A-Z]{2}\d{4}$/)]],
    track: ['', [Validators.required]],
    githubUrl: ['', [Validators.pattern(/^https:\/\/github\.com\/[A-Za-z0-9-]+$/)]],
  });

  showError(controlName: keyof MentorRegistrationForm, errorKey: string): boolean {
    const control = this.signupForm.controls[controlName];
    return control.hasError(errorKey) && (control.touched || control.dirty);
  }

  onSubmit(): void {
    if (this.signupForm.invalid) {
      this.signupForm.markAllAsTouched();
      return;
    }
    const formValue = this.signupForm.getRawValue();
    this.submittedMessage = `Thanks ${formValue.fullName}! Request saved for the ${formValue.track} track.`;
    this.signupForm.reset();
  }

  resetForm(): void {
    this.signupForm.reset();
    this.submittedMessage = '';
  }
}
