import { Component, inject, input, signal } from '@angular/core';
import { EditableTitleComponent } from '@shared/editable-title/editable-title.component';
import { CoursesService } from '@core/services/courses/courses.service';
import { toSignal } from '@angular/core/rxjs-interop';
import { tap } from 'rxjs';

@Component({
  imports: [EditableTitleComponent],
  selector: 'app-details',
  styleUrl: './details.component.css',
  templateUrl: './details.component.html',
})
export class DetailsComponent {
  private readonly _coursesService = inject(CoursesService);

  readonly courseId = input.required<number>();

  private currentCourse = toSignal(this._coursesService.getCurrentCourse(this.courseId()));
  private title = signal<string | undefined>(this.currentCourse()?.name);

  readonly editName = (updatedName: string) => {
    this._coursesService.updateCourseName(this.courseId(), { name: updatedName }).pipe(tap((response) => this.title.set(response.name)))
  };
}
