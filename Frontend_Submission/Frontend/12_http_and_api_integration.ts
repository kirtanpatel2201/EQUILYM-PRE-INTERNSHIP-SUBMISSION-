/**
 * Topic: HTTP and API integration
 * Sub-topics covered: HttpClient, CRUD requests, Observables, error handling and interceptors
 * References:
 *   - https://v17.angular.io/api/common/http/HttpClient
 *   - https://rxjs.dev/guide/overview
 * Duration: 2.5 Days
 *
 * Study notes:
 * - Register HttpClient once in app.config.ts with provideHttpClient(withInterceptors([...])).
 * - HttpClient methods return cold Observables; requests run only when subscribed (or via async pipe).
 * - Always clone HttpRequest inside interceptors because requests are immutable.
 * - Use RxJS catchError + throwError(() => new Error(...)) to turn raw HTTP errors into clean messages.
 */

import { ApplicationConfig, Injectable, inject } from '@angular/core';
import {
  HttpClient,
  HttpErrorResponse,
  HttpHeaders,
  HttpInterceptorFn,
  HttpParams,
  HttpResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map, retry, tap } from 'rxjs/operators';

export interface AssignmentDto {
  id: number;
  title: string;
  courseCode: string;
  status: 'pending' | 'submitted' | 'graded';
  dueDate: string;
}

export type CreateAssignmentPayload = Omit<AssignmentDto, 'id'>;

// 1. FUNCTIONAL INTERCEPTORS (Angular 17 HttpInterceptorFn)

/**
 * Adds a bearer token header (when available) to outgoing API requests.
 */
export const authTokenInterceptor: HttpInterceptorFn = (req, next) => {
  const token = 'demo-campus-jwt-token';
  const authorizedReq = req.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`,
      'X-Client-App': 'CampusDesk',
    },
  });
  return next(authorizedReq);
};

/**
 * Logs request method/URL and surfaces centralized HTTP error messages.
 */
export const errorLoggingInterceptor: HttpInterceptorFn = (req, next) => {
  const startedAt = Date.now();
  return next(req).pipe(
    tap({
      next: (event) => {
        if (event instanceof HttpResponse) {
          const elapsedMs = Date.now() - startedAt;
          console.log(`[HTTP] ${req.method} ${req.urlWithParams} -> ${event.status} (${elapsedMs} ms)`);
        }
      },
    }),
    catchError((error: HttpErrorResponse) => {
      console.error(`[HTTP ERROR] ${req.method} ${req.urlWithParams}`, error.status, error.message);
      return throwError(() => error);
    })
  );
};

// 2. CRUD API SERVICE USING HttpClient AND RxJS OBSERVABLES
@Injectable({ providedIn: 'root' })
export class AssignmentApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'https://api.campusdesk.local/v1/assignments';

  private readonly jsonHeaders = new HttpHeaders({
    'Content-Type': 'application/json',
  });

  // READ (list with optional query params + retry on transient failure)
  getAssignments(courseCode?: string, status?: AssignmentDto['status']): Observable<AssignmentDto[]> {
    let params = new HttpParams();
    if (courseCode) {
      params = params.set('courseCode', courseCode);
    }
    if (status) {
      params = params.set('status', status);
    }

    return this.http.get<AssignmentDto[]>(this.baseUrl, { params }).pipe(
      retry(1),
      map((items) => [...items].sort((a, b) => a.dueDate.localeCompare(b.dueDate))),
      catchError((err: HttpErrorResponse) => this.handleError('load assignments', err))
    );
  }

  // READ (single resource by id)
  getAssignmentById(id: number): Observable<AssignmentDto> {
    return this.http
      .get<AssignmentDto>(`${this.baseUrl}/${id}`)
      .pipe(catchError((err: HttpErrorResponse) => this.handleError(`load assignment #${id}`, err)));
  }

  // CREATE
  createAssignment(payload: CreateAssignmentPayload): Observable<AssignmentDto> {
    return this.http
      .post<AssignmentDto>(this.baseUrl, payload, { headers: this.jsonHeaders })
      .pipe(catchError((err: HttpErrorResponse) => this.handleError('create assignment', err)));
  }

  // FULL UPDATE (PUT)
  replaceAssignment(id: number, updated: CreateAssignmentPayload): Observable<AssignmentDto> {
    return this.http
      .put<AssignmentDto>(`${this.baseUrl}/${id}`, updated, { headers: this.jsonHeaders })
      .pipe(catchError((err: HttpErrorResponse) => this.handleError(`update assignment #${id}`, err)));
  }

  // PARTIAL UPDATE (PATCH)
  updateStatus(id: number, status: AssignmentDto['status']): Observable<AssignmentDto> {
    return this.http
      .patch<AssignmentDto>(`${this.baseUrl}/${id}`, { status }, { headers: this.jsonHeaders })
      .pipe(catchError((err: HttpErrorResponse) => this.handleError(`update status for #${id}`, err)));
  }

  // DELETE
  deleteAssignment(id: number): Observable<void> {
    return this.http
      .delete<void>(`${this.baseUrl}/${id}`)
      .pipe(catchError((err: HttpErrorResponse) => this.handleError(`delete assignment #${id}`, err)));
  }

  // Maps network/server errors into user-friendly Error instances
  private handleError(action: string, error: HttpErrorResponse): Observable<never> {
    let message: string;
    if (error.status === 0) {
      message = `Network error while trying to ${action}. Check your connection.`;
    } else if (error.status === 404) {
      message = `Requested item was not found while trying to ${action}.`;
    } else if (error.status >= 500) {
      message = `Server error (${error.status}) while trying to ${action}. Please retry.`;
    } else {
      message = `Failed to ${action}: ${error.message}`;
    }
    return throwError(() => new Error(message));
  }
}

// 3. Register HttpClient + functional interceptors in app.config.ts
export const httpAppConfig: ApplicationConfig = {
  providers: [
    provideHttpClient(
      withInterceptors([authTokenInterceptor, errorLoggingInterceptor])
    ),
  ],
};
