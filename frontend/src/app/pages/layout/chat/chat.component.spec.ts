import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '@core/services/auth/auth.service';
import { ChatService } from '@core/services/chat/chat.service';
import { ChatResponse } from '@core/dtos/responses/chat/chat.response';
import { ChatComponent } from './chat.component';

describe('ChatComponent', () => {
  let fixture: ComponentFixture<ChatComponent>;
  let el: HTMLElement;

  const chatServiceMock = { sendMessage: vi.fn(), confirm: vi.fn() };
  const isCoach = signal(true);

  const answer = (overrides: Partial<ChatResponse> = {}): ChatResponse => ({
    conversationId: 'c1',
    reply: 'Hello!',
    confirmation: null,
    ...overrides,
  });
  const question = (destructive = false): ChatResponse =>
    answer({
      reply: 'I will rename Java.',
      confirmation: {
        id: 'p1',
        actions: [
          {
            title: 'Rename course',
            destructive,
            details: [
              { label: 'Course', value: 'Java' },
              { label: 'New name', value: 'Java advanced' },
            ],
          },
        ],
      },
    });

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  };
  const button = (text: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === text);
  const click = async (text: string) => {
    button(text)!.click();
    await render();
  };
  const type = async (text: string) => {
    el.querySelector('textarea')!.value = text;
    await click('Send');
  };
  const lines = () =>
    Array.from(el.querySelectorAll('.chat-line')).map((line) => line.textContent?.trim());

  beforeEach(async () => {
    vi.resetAllMocks();
    isCoach.set(true);
    await TestBed.configureTestingModule({
      imports: [ChatComponent],
      providers: [
        { provide: ChatService, useValue: chatServiceMock },
        { provide: AuthService, useValue: { isCoach } },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ChatComponent);
    el = fixture.nativeElement as HTMLElement;
    await render();
    await click('Ask the assistant');
  });

  it('opens and closes', async () => {
    expect(el.querySelector('.chat-panel')).toBeTruthy();

    el.querySelector<HTMLButtonElement>('.btn-close')!.click();
    await render();

    expect(el.querySelector('.chat-panel')).toBeNull();
  });

  it('shows examples for the role and sends one on click', async () => {
    chatServiceMock.sendMessage.mockReturnValue(of(answer()));
    isCoach.set(false);
    await render();

    await click('Do I have new comments?');

    expect(chatServiceMock.sendMessage).toHaveBeenCalledWith({
      conversationId: null,
      message: 'Do I have new comments?',
    });
  });

  it('shows the message and the reply, and continues the same conversation', async () => {
    chatServiceMock.sendMessage.mockReturnValue(of(answer()));

    await type('Hi');
    await type('Again');

    expect(lines()).toEqual(['Hi', 'Hello!', 'Again', 'Hello!']);
    expect(chatServiceMock.sendMessage).toHaveBeenLastCalledWith({
      conversationId: 'c1',
      message: 'Again',
    });
    expect(el.querySelector('textarea')!.value).toBe('');
  });

  it('sends with Enter but not with Shift+Enter', async () => {
    chatServiceMock.sendMessage.mockReturnValue(of(answer()));
    const input = el.querySelector('textarea')!;
    input.value = 'Hi';

    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', shiftKey: true }));
    expect(chatServiceMock.sendMessage).not.toHaveBeenCalled();

    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    expect(chatServiceMock.sendMessage).toHaveBeenCalledTimes(1);
  });

  it('does not send an empty message, or a second one while it is busy', async () => {
    const pending = new Subject<ChatResponse>();
    chatServiceMock.sendMessage.mockReturnValue(pending);

    await type('   ');
    expect(chatServiceMock.sendMessage).not.toHaveBeenCalled();

    await type('Hi');
    expect(el.querySelector('[data-testid="chat-busy"]')).toBeTruthy();
    expect(button('Send')!.disabled).toBe(true);
  });

  it('shows exactly what will change and does nothing before the click', async () => {
    chatServiceMock.sendMessage.mockReturnValue(of(question()));

    await type('Rename Java');

    const card = el.querySelector('.chat-confirmation')!;
    expect(card.textContent).toContain('Rename course');
    expect(Array.from(card.querySelectorAll('dt, dd')).map((e) => e.textContent)).toEqual([
      'Course',
      'Java',
      'New name',
      'Java advanced',
    ]);
    expect(chatServiceMock.confirm).not.toHaveBeenCalled();
  });

  it.each([
    ['Confirm', true],
    ['Cancel', false],
  ])('%s answers the confirmation once and removes it', async (label, approved) => {
    chatServiceMock.sendMessage.mockReturnValue(of(question()));
    chatServiceMock.confirm.mockReturnValue(of(answer({ reply: 'OK.' })));
    await type('Rename Java');

    await click(label);

    expect(chatServiceMock.confirm).toHaveBeenCalledExactlyOnceWith({
      conversationId: 'c1',
      confirmationId: 'p1',
      approved,
    });
    expect(el.querySelector('.chat-confirmation')).toBeNull();
    expect(lines().at(-1)).toBe('OK.');
  });

  it('shows a red button for a destructive change', async () => {
    chatServiceMock.sendMessage.mockReturnValue(of(question(true)));

    await type('Remove Java');

    expect(button('Confirm')!.classList).toContain('btn-danger');
  });

  it('warns that the change may have been made when the connection is lost', async () => {
    chatServiceMock.sendMessage.mockReturnValue(of(question()));
    chatServiceMock.confirm.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 0 })));
    await type('Rename Java');

    await click('Confirm');

    expect(lines().at(-1)).toContain('may or may not have been made');
  });

  it('starts a new conversation after an expired one', async () => {
    chatServiceMock.sendMessage
      .mockReturnValueOnce(of(answer()))
      .mockReturnValueOnce(
        throwError(() => new HttpErrorResponse({ status: 404, error: { detail: 'Expired.' } })),
      )
      .mockReturnValueOnce(of(answer()));

    await type('Hi');
    await type('Again');
    expect(lines().at(-1)).toBe('Expired.');
    await type('Again');

    expect(chatServiceMock.sendMessage).toHaveBeenLastCalledWith({
      conversationId: null,
      message: 'Again',
    });
  });

  it('clears everything with New chat', async () => {
    chatServiceMock.sendMessage.mockReturnValue(of(question()));
    await type('Rename Java');

    await click('New chat');

    expect(lines()).toEqual([]);
    expect(el.querySelector('.chat-confirmation')).toBeNull();
  });
});
