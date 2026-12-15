import { Component, computed, inject } from '@angular/core';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { rxResource } from '@angular/core/rxjs-interop';
import { ItemListingComponent, ListItem } from '@shared/item-listing/item-listing.component';
// CHANGED: new import
import { CommentNotificationsService } from '@core/services/commentNotifications/comment-notifications.service';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';

@Component({
  imports: [ItemListingComponent],
  selector: 'app-codelab-listing',
  styleUrl: './listing.component.css',
  templateUrl: './listing.component.html',
})
export class ListingComponent {
  private readonly _codelabsService = inject(CodelabsService);

  readonly codelabs = rxResource({
    stream: () => this._codelabsService.getAllCodelabs(),
  });

  // CHANGED: new, the unread threads of the coach
  private readonly _notifications = inject(CommentNotificationsService).notifications;

  // CHANGED: adds the new comments, and puts the codelabs that have some first
  protected readonly items = computed<ListItem[] | undefined>(() => {
    if (!this.codelabs.hasValue()) return undefined;
    const items = this.codelabs.value().map((item) => ({
      id: item.id,
      name: item.name,
      link: ['/codelabs', item.id, 'details'],
      newComments: this._notifications().filter(({ codelabId }) => codelabId === item.id),
    }));
    return [
      ...items.filter((item) => item.newComments.length),
      ...items.filter((item) => !item.newComments.length),
    ];
  });
}
