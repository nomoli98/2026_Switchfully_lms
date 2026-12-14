import { Component, computed, DestroyRef, ElementRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { filter } from 'rxjs';
import {
  CommentNotificationsService,
  threadFragment,
} from '@core/services/commentNotifications/comment-notifications.service';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { AuthService } from '@core/services/auth/auth.service';

export const MAX_DISPLAYED_COUNT = 99;

@Component({
  imports: [RouterLink, DatePipe],
  selector: 'app-notification-bell',
  styleUrl: './notification-bell.component.css',
  templateUrl: './notification-bell.component.html',
  host: {
    '(document:click)': 'closeIfOutside($event)',
    '(document:keydown.escape)': 'close()',
  },
})
export class NotificationBellComponent {
  private readonly _host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly _router = inject(Router);
  private readonly _notificationsService = inject(CommentNotificationsService);
  protected readonly auth = inject(AuthService);

  protected readonly notifications = this._notificationsService.notifications;
  protected readonly unreadCount = this._notificationsService.unreadCount;
  protected readonly displayedCount = computed(() =>
    this.unreadCount() > MAX_DISPLAYED_COUNT ? `${MAX_DISPLAYED_COUNT}+` : `${this.unreadCount()}`,
  );
  protected readonly threadFragment = threadFragment;

  readonly open = signal(false);

  constructor() {
    this._notificationsService.refresh();
    this._router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe(() => this._notificationsService.refresh());
  }

  protected titleOf(notification: CommentNotificationResponse): string {
    return this.auth.isCoach()
      ? `${notification.studentName} on ${notification.codelabName}`
      : `New reply on ${notification.codelabName}`;
  }

  toggle(): void {
    this.open.update((open) => !open);
  }

  close(): void {
    this.open.set(false);
  }

  closeIfOutside(event: MouseEvent): void {
    if (!this._host.nativeElement.contains(event.target as Node)) {
      this.close();
    }
  }
}
