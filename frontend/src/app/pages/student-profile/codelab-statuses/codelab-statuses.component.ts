import { Component, computed, inject, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of } from 'rxjs';
import { CodelabProgressStatusEnum } from '@core/enums/codelab-progress-status.enum';
import { StudentCodelabResponse } from '@core/dtos/responses/studentProfiles/student-profile.response';
import { CodelabProgressesService } from '@core/services/codelabProgresses/codelab-progresses.service';
// CHANGED: also imports CommentNotificationsService
import {
  CommentNotificationsService,
  threadFragment,
} from '@core/services/commentNotifications/comment-notifications.service';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
// CHANGED: new import
import { NewCommentsPillComponent } from '@shared/new-comments-pill/new-comments-pill.component';

/**
 * The codelabs of one submodule, loaded when this component is shown.
 * When `editable`, every codelab has a select and one button saves all the changes.
 */
@Component({
  // CHANGED: added NewCommentsPillComponent
  imports: [DatePipe, RouterLink, NewCommentsPillComponent],
  selector: 'app-codelab-statuses',
  templateUrl: './codelab-statuses.component.html',
})
export class CodelabStatusesComponent {
  private readonly _studentProfilesService = inject(StudentProfilesService);
  private readonly _codelabProgressesService = inject(CodelabProgressesService);

  readonly studentId = input.required<number>();
  readonly subModuleId = input.required<number>();
  /** The comment thread of the student on a codelab is the one of this enrollment. */
  readonly enrollmentId = input.required<number>();
  /** True for the logged in student, who sees links to their codelabs. */
  readonly own = input(false);
  readonly editable = input(false);
  /** Only shows this codelab, without its name and links. For the detail page of a codelab. */
  readonly codelabId = input<number>();
  /** Emitted after at least one status was saved. */
  readonly changed = output<void>();

  readonly codelabs = rxResource({
    params: () => ({
      studentId: this.studentId(),
      subModuleId: this.subModuleId(),
      own: this.own(),
      codelabId: this.codelabId(),
    }),
    stream: ({ params }) =>
      (params.own
        ? this._studentProfilesService.getMyCodelabs(params.subModuleId)
        : this._studentProfilesService.getCodelabs(params.studentId, params.subModuleId)
      ).pipe(
        map((codelabs) =>
          params.codelabId === undefined
            ? codelabs
            : codelabs.filter((codelab) => codelab.id === params.codelabId),
        ),
      ),
  });

  /** Chosen but not saved yet: codelab id → new status. */
  private readonly _edits = signal<ReadonlyMap<number, CodelabProgressStatusEnum>>(new Map());
  protected readonly editCount = computed(() => this._edits().size);
  protected readonly saving = signal(false);
  protected readonly message = signal<'saved' | 'failed' | null>(null);

  protected readonly threadFragment = threadFragment;

  // CHANGED: new, the unread thread of this student on a codelab (none or one)
  private readonly _notifications = inject(CommentNotificationsService).notifications;
  protected newCommentsOn(codelabId: number) {
    return this._notifications().filter(
      (notification) =>
        notification.codelabId === codelabId && notification.enrollmentId === this.enrollmentId(),
    );
  }

  protected readonly statuses = Object.values(CodelabProgressStatusEnum);
  protected readonly labels: Record<CodelabProgressStatusEnum, string> = {
    NOT_STARTED: 'Not started',
    BUSY: 'Busy',
    TESTING: 'Testing',
    REFACTORING: 'Refactoring',
    STUCK: 'Stuck',
    FEEDBACK_NEEDED: 'Feedback needed',
    DONE: 'Done',
  };

  protected statusOf(codelab: StudentCodelabResponse): CodelabProgressStatusEnum {
    return this._edits().get(codelab.id) ?? codelab.status;
  }

  protected choose(codelab: StudentCodelabResponse, event: Event): void {
    const status = (event.target as HTMLSelectElement).value as CodelabProgressStatusEnum;
    this.message.set(null);
    this._edits.update((edits) => {
      const next = new Map(edits);
      if (status === codelab.status) next.delete(codelab.id);
      else next.set(codelab.id, status);
      return next;
    });
  }

  /** One request per changed codelab. The ones that fail stay selected, so they can be saved again. */
  protected save(): void {
    if (this.saving() || !this.codelabs.hasValue()) return;
    const edits = this._edits();
    const requests = this.codelabs
      .value()
      .filter((codelab) => edits.has(codelab.id) && codelab.progressId !== null)
      .map((codelab) =>
        this._codelabProgressesService
          .updateCodelabProgressStatus(codelab.progressId!, { statusEnum: edits.get(codelab.id)! })
          .pipe(
            map(() => codelab.id),
            catchError(() => of(null)),
          ),
      );
    if (!requests.length) return;

    this.saving.set(true);
    this.message.set(null);
    forkJoin(requests).subscribe((results) => {
      const savedIds = new Set(results.filter((id) => id !== null));
      this.markAsSaved(savedIds, edits);
      this.saving.set(false);
      this.message.set(savedIds.size === results.length ? 'saved' : 'failed');
      if (savedIds.size) this.changed.emit();
    });
  }

  private markAsSaved(
    ids: ReadonlySet<number>,
    edits: ReadonlyMap<number, CodelabProgressStatusEnum>,
  ): void {
    const now = new Date().toISOString();
    this.codelabs.update((codelabs) =>
      codelabs?.map((codelab) => {
        if (!ids.has(codelab.id)) return codelab;
        const status = edits.get(codelab.id)!;
        const started = status !== CodelabProgressStatusEnum.NOT_STARTED;
        return { ...codelab, status, lastActivityAt: started ? now : null };
      }),
    );
    this._edits.update((current) => new Map([...current].filter(([id]) => !ids.has(id))));
  }

  protected badgeClass(status: CodelabProgressStatusEnum): string {
    switch (status) {
      case CodelabProgressStatusEnum.DONE:
        return 'text-bg-success';
      case CodelabProgressStatusEnum.STUCK:
        return 'text-bg-danger';
      case CodelabProgressStatusEnum.FEEDBACK_NEEDED:
        return 'text-bg-warning';
      case CodelabProgressStatusEnum.NOT_STARTED:
        return 'text-bg-light border';
      default:
        return 'text-bg-primary';
    }
  }
}
