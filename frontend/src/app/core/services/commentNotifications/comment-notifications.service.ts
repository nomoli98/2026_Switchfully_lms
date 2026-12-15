import { computed, inject, Service, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '@env/environment';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';

export const threadFragment = (enrollmentId: number): string => `thread-${enrollmentId}`;

@Service()
export class CommentNotificationsService {
  private readonly _http = inject(HttpClient);
  private readonly _notifications = signal<CommentNotificationResponse[]>([]);

  readonly notifications = this._notifications.asReadonly();
  readonly unreadCount = computed(() =>
    this._notifications().reduce((total, notification) => total + notification.unreadCount, 0),
  );

  refresh(): void {
    this._http
      .get<CommentNotificationResponse[]>(`${environment.BACKEND_URL}/comment-notifications`)
      .subscribe({
        next: (notifications) => this._notifications.set(notifications),
        // A failed refresh keeps the last known state; the next poll tries again.
        error: () => undefined,
      });
  }

  markThreadAsRead(codelabId: number, enrollmentId: number): void {
    this.removeThread(codelabId, enrollmentId);
    this._http
      .put<void>(
        `${environment.BACKEND_URL}/codelabs/${codelabId}/comments/enrollments/${enrollmentId}/read`,
        null,
      )
      // Refresh afterwards so a poll that raced with this call cannot bring the thread back.
      .subscribe({ next: () => this.refresh(), error: () => this.refresh() });
  }

  threadAnswered(codelabId: number, enrollmentId: number): void {
    this.removeThread(codelabId, enrollmentId);
    this.refresh();
  }

  private removeThread(codelabId: number, enrollmentId: number): void {
    this._notifications.update((notifications) =>
      notifications.filter(
        (notification) =>
          notification.codelabId !== codelabId || notification.enrollmentId !== enrollmentId,
      ),
    );
  }
}
