import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { CommentNotificationsService } from '@core/services/commentNotifications/comment-notifications.service';
import { Observable, of, throwError } from 'rxjs';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { ListingComponent } from './listing.component';

// CHANGED: new, for the tests on the new comments
const notification = (
  overrides: Partial<CommentNotificationResponse> = {},
): CommentNotificationResponse => ({
  codelabId: 1,
  codelabName: 'FizzBuzz',
  enrollmentId: 12,
  studentName: 'Anna',
  unreadCount: 1,
  latestAuthorName: 'Anna',
  latestContent: 'Help',
  latestCreatedAt: '2026-12-15T10:00:00',
  classId: 1,
  studentId: 2,
  subModuleId: 7,
  ...overrides,
});

describe('Codelabs ListingComponent', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;
  let data$: Observable<unknown[]>;
  const notifications = signal<CommentNotificationResponse[]>([]);

  beforeEach(() => notifications.set([]));

  const first = { id: 5, name: 'Hello world' };
  const second = { id: 6, name: 'REST basics' };

  const rows = () => Array.from(el.querySelectorAll('[data-testid="item-row"]'));
  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };

  const setup = async (stream: Observable<unknown[]>, waitForData = true) => {
    data$ = stream;
    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [
        provideRouter([]),
        { provide: CodelabsService, useValue: { getAllCodelabs: () => data$ } },
        { provide: CommentNotificationsService, useValue: { notifications } },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ListingComponent);
    el = fixture.nativeElement as HTMLElement;
    if (waitForData) {
      await render();
    } else {
      fixture.detectChanges();
    }
  };

  it('shows a loading skeleton while the data is loading', async () => {
    await setup(new Observable<unknown[]>(), false);
    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('shows the heading, one row per item and a link to its detail page', async () => {
    await setup(of([first, second]));

    expect(el.querySelector('h2')?.textContent?.trim()).toBe('Codelabs');
    expect(rows()).toHaveLength(2);
    expect(rows()[0].querySelector('a')?.getAttribute('href')).toBe('/codelabs/5/details');
  });

  it('shows the empty text when there is nothing', async () => {
    await setup(of([]));

    expect(el.textContent).toContain('No codelabs yet.');
  });

  it('shows an error when loading fails', async () => {
    await setup(throwError(() => new Error('boom')));

    expect(el.querySelector('.alert-danger')).not.toBeNull();
  });

  // CHANGED: new test
  it('puts the codelabs with new comments first, with a link to the newest thread', async () => {
    await setup(of([first, second]));
    expect(el.querySelector('[data-testid="new-comments"]')).toBeNull();

    notifications.set([notification({ codelabId: 6, unreadCount: 2 })]);
    await render();

    expect(rows()[0].textContent).toContain('REST basics');
    const pill = rows()[0].querySelector('[data-testid="new-comments"]');
    expect(pill?.textContent).toContain('2 new');
    expect(pill?.getAttribute('href')).toBe('/codelabs/6/details#thread-12');
    expect(rows()[1].querySelector('[data-testid="new-comments"]')).toBeNull();
  });

  it('never shows remove buttons', async () => {
    await setup(of([first]));

    expect(el.querySelector('button.btn-outline-danger')).toBeNull();
  });
});
