import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { ChatMessageRequest } from '@core/dtos/requests/chat/chat-message.request';
import { ChatConfirmationRequest } from '@core/dtos/requests/chat/chat-confirmation.request';
import { ChatResponse } from '@core/dtos/responses/chat/chat.response';

@Service()
export class ChatService {
  private readonly _http = inject(HttpClient);

  public sendMessage(request: ChatMessageRequest): Observable<ChatResponse> {
    return this._http.post<ChatResponse>(`${environment.BACKEND_URL}/chat/messages`, request);
  }

  public confirm(request: ChatConfirmationRequest): Observable<ChatResponse> {
    return this._http.post<ChatResponse>(`${environment.BACKEND_URL}/chat/confirmations`, request);
  }
}
