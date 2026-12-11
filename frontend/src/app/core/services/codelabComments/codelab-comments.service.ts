import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '@env/environment.development';
import { Observable } from 'rxjs';
import { CodelabCommentResponse } from '@core/dtos/responses/codelabComments/codelab-comment.response';
import { CreateCodelabCommentRequest } from '@core/dtos/requests/codelabComments/create-codelab-comment.request';

@Service()
export class CodelabCommentsService {
  private readonly _http = inject(HttpClient);

  private url(codelabId: number): string {
    return `${environment.BACKEND_URL}/codelabs/${codelabId}/comments`;
  }

  public getMyComments(codelabId: number): Observable<CodelabCommentResponse[]> {
    return this._http.get<CodelabCommentResponse[]>(`${this.url(codelabId)}/me`);
  }

  public addMyComment(codelabId: number, content: string): Observable<CodelabCommentResponse> {
    const request: CreateCodelabCommentRequest = { content };
    return this._http.post<CodelabCommentResponse>(`${this.url(codelabId)}/me`, request);
  }

  public getCommentsForCoach(codelabId: number): Observable<CodelabCommentResponse[]> {
    return this._http.get<CodelabCommentResponse[]>(this.url(codelabId));
  }

  public replyToStudent(
    codelabId: number,
    enrollmentId: number,
    content: string
  ): Observable<CodelabCommentResponse> {
    const request: CreateCodelabCommentRequest = { content };
    return this._http.post<CodelabCommentResponse>(
      `${this.url(codelabId)}/enrollments/${enrollmentId}`, request
    );
  }
}
