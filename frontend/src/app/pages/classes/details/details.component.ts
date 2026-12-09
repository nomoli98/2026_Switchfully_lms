import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { finalize, map, tap } from 'rxjs';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { ListingComponent } from '@pages/courses/listing/listing.component';
import { MagicSelectComponent, SelectOption } from '@shared/magic-select/magic-select.component';

@Component({
  imports: [
    EditableTitleComponent,
    RouterLink,
    ListingComponent,
    MagicSelectComponent,
    ReactiveFormsModule,
  ],
  selector: 'app-class-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _classesService = inject(ClassesService);
  private readonly _coursesService = inject(CoursesService);

  readonly classId = input.required({ transform: numberAttribute });

  readonly class = rxResource({
    params: () => this.classId(),
    stream: ({ params: id }) => this._classesService.getCurrentClass(id),
  });

  readonly editName = (updatedName: string) =>
    this._classesService
      .updateClassName(this.classId(), { name: updatedName })
      .pipe(tap((response) => this.class.value.set(response)));

  /** Courses linked to this class. A resource, so it can be reloaded after assigning. */
  readonly courses = rxResource({
    params: () => this.classId(),
    stream: ({ params: id }) => this._coursesService.getCoursesByClass(id),
  });

  /** Courses not linked to this class yet: the options of the multi-select. */
  readonly availableCourses = rxResource({
    params: () => this.classId(),
    stream: ({ params: id }) => this._coursesService.getAvailableCoursesForClass(id),
  });

  readonly courseOptions = computed<SelectOption<number>[]>(() =>
    this.availableCourses.hasValue()
      ? this.availableCourses.value().map((course) => ({ value: course.id, label: course.name }))
      : [],
  );

  /** Text shown in the list when it has no options. */
  readonly emptyCoursesText = computed(() => {
    if (this.availableCourses.isLoading()) return 'Loading courses…';
    if (this.availableCourses.error()) return 'Courses could not be loaded';
    return 'All courses are already in this class';
  });

  /** Multiple mode → number[]. An empty array shows the placeholder. */
  readonly coursesToAssign = new FormControl<number[]>([], { nonNullable: true });

  readonly selectedCount = toSignal(
    this.coursesToAssign.valueChanges.pipe(map((courseIds) => courseIds.length)),
    { initialValue: 0 },
  );

  protected readonly isAssigning = signal(false);
  protected readonly assignError = signal<string | null>(null);

  protected assignCourses(): void {
    const courseIds = this.coursesToAssign.value;
    if (courseIds.length === 0 || this.isAssigning()) return;

    this.isAssigning.set(true);
    this.assignError.set(null);

    this._coursesService
      .assignCoursesToClass(this.classId(), { courseIds })
      .pipe(finalize(() => this.isAssigning.set(false)))
      .subscribe({
        next: () => {
          this.coursesToAssign.reset([]);
          this.courses.reload();
          this.availableCourses.reload();
        },
        error: () => {
          // The backend links all or nothing, so the selection is still valid to retry.
          this.assignError.set('The courses could not be assigned. Please try again.');
          this.availableCourses.reload();
        },
      });
  }
}
