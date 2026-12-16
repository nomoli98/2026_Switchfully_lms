import {
  afterRenderEffect,
  Component,
  computed,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize, Observable } from 'rxjs';
import { AuthService } from '@core/services/auth/auth.service';
import { ChatService } from '@core/services/chat/chat.service';
import { ChatConfirmation, ChatResponse } from '@core/dtos/responses/chat/chat.response';

interface ChatLine {
  from: 'user' | 'assistant' | 'error';
  text: string;
}

/** Same limit as the backend (ChatMessageRequestDto). */
export const MAX_MESSAGE_LENGTH = 2000;

const SEND_ERROR = 'The assistant could not be reached. Please try again.';
const CONFIRM_ERROR =
  'The connection was lost. The change may or may not have been made: please check before you try again.';

@Component({
  selector: 'app-chat',
  styleUrl: './chat.component.css',
  templateUrl: './chat.component.html',
})
export class ChatComponent {
  private readonly _chatService = inject(ChatService);
  private readonly _auth = inject(AuthService);

  private readonly _messageList = viewChild<ElementRef<HTMLElement>>('messageList');
  private readonly _messageInput = viewChild<ElementRef<HTMLTextAreaElement>>('messageInput');
  private _conversationId: string | null = null;

  protected readonly maxLength = MAX_MESSAGE_LENGTH;
  protected readonly open = signal(false);
  protected readonly busy = signal(false);
  protected readonly lines = signal<ChatLine[]>([]);
  protected readonly confirmation = signal<ChatConfirmation | null>(null);
  protected readonly destructive = computed(
    () => this.confirmation()?.actions.some((action) => action.destructive) ?? false,
  );
  protected readonly examples = computed(() =>
    this._auth.isCoach()
      ? ['Which students are stuck?', 'How are my classes doing?']
      : ["Which codelabs haven't I started yet?", 'Do I have new comments?'],
  );

  constructor() {
    afterRenderEffect(() => {
      this.lines();
      this.confirmation();
      this.busy();
      const list = this._messageList()?.nativeElement;
      if (list) list.scrollTop = list.scrollHeight;
    });
    afterRenderEffect(() => {
      if (this.open()) this._messageInput()?.nativeElement.focus();
    });
  }

  protected toggle(): void {
    this.open.update((open) => !open);
  }

  protected startNewConversation(): void {
    if (this.busy()) return;
    this._conversationId = null;
    this.lines.set([]);
    this.confirmation.set(null);
  }

  protected onEnter(event: Event, input: HTMLTextAreaElement): void {
    const { shiftKey, isComposing } = event as KeyboardEvent;
    if (shiftKey || isComposing) return; // Shift+Enter: a new line
    event.preventDefault();
    this.submit(input);
  }

  protected submit(input: HTMLTextAreaElement): void {
    if (this.send(input.value)) input.value = '';
  }

  protected send(text: string): boolean {
    const message = text.trim();
    if (!message || this.busy()) return false;

    this.addLine('user', message);
    this.handle(
      this._chatService.sendMessage({ conversationId: this._conversationId, message }),
      SEND_ERROR,
    );
    return true;
  }

  protected answerConfirmation(approved: boolean): void {
    const confirmation = this.confirmation();
    if (!confirmation || !this._conversationId || this.busy()) return;

    this.addLine('user', approved ? 'Confirmed' : 'Cancelled');
    this.handle(
      this._chatService.confirm({
        conversationId: this._conversationId,
        confirmationId: confirmation.id,
        approved,
      }),
      approved ? CONFIRM_ERROR : SEND_ERROR,
    );
  }

  private handle(response$: Observable<ChatResponse>, defaultError: string): void {
    this.confirmation.set(null);
    this.busy.set(true);
    response$.pipe(finalize(() => this.busy.set(false))).subscribe({
      next: (response) => {
        this._conversationId = response.conversationId;
        this.addLine('assistant', response.reply);
        this.confirmation.set(response.confirmation);
      },
      error: (error: HttpErrorResponse) => {
        // 404: the conversation has expired, the next message starts a new one.
        if (error.status === 404) this._conversationId = null;
        const explained = [400, 404, 409, 503].includes(error.status);
        this.addLine('error', (explained && error.error?.detail) || defaultError);
      },
    });
  }

  private addLine(from: ChatLine['from'], text: string): void {
    this.lines.update((lines) => [...lines, { from, text }]);
  }
}
