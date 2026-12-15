import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { threadFragment } from '@core/services/commentNotifications/comment-notifications.service';

// CHANGED: new component
/** Red "2 new" pill for unread comments. Hidden when there are none. */
@Component({
  imports: [RouterLink],
  selector: 'app-new-comments-pill',
  templateUrl: './new-comments-pill.component.html',
  host: { class: 'flex-shrink-0 lh-1', '[hidden]': '!count()' },
})
export class NewCommentsPillComponent {
  /** The unread threads to count, newest first (the order of CommentNotificationsService). */
  readonly notifications = input.required<CommentNotificationResponse[]>();
  /** Links to the newest thread. Turn off inside a button or another link. */
  readonly linked = input(true);

  protected readonly newest = computed(() => this.notifications().at(0));
  protected readonly count = computed(() =>
    this.notifications().reduce((total, notification) => total + notification.unreadCount, 0),
  );
  protected readonly threadFragment = threadFragment;
}
