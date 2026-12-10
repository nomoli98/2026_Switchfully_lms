import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { AssignSelectComponent } from '@shared/assign-select/assign-select.component';
import { DetailHeaderComponent } from '@shared/detail-header/detail-header.component';
import { SelectOption } from '@shared/magic-select/magic-select.component';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
import { UserResponse } from '@core/dtos/responses/users/user.response';
import { ListingComponent } from '@pages/courses/listing/listing.component';

const sortByName = (users: UserResponse[]) =>
  [...users].sort((a, b) => a.displayName.localeCompare(b.displayName));

@Component({
  imports: [
    DetailHeaderComponent,
    AssignSelectComponent,
    RouterLink,
    ItemListingComponent,
    ListingComponent,
  ],
  selector: 'app-class-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _classesService = inject(ClassesService);
  private readonly _coursesService = inject(CoursesService);
  private readonly _keycloak = inject(Keycloak);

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
}
