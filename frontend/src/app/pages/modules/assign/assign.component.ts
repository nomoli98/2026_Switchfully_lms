import { Component, computed, inject, input, output, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { rxResource } from '@angular/core/rxjs-interop';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';

export const ALREADY_ASSIGNED_MESSAGE = 'module already assigned to this course';

@Component({
  imports: [],
  selector: 'app-assign-modules',
  templateUrl: './assign.component.html',
})
export class AssignComponent {
  private readonly _learningModulesService = inject(LearningModulesService);

  readonly courseId = input.required<number>();
  readonly assignedModuleIds = input.required<number[]>();
  readonly assigned = output<LearningModuleSummaryResponse[]>();
  readonly cancelled = output<void>();

  protected readonly ALREADY_ASSIGNED_MESSAGE = ALREADY_ASSIGNED_MESSAGE;

  protected readonly allModules = rxResource({
    stream: () => this._learningModulesService.getAllLearningModules(),
  });

  protected readonly selectedIds = signal<number[]>([]);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  private readonly assignedIds = computed(() => new Set(this.assignedModuleIds()));

  protected isAssigned(moduleId: number): boolean {
    return this.assignedIds().has(moduleId);
  }

  protected isSelected(moduleId: number): boolean {
    return this.selectedIds().includes(moduleId);
  }

  protected toggle(moduleId: number, checked: boolean): void {
    this.selectedIds.update((ids) =>
      checked ? [...ids, moduleId] : ids.filter((id) => id !== moduleId),
    );
  }

  protected submit(): void {
    if (!this.selectedIds().length || this.saving()) return;

    this.saving.set(true);
    this.error.set(null);
    this._learningModulesService
      .assignModulesToCourse(this.courseId(), this.selectedIds())
      .subscribe({
        next: (modules) => {
          this.saving.set(false);
          this.selectedIds.set([]);
          this.assigned.emit(modules);
        },
        error: (err: HttpErrorResponse) => {
          this.saving.set(false);
          this.error.set(
            err.status === 409
              ? 'One of these modules is already assigned to this course.'
              : 'Could not assign the modules. Please try again.',
          );
        },
      });
  }
}
