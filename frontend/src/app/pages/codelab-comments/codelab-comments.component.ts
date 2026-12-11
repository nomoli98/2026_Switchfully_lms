import { Component, computed, inject, input, signal } from '@angular/core';
import { CodelabCommentResponse } from '@core/dtos/responses/codelabComments/codelab-comment.response';
import { CodelabCommentsService } from '@core/services/codelabComments/codelab-comments.service';
import { AuthService } from '@core/services/auth/auth.service';
import { Role } from '@core/auth/auth';
import { rxResource } from '@angular/core/rxjs-interop';
import { of } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe, NgTemplateOutlet } from '@angular/common';

export interface CommentThread {
  enrollmentId: number;
  studentName: string;
  comments: CodelabCommentResponse[];
}

export const MY_THREAD = 'me';

export const MAX_COMMENT_LENGTH = 2000;

@Component({
  imports: [DatePipe, NgTemplateOutlet],
  selector: 'app-codelab-comments',
  styleUrl: './codelab-comments.component.css',
  templateUrl: './codelab-comments.component.html',
})
export class CodelabCommentsComponent {
  private readonly _commentsService = inject(CodelabCommentsService);
  private readonly _auth = inject(AuthService);

  readonly codelabId = input.required<number>();

  protected readonly role = this._auth.mainRole;
  protected readonly isCoach = computed(() => this.role() === Role.Coach);
  protected readonly maxLength = MAX_COMMENT_LENGTH;
  protected readonly myThread = MY_THREAD;

  readonly comments = rxResource({
    params: () => ({ codelabId: this.codelabId(), role: this.role() }),
    stream: ({ params: { codelabId, role } }) => {
      switch (role) {
        case Role.Coach:
          return this._commentsService.getCommentsForCoach(codelabId);
        case Role.Student:
          return this._commentsService.getMyComments(codelabId);
        default:
          return of<CodelabCommentResponse[]>([]);
      }
    },
  });

  protected readonly threads = computed<CommentThread[]>(() => {
    const threads = new Map<number, CommentThread>();
    for (const comment of this.comments.hasValue() ? this.comments.value() : []) {
      const thread = threads.get(comment.enrollmentId) ?? {
        enrollmentId: comment.enrollmentId,
        studentName: comment.studentName,
        comments: [],
      };
      thread.comments.push(comment);
      threads.set(comment.enrollmentId, thread);
    }
    return [...threads.values()];
  });

  protected readonly drafts = signal<Record<string, string>>({});
  protected readonly sendingKey = signal<string | null>(null);
  protected readonly error = signal<{ key: string; message: string } | null>(null);

  protected draftOf(key: string): string {
    return this.drafts()[key] ?? '';
  }

  protected setDraft(key: string, value: string): void {
    this.drafts.update((drafts) => ({ ...drafts, [key]: value }));
  }

  protected errorFor(key: string): string | null {
    const error = this.error();
    return error?.key === key ? error.message : null;
  }

  protected submit(key: string): void {
    if (this.sendingKey()) return;

    const content = this.draftOf(key).trim();
    if (!content) {
      this.error.set({ key, message: 'A comment cannot be empty.' });
      return;
    }

    const request =
      key === MY_THREAD
        ? this._commentsService.addMyComment(this.codelabId(), content)
        : this._commentsService.replyToStudent(this.codelabId(), Number(key), content);

    this.sendingKey.set(key);
    this.error.set(null);
    request.subscribe({
      next: (created) => {
        this.comments.value.update((comments) => [...(comments ?? []), created]);
        this.setDraft(key, '');
        this.sendingKey.set(null);
      },
      error: (response: HttpErrorResponse) => {
        this.error.set({ key, message: this.messageFor(response) });
        this.sendingKey.set(null);
      },
    });
  }

  private messageFor(response: HttpErrorResponse): string {
    if (!this.isCoach() && response.status === 404) {
      return 'You need to be in a class before you can leave a comments.';
    }
    if (this.isCoach() && response.status === 403) {
      return 'You can only reply to students of your own classes.';
    }
    return 'Could not save the comment. Please try again.';
  }
}
