import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CommentNotificationResponse } from '@core/dtos/responses/codelabComments/comment-notification.response';
import { NewCommentsPillComponent } from './new-comments-pill.component';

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

describe('NewCommentsPillComponent', () => {
  let fixture: ComponentFixture<NewCommentsPillComponent>;
  let el: HTMLElement;

  const render = (notifications: CommentNotificationResponse[], linked = true) => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    fixture = TestBed.createComponent(NewCommentsPillComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('notifications', notifications);
    fixture.componentRef.setInput('linked', linked);
    fixture.detectChanges();
  };

  it('is hidden when there is nothing new', () => {
    render([]);

    expect(el.hidden).toBe(true);
    expect(el.textContent?.trim()).toBe('');
  });

  it('sums the unread comments and links to the newest thread', () => {
    render([notification({ unreadCount: 2 }), notification({ codelabId: 9, enrollmentId: 13 })]);

    expect(el.hidden).toBe(false);
    expect(el.textContent).toContain('3 new');
    expect(el.querySelector('a')?.getAttribute('href')).toBe('/codelabs/1/details#thread-12');
  });

  it('can be shown without a link', () => {
    render([notification()], false);

    expect(el.querySelector('a')).toBeNull();
    expect(el.textContent).toContain('1 new');
  });
});
