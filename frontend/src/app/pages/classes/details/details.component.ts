import { Component, inject, input, numberAttribute } from '@angular/core';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { ClassesService } from '@core/services/classes/classes.service';
import { CoursesService } from '@core/services/courses/courses.service';
import { switchMap, tap } from 'rxjs';
import { rxResource, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { ListingComponent } from '@pages/courses/listing/listing.component';
import { MagicSelectComponent } from '@shared/magic-select/magic-select.component';

@Component({
  imports: [EditableTitleComponent, RouterLink, ListingComponent, MagicSelectComponent],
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

  readonly courses = toSignal(
    toObservable(this.classId).pipe(
      switchMap((classId) => this._coursesService.getCoursesByClass(classId)),
    ),
  );
}
