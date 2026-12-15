import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { finalize, tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { UserService } from '@core/services/user/user.service';
import { AssignSelectComponent } from '@shared/assign-select/assign-select.component';
import { ConfirmDialogComponent } from '@shared/confirm-dialog/confirm-dialog.component';
import { DetailHeaderComponent } from '@shared/detail-header/detail-header.component';
import { SelectOption } from '@shared/magic-select/magic-select.component';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
import { UserResponse } from '@core/dtos/responses/users/user.response';
import { CodelabProgressesService } from '@core/services/codelabProgresses/codelab-progresses.service';

const sortByName = (users: UserResponse[]) =>
  [...users].sort((a, b) => a.displayName.localeCompare(b.displayName));

/** Same rule as the backend (409): a class always keeps at least one coach. */
const LAST_COACH_MESSAGE = 'A class needs at least one coach.';

@Component({
  imports: [
    DetailHeaderComponent,
    AssignSelectComponent,
    ConfirmDialogComponent,
    RouterLink,
    ItemListingComponent,
  ],
  selector: 'app-class-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _classesService = inject(ClassesService);
  private readonly _coursesService = inject(CoursesService);
  private readonly _userService = inject(UserService);
  private readonly _keycloak = inject(Keycloak);
  private readonly _progressService = inject(CodelabProgressesService);

  readonly classId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);

  readonly overview = rxResource({
    params: () => this.classId(),
    stream: ({ params: id }) => this._classesService.getClassOverview(id),
  });

  protected readonly coaches = computed(() =>
    this.overview.hasValue() ? sortByName(this.overview.value().coaches) : undefined,
  );
  protected readonly students = computed(() =>
    this.overview.hasValue() ? sortByName(this.overview.value().students) : undefined,
  );

  readonly class = rxResource({
    params: () => this.classId(),
    stream: ({ params: id }) => this._classesService.getCurrentClass(id),
  });

  readonly editName = (updatedName: string) =>
    this._classesService
      .updateClassName(this.classId(), { name: updatedName })
      .pipe(tap((response) => this.class.value.set(response)));

  /** Courses linked to this class. */
  readonly courses = rxResource({
    params: () => this.classId(),
    stream: ({ params: id }) => this._coursesService.getCoursesByClass(id),
  });

  /** Courses not linked to this class yet: the options of the assign select (coaches only). */
  readonly availableCourses = rxResource({
    params: () => (this.isCoach ? this.classId() : undefined),
    stream: ({ params: id }) => this._coursesService.getAvailableCoursesForClass(id),
  });

  protected readonly courseOptions = computed<SelectOption<number>[]>(() =>
    this.availableCourses.hasValue()
      ? this.availableCourses.value().map((course) => ({ value: course.id, label: course.name }))
      : [],
  );

  protected readonly assignCourses = (courseIds: number[]) =>
    this._coursesService.assignCoursesToClass(this.classId(), { courseIds });

  protected readonly removeCourse = (courseId: number) =>
    this._coursesService.removeCourseFromClass(this.classId(), courseId);

  /** After an assign or a remove: the listing and the select options both changed. */
  protected refresh(): void {
    this.courses.reload();
    this.availableCourses.reload();
  }

  protected readonly courseItems = computed<ListItem[] | undefined>(() =>
    this.courses.hasValue()
      ? this.courses.value().map((course) => ({
          id: course.id,
          name: course.name,
          link: ['/courses', course.id, 'details'],
          ...(course.moduleCount != null
            ? { count: { value: course.moduleCount, singular: 'module', plural: 'modules' } }
            : {}),
        }))
      : undefined,
  );

  // ---------- CLA-4: coaches of the class ----------

  /** The logged-in user, loaded for coaches only: tells whether he coaches THIS class. */
  readonly currentUser = rxResource({
    params: () => this.isCoach || undefined,
    stream: () => this._userService.getCurrentUser(),
  });

  /** Only a coach of this class may add or remove coaches (the backend checks it too: 403). */
  protected readonly isCoachOfClass = computed(() => {
    if (!this.isCoach || !this.currentUser.hasValue() || !this.overview.hasValue()) return false;
    const myId = this.currentUser.value().id;
    return this.overview.value().coaches.some((coach) => coach.id === myId);
  });

  /** Every coach of the LMS: the options of the "Add coaches" select (coach of this class only). */
  readonly assignableCoaches = rxResource({
    params: () => (this.isCoachOfClass() ? this.classId() : undefined),
    stream: ({ params: id }) => this._classesService.getAssignableCoaches(id),
  });

  /** Coaches already in the class stay in the list, greyed out. */
  protected readonly coachOptions = computed<SelectOption<string>[]>(() =>
    this.assignableCoaches.hasValue()
      ? this.assignableCoaches.value().map((coach) => ({
          value: coach.keycloakId,
          label: `${coach.displayName} (${coach.email})`,
          disabled: coach.assigned,
        }))
      : [],
  );

  protected readonly assignCoaches = (keycloakIds: string[]) =>
    this._classesService.assignCoaches(this.classId(), { keycloakIds });

  protected readonly lastCoachMessage = LAST_COACH_MESSAGE;
  protected readonly isLastCoach = computed(() => (this.coaches()?.length ?? 0) <= 1);

  protected readonly coachToRemove = signal<UserResponse | null>(null);
  protected readonly removingCoach = signal(false);
  protected readonly removeCoachError = signal<string | null>(null);

  protected readonly removeCoachMessage = computed(() => {
    const coach = this.coachToRemove();
    return coach ? `Remove “${coach.displayName}” from this class?` : '';
  });

  protected readonly removeCoachHint = computed(() =>
    this.currentUser.hasValue() && this.coachToRemove()?.id === this.currentUser.value().id
      ? 'You will no longer be able to manage the coaches of this class.'
      : 'Their account is kept: they can be added again later.',
  );

  protected askToRemoveCoach(coach: UserResponse): void {
    this.removeCoachError.set(null);
    this.coachToRemove.set(coach);
  }

  protected cancelRemoveCoach(): void {
    this.coachToRemove.set(null);
    this.removeCoachError.set(null);
  }

  protected confirmRemoveCoach(): void {
    const coach = this.coachToRemove();
    if (!coach || this.removingCoach()) return;

    this.removingCoach.set(true);
    this.removeCoachError.set(null);
    this._classesService
      .removeCoach(this.classId(), coach.id)
      .pipe(finalize(() => this.removingCoach.set(false)))
      .subscribe({
        next: () => {
          this.coachToRemove.set(null);
          this.refreshCoaches();
        },
        error: (err: HttpErrorResponse) =>
          this.removeCoachError.set(
            err?.status === 409
              ? LAST_COACH_MESSAGE
              : 'The coach could not be removed. Please try again.',
          ),
      });
  }

  /**
   * After an add or a remove: the card and the select both changed. A coach who removed
   * himself stays on the page; he is no longer in the overview, so his controls disappear.
   */
  protected refreshCoaches(): void {
    this.overview.reload();
    this.assignableCoaches.reload();
  }

  readonly classProgress = rxResource({
    params: () => (this.isCoach ? this.classId() : undefined),
    stream: ({ params: id }) => this._progressService.getProgressAveragesOfClass(id),
  });

  /** Student id → percentage (0–100). */
  protected readonly progressByStudent = computed(() => {
    const progress = new Map<number, number>();
    if (!this.classProgress.hasValue()) return progress;

    for (const s of this.classProgress.value().students) {
      progress.set(s.studentId, Math.min(100, Math.max(0, s.percentage))); // ← your field name
    }
    return progress;
  });
}
