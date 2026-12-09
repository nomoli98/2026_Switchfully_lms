import { Component, inject, input, numberAttribute, signal } from '@angular/core';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { CoursesService } from '@core/services/courses/courses.service';
import { rxResource, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap, tap } from 'rxjs';
import { ListingComponent } from '@pages/modules/listing/listing.component';
import { LearningModulesService } from '@core/services/modules/learningModulesService';

@Component({
  imports: [EditableTitleComponent, ListingComponent],
  selector: 'app-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _learningModulesService = inject(LearningModulesService);
  private readonly _coursesService = inject(CoursesService);

  readonly courseId = input.required({ transform: numberAttribute });

  readonly course = rxResource({
    params: () => this.courseId(),
    stream: ({ params: id }) => this._coursesService.getCurrentCourse(id),
  });

  readonly editName = (updatedName: string) =>
    this._coursesService
      .updateCourseName(this.courseId(), { name: updatedName })
      .pipe(tap((response) => this.course.value.set(response)));

  readonly learningModules = toSignal(
    toObservable(this.courseId).pipe(
      switchMap((courseId) => this._learningModulesService.getLearningModulesByCourse(courseId)),
    ),
  );
}
