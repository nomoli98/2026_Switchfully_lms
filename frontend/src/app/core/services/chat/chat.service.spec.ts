import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { ChatService } from './chat.service';

describe('ChatService', () => {
  let service: ChatService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ChatService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('posts a message', () => {
    const request = { conversationId: null, message: 'Hi' };
    service.sendMessage(request).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/chat/messages`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush({});
  });

  it('posts a confirmation', () => {
    const request = { conversationId: 'c1', confirmationId: 'p1', approved: true };
    service.confirm(request).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/chat/confirmations`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush({});
  });
});
