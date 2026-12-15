import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { CommentNotificationsService } from '@core/services/commentNotifications/comment-notifications.service';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { AuthService } from '@core/services/auth/auth.service';
import { NotificationBellComponent } from './notification-bell.component';

describe('NotificationBellComponent', () => {
  let fixture: ComponentFixture<NotificationBellComponent>;
  let el: HTMLElement;

  const notification = (
    overrides: Partial<CommentNotificationResponse>,
  ): CommentNotificationResponse => ({
    codelabId: 7,
    codelabName: 'Hello world',
    enrollmentId: 3,
    studentName: 'Ada',
    unreadCount: 1,
    latestAuthorName: 'Ada',
    latestContent: 'I am stuck',
    latestCreatedAt: '2026-12-11T10:00:00',
    // CHANGED: new fields
    classId: 1,
    studentId: 2,
    subModuleId: 5,
    ...overrides,
  });

  const notifications = signal<CommentNotificationResponse[]>([]);
  const unreadCount = signal(0);
  const notificationsServiceMock = { notifications, unreadCount, refresh: vi.fn() };
  const isCoach = signal(true);
  const authServiceMock = { isCoach };

  const show = (items: CommentNotificationResponse[]) => {
    notifications.set(items);
    unreadCount.set(items.reduce((total, item) => total + item.unreadCount, 0));
  };

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  };

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [NotificationBellComponent],
      providers: [
        provideRouter([{ path: '**', children: [] }]),
        { provide: CommentNotificationsService, useValue: notificationsServiceMock },
        { provide: AuthService, useValue: authServiceMock },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(NotificationBellComponent);
    el = fixture.nativeElement as HTMLElement;
    await render();
  };

  const bell = () => el.querySelector<HTMLButtonElement>('button')!;
  const menu = () => el.querySelector<HTMLElement>('.dropdown-menu')!;
  const items = () => Array.from(el.querySelectorAll<HTMLAnchorElement>('.notification-item'));

  beforeEach(() => {
    vi.clearAllMocks();
    show([]);
    isCoach.set(true);
  });

  afterEach(() => vi.useRealTimers());

  it('loads the notifications right away', async () => {
    await create();

    expect(notificationsServiceMock.refresh).toHaveBeenCalledTimes(1);
  });

  it('does not poll in the background', async () => {
    vi.useFakeTimers();
    await create();

    vi.advanceTimersByTime(10 * 60_000);

    expect(notificationsServiceMock.refresh).toHaveBeenCalledTimes(1);
  });

  it('refreshes after every navigation', async () => {
    await create();

    await TestBed.inject(Router).navigateByUrl('/codelabs/all');

    expect(notificationsServiceMock.refresh).toHaveBeenCalledTimes(2);
  });

  it('shows no counter when everything is read', async () => {
    await create();

    expect(el.querySelector('.unread-count')).toBeNull();
    expect(bell().getAttribute('aria-label')).toBe('0 unread comments');
  });

  it('shows the total number of unread comments', async () => {
    show([notification({ unreadCount: 2 }), notification({ enrollmentId: 4, unreadCount: 1 })]);
    await create();

    expect(el.querySelector('.unread-count')?.textContent?.trim()).toBe('3');
    expect(bell().getAttribute('aria-label')).toBe('3 unread comments');
  });

  it('caps the counter at 99+', async () => {
    show([notification({ unreadCount: 150 })]);
    await create();

    expect(el.querySelector('.unread-count')?.textContent?.trim()).toBe('99+');
  });

  it('opens and closes the dropdown with the bell', async () => {
    await create();
    expect(menu().classList).not.toContain('show');

    bell().click();
    await render();
    expect(menu().classList).toContain('show');
    expect(bell().getAttribute('aria-expanded')).toBe('true');

    bell().click();
    await render();
    expect(menu().classList).not.toContain('show');
  });

  it('closes the dropdown when clicking outside or pressing Escape', async () => {
    await create();

    bell().click();
    await render();
    document.body.click();
    await render();
    expect(menu().classList).not.toContain('show');

    bell().click();
    await render();
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    await render();
    expect(menu().classList).not.toContain('show');
  });

  it('shows an empty state', async () => {
    await create();

    expect(menu().textContent).toContain("You're all caught up.");
  });

  it('lists the threads for a coach with the student, the codelab and the latest comment', async () => {
    show([
      notification({ unreadCount: 2, latestContent: 'Still stuck' }),
      notification({ codelabId: 8, codelabName: 'Loops', enrollmentId: 4, studentName: 'Linus' }),
    ]);
    await create();

    expect(items().length).toBe(2);
    expect(items()[0].querySelector('.notification-title')?.textContent?.trim()).toBe(
      'Ada on Hello world',
    );
    expect(items()[0].querySelector('.badge')?.textContent?.trim()).toBe('2');
    expect(items()[0].querySelector('.notification-preview')?.textContent?.trim()).toBe(
      'Ada: Still stuck',
    );
    expect(items()[1].querySelector('.badge')).toBeNull();
  });

  it('describes a coach reply for a student', async () => {
    isCoach.set(false);
    show([notification({ latestAuthorName: 'Coach Bob', latestContent: 'Try a loop' })]);
    await create();

    expect(items()[0].querySelector('.notification-title')?.textContent?.trim()).toBe(
      'New reply on Hello world',
    );
  });

  it('links each item to its thread on the codelab page and closes the dropdown', async () => {
    show([notification({ codelabId: 8, enrollmentId: 4 })]);
    await create();
    bell().click();
    await render();

    expect(items()[0].getAttribute('href')).toBe('/codelabs/8/details#thread-4');

    items()[0].click();
    await render();
    expect(menu().classList).not.toContain('show');
  });
});
