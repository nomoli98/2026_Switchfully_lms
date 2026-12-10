import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { tap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { hasAnyRole, Role } from '@core/auth/auth';
import { CoursesService } from '@core/services/courses/courses.service';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { ListingComponent } from '@pages/modules/listing/listing.component';
import { AssignSelectComponent } from '@shared/assign-select/assign-select.component';
import { DetailHeaderComponent } from '@shared/detail-header/detail-header.component';
import { SelectOption } from '@shared/magic-select/magic-select.component';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';

@Component({
  imports: [
    DetailHeaderComponent,
    AssignSelectComponent,
    ListingComponent,
    RouterLink,
    ItemListingComponent,
  ],
  selector: 'app-course-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _coursesService = inject(CoursesService);
  private readonly _learningModulesService = inject(LearningModulesService);
  private readonly _keycloak = inject(Keycloak);

  readonly courseId = input.required({ transform: numberAttribute });

  protected readonly isCoach = hasAnyRole(this._keycloak, [Role.Coach]);

  readonly course = rxResource({
    params: () => this.courseId(),
    stream: ({ params: id }) => this._coursesService.getCurrentCourse(id),
  });

  readonly editName = (updatedName: string) =>
    this._coursesService
      .updateCourseName(this.courseId(), { name: updatedName })
      .pipe(tap((response) => this.course.value.set(response)));

  /** Modules assigned to this course. */
  readonly courseModules = rxResource({
    params: () => this.courseId(),
    stream: ({ params: id }) => this._learningModulesService.getLearningModulesByCourse(id),
  });

  protected readonly moduleItems = computed<ListItem[] | undefined>(() =>
    this.courseModules.hasValue()
      ? this.courseModules.value().map((module) => ({
          id: module.id,
          name: module.name,
          position: module.position,
          link: ['/modules', module.id, 'details'],
          count: { value: module.subModuleCount, singular: 'sub-module', plural: 'sub-modules' },
        }))
      : undefined,
  );

  /** Every module (coaches only); the ones already in the course are left out of the select. */
  readonly allModules = rxResource({
    params: () => (this.isCoach ? true : undefined),
    stream: () => this._learningModulesService.getAllLearningModules(),
  });

  protected readonly moduleOptions = computed<SelectOption<number>[]>(() => {
    if (!this.allModules.hasValue()) return [];
    const assigned = new Set(
      this.courseModules.hasValue() ? this.courseModules.value().map((module) => module.id) : [],
    );
    return this.allModules
      .value()
      .filter((module) => !assigned.has(module.id))
      .map((module) => ({ value: module.id, label: module.name }));
  });

  protected readonly assignModules = (moduleIds: number[]) =>
    this._learningModulesService
      .assignModulesToCourse(this.courseId(), moduleIds)
      .pipe(tap((modules) => this.courseModules.value.set(modules)));

  protected readonly removeModule = (moduleId: number) =>
    this._learningModulesService.removeModuleFromCourse(this.courseId(), moduleId);

  protected refresh(): void {
    this.courseModules.reload();
  }
}
