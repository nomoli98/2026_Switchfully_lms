import { Component, computed, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { FormField, form, required, submit } from '@angular/forms/signals';
import { ClassEnrollmentsService } from '@core/services/classEnrollments/class-enrollments.service';
import { ClassesService } from '@core/services/classes/classes.service';
import { ClassResponse } from '@core/dtos/responses/classes/class.response';
import { ClassEnrollmentResponse } from '@core/dtos/responses/classEnrollments/class-enrollment.response';
import { CHANGE_CLASS_URL } from '@core/auth/auth';

const DAY_IN_MS = 24 * 60 * 60 * 1000;

interface ClassFormModel {
  // a <select> always gives a string, so the id is kept as text and converted on submit
  classId: string;
}

/** The "My class" card of a student's profile: shows the class and, when editable, lets them join one. */
@Component({
  imports: [FormField, RouterLink, DatePipe],
  selector: 'app-user-class',
  styleUrl: './class.component.css',
  templateUrl: './class.component.html',
})
export class ClassComponent {
  readonly editable = input.required<boolean>();
  readonly CHANGE_CLASS_URL = CHANGE_CLASS_URL;

  private readonly _classEnrollmentsService = inject(ClassEnrollmentsService);
  private readonly _classesService = inject(ClassesService);

  /** undefined while loading, null when the student has no class yet. */
  readonly enrollment = signal<ClassEnrollmentResponse | null | undefined>(undefined);
  readonly currentClass = computed(() => this.enrollment()?.schoolClass ?? null);
  readonly futureClasses = toSignal(this._classesService.getAllFutureClasses());
  readonly joining = signal(false);
  readonly error = signal<string | null>(null);

  /** Whole days until the current class starts, or null once it has started. */
  readonly daysUntilStart = computed(() => {
    const start = this.currentClass()?.startDate;
    if (!start) return null;
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const days = Math.round(
      (new Date(`${start}T00:00:00`).getTime() - today.getTime()) / DAY_IN_MS,
    );
    return days > 0 ? days : null;
  });

  /** Classes the student can switch to: every future class except the one they are already in. */
  readonly choices = computed<ClassResponse[]>(() =>
    (this.futureClasses() ?? []).filter((c) => c.id !== this.currentClass()?.id),
  );

  private readonly model = signal<ClassFormModel>({ classId: '' });

  readonly classForm = form(this.model, (path) => {
    required(path.classId, { message: 'Select a class first.' });
  });

  constructor() {
    this._classEnrollmentsService.getMyEnrollment().subscribe({
      next: (enrollment) => this.enrollment.set(enrollment),
      error: () => this.enrollment.set(null),
    });
  }

  async join(event: Event): Promise<void> {
    event.preventDefault();
    await submit(this.classForm, async () => {
      this.joining.set(true);
      this.error.set(null);
      this._classEnrollmentsService.createClassEnrollment(Number(this.model().classId)).subscribe({
        next: (enrollment) => {
          this.enrollment.set(enrollment);
          this.model.set({ classId: '' });
          this.classForm().reset();
          this.joining.set(false);
        },
        error: () => {
          this.error.set('Could not join this class. Please try again.');
          this.joining.set(false);
        },
      });
      return undefined;
    });
  }
}
