import { Component, inject, input } from '@angular/core';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';

@Component({
  imports: [],
  selector: 'app-module-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _learningModulesService = inject(LearningModulesService);

  readonly courseId = input.required<number>();

  readonly learningModules = toSignal(
    toObservable(this.courseId).pipe(
      switchMap((courseId) => this._learningModulesService.getLearningModulesByCourse(courseId)),
    ),
  );
}
