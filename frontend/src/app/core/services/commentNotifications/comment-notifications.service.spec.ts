import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { CommentNotificationsService, threadFragment } from './comment-notifications.service';

describe('CommentNotificationsService', () => {
  let service: CommentNotificationsService;
  let http: HttpTestingController;

  const NOTIFICATIONS_URL = `${environment.BACKEND_URL}/comment-notifications`;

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

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CommentNotificationsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('starts empty', () => {
    expect(service.notifications()).toEqual([]);
    expect(service.unreadCount()).toBe(0);
  });

  it('loads the unread threads and sums their unread comments', () => {
    service.refresh();

    const req = http.expectOne(NOTIFICATIONS_URL);
    expect(req.request.method).toBe('GET');
    req.flush([
      notification({ unreadCount: 2 }),
      notification({ enrollmentId: 4, unreadCount: 3 }),
    ]);

    expect(service.notifications().length).toBe(2);
    expect(service.unreadCount()).toBe(5);
  });

  it('keeps the last known notifications when a refresh fails', () => {
    service.refresh();
    http.expectOne(NOTIFICATIONS_URL).flush([notification({})]);

    service.refresh();
    http.expectOne(NOTIFICATIONS_URL).flush('boom', { status: 500, statusText: 'Server Error' });

    expect(service.unreadCount()).toBe(1);
  });

  it('removes a thread right away when marking it as read, then refreshes', () => {
    service.refresh();
    http
      .expectOne(NOTIFICATIONS_URL)
      .flush([notification({ enrollmentId: 3 }), notification({ enrollmentId: 4 })]);

    service.markThreadAsRead(7, 3);

    expect(service.notifications().map((n) => n.enrollmentId)).toEqual([4]);
    const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/7/comments/enrollments/3/read`);
    expect(req.request.method).toBe('PUT');
    req.flush(null);

    http.expectOne(NOTIFICATIONS_URL).flush([notification({ enrollmentId: 4 })]);
    expect(service.unreadCount()).toBe(1);
  });

  it('removes an answered thread right away and refreshes without marking it again', () => {
    service.refresh();
    http
      .expectOne(NOTIFICATIONS_URL)
      .flush([notification({ enrollmentId: 3 }), notification({ enrollmentId: 4 })]);

    service.threadAnswered(7, 3);

    expect(service.notifications().map((n) => n.enrollmentId)).toEqual([4]);
    http.expectOne(NOTIFICATIONS_URL).flush([notification({ enrollmentId: 4 })]);
    expect(service.unreadCount()).toBe(1);
  });

  it('builds the anchor of a thread', () => {
    expect(threadFragment(3)).toBe('thread-3');
  });
});
