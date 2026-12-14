import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { signal } from '@angular/core';
import { AuthService } from '@core/services/auth/auth.service';
import { Role } from '@core/auth/auth';
import { CodelabCommentsService } from '@core/services/codelabComments/codelab-comments.service';
import { CodelabCommentResponse } from '@core/dtos/responses/codelabComments/codelab-comment.response';
import { CodelabCommentsComponent } from './codelab-comments.component';

describe('Codelab CommentsComponent', () => {
  let fixture: ComponentFixture<CodelabCommentsComponent>;
  let el: HTMLElement;

  const comment = (overrides: Partial<CodelabCommentResponse>): CodelabCommentResponse => ({
    id: 1,
    codelabId: 7,
    enrollmentId: 3,
    studentName: 'Ada',
    authorId: 10,
    authorName: 'Ada',
    writtenByStudent: true,
    content: 'I am stuck',
    createdAt: '2026-12-11T10:00:00',
    updatedAt: null,
    read: false,
    ...overrides,
  });

  const commentsServiceMock = {
    getMyComments: vi.fn((_codelabId: number) => of<CodelabCommentResponse[]>([])),
    addMyComment: vi.fn((codelabId: number, content: string) =>
      of(comment({ id: 99, codelabId, content })),
    ),
    getCommentsForCoach: vi.fn((_codelabId: number) => of<CodelabCommentResponse[]>([])),
    replyToStudent: vi.fn((codelabId: number, enrollmentId: number, content: string) =>
      of(
        comment({
          id: 100,
          codelabId,
          enrollmentId,
          content,
          authorId: 20,
          authorName: 'Coach Bob',
          writtenByStudent: false,
        }),
      ),
    ),
  };
  const mainRole = signal<Role | null>(Role.Student);
  const authServiceMock = { mainRole };
  const loginAs = (role: Role | null) => mainRole.set(role);

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  };

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [CodelabCommentsComponent],
      providers: [
        { provide: CodelabCommentsService, useValue: commentsServiceMock },
        { provide: AuthService, useValue: authServiceMock },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(CodelabCommentsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('codelabId', 7);
    await render();
  };

  const type = async (textarea: HTMLTextAreaElement, value: string) => {
    textarea.value = value;
    textarea.dispatchEvent(new Event('input'));
    await render();
  };

  const submit = async (form: HTMLFormElement) => {
    form.dispatchEvent(new Event('submit'));
    await render();
  };

  const contents = () =>
    Array.from(el.querySelectorAll('.comment-content')).map((p) => p.textContent?.trim());

  beforeEach(() => {
    vi.clearAllMocks();
    loginAs(Role.Student);
  });

  describe('as a student', () => {
    it('loads only their own thread', async () => {
      commentsServiceMock.getMyComments.mockReturnValueOnce(
        of([
          comment({ id: 1, content: 'I am stuck' }),
          comment({
            id: 2,
            content: 'Try a loop',
            authorName: 'Coach Bob',
            writtenByStudent: false,
          }),
        ]),
      );
      await create();

      expect(commentsServiceMock.getMyComments).toHaveBeenCalledExactlyOnceWith(7);
      expect(commentsServiceMock.getCommentsForCoach).not.toHaveBeenCalled();
      expect(el.querySelector('h2')?.textContent?.trim()).toBe('My comments');
      expect(contents()).toEqual(['I am stuck', 'Try a loop']);
      expect(el.querySelector('.comment-coach .badge')?.textContent?.trim()).toBe('Coach');
    });

    it('shows an empty state when there are no comments yet', async () => {
      await create();

      expect(el.textContent).toContain('You have no comments on this codelab yet.');
    });

    it('adds a trimmed comment and shows it in the thread', async () => {
      await create();

      await type(el.querySelector('textarea')!, '  I am stuck  ');
      await submit(el.querySelector('form')!);

      expect(commentsServiceMock.addMyComment).toHaveBeenCalledExactlyOnceWith(7, 'I am stuck');
      expect(contents()).toEqual(['I am stuck']);
      expect(el.querySelector('textarea')!.value).toBe('');
    });

    it('does not send an empty comment', async () => {
      await create();

      await type(el.querySelector('textarea')!, '   ');
      await submit(el.querySelector('form')!);

      expect(commentsServiceMock.addMyComment).not.toHaveBeenCalled();
      expect(el.textContent).toContain('A comment cannot be empty.');
    });

    it('explains that a class is needed when the student is not in one', async () => {
      commentsServiceMock.addMyComment.mockReturnValueOnce(
        throwError(() => new HttpErrorResponse({ status: 404 })),
      );
      await create();

      await type(el.querySelector('textarea')!, 'Hello');
      await submit(el.querySelector('form')!);

      expect(el.textContent).toContain('You need to be in a class before you can leave a comment.');
      expect(el.querySelector('textarea')!.value).toBe('Hello');
    });
  });

  describe('as a coach', () => {
    beforeEach(() => loginAs(Role.Coach));

    it('groups the comments per student', async () => {
      commentsServiceMock.getCommentsForCoach.mockReturnValueOnce(
        of([
          comment({ id: 1, enrollmentId: 3, studentName: 'Ada', content: 'Help' }),
          comment({ id: 2, enrollmentId: 3, studentName: 'Ada', content: 'Still stuck' }),
          comment({
            id: 3,
            enrollmentId: 4,
            studentName: 'Linus',
            authorName: 'Linus',
            content: 'Done?',
          }),
        ]),
      );
      await create();

      expect(commentsServiceMock.getCommentsForCoach).toHaveBeenCalledExactlyOnceWith(7);
      expect(commentsServiceMock.getMyComments).not.toHaveBeenCalled();
      const threads = el.querySelectorAll('.comment-thread');
      expect(threads.length).toBe(2);
      expect(threads[0].querySelector('h3')?.textContent?.trim()).toBe('Ada');
      expect(threads[0].querySelectorAll('.comment').length).toBe(2);
      expect(threads[1].querySelector('h3')?.textContent?.trim()).toBe('Linus');
    });

    it('shows an empty state when no student commented', async () => {
      await create();

      expect(el.textContent).toContain('No student has commented on this codelab yet.');
      expect(el.querySelector('form')).toBeNull();
    });

    it('replies in the thread of the right student', async () => {
      commentsServiceMock.getCommentsForCoach.mockReturnValueOnce(
        of([
          comment({ id: 1, enrollmentId: 3, studentName: 'Ada', content: 'Help' }),
          comment({ id: 2, enrollmentId: 4, studentName: 'Linus', content: 'Done?' }),
        ]),
      );
      await create();

      const linus = el.querySelector<HTMLElement>('[data-enrollment-id="4"]')!;
      await type(linus.querySelector('textarea')!, 'Looks good');
      await submit(linus.querySelector('form')!);

      expect(commentsServiceMock.replyToStudent).toHaveBeenCalledExactlyOnceWith(
        7,
        4,
        'Looks good',
      );
      const updated = el.querySelector<HTMLElement>('[data-enrollment-id="4"]')!;
      expect(
        Array.from(updated.querySelectorAll('.comment-content')).map((p) => p.textContent?.trim()),
      ).toEqual(['Done?', 'Looks good']);
      expect(
        el.querySelector('[data-enrollment-id="3"]')!.querySelectorAll('.comment').length,
      ).toBe(1);
    });

    it('shows an error when the reply could not be saved', async () => {
      commentsServiceMock.getCommentsForCoach.mockReturnValueOnce(
        of([comment({ id: 1, enrollmentId: 3 })]),
      );
      commentsServiceMock.replyToStudent.mockReturnValueOnce(
        throwError(() => new HttpErrorResponse({ status: 403 })),
      );
      await create();

      await type(el.querySelector('textarea')!, 'Hi');
      await submit(el.querySelector('form')!);

      expect(el.textContent).toContain('You can only reply to students of your own classes.');
    });
  });

  it('shows nothing and calls no endpoint for a user without coach or student role', async () => {
    loginAs(null);
    await create();

    expect(commentsServiceMock.getMyComments).not.toHaveBeenCalled();
    expect(commentsServiceMock.getCommentsForCoach).not.toHaveBeenCalled();
    expect(el.querySelector('section')).toBeNull();
  });

  it('shows an error when the comments could not be loaded', async () => {
    commentsServiceMock.getMyComments.mockReturnValueOnce(throwError(() => new Error('500')));
    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'Could not load the comments.',
    );
  });
});
