import { Component, inject, input, numberAttribute, signal } from '@angular/core';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { CoursesService } from '@core/services/courses/courses.service';
import { rxResource } from '@angular/core/rxjs-interop';
import { tap } from 'rxjs';
import { ListingComponent } from '@pages/modules/listing/listing.component';

@Component({
  imports: [EditableTitleComponent, ListingComponent],
  selector: 'app-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _coursesService = inject(CoursesService);

  module = signal([]);

  readonly courseId = input.required({ transform: numberAttribute });

  readonly course = rxResource({
    params: () => this.courseId(),
    stream: ({ params: id }) => this._coursesService.getCurrentCourse(id),
  });

  readonly editName = (updatedName: string) =>
    this._coursesService
      .updateCourseName(this.courseId(), { name: updatedName })
      .pipe(tap((response) => this.course.value.set(response)));
}
