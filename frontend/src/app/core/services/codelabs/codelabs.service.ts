import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CreateCodelabRequest } from '@core/dtos/requests/codelabs/create-codelab.request';
import { Observable } from 'rxjs';
import { CodelabResponse } from '@core/dtos/responses/codelabs/codelab.response';
import { environment } from '@env/environment';
import { CodelabSummaryResponse } from '@core/dtos/responses/codelabs/codelab-summary.response';
import { AssignCodelabsRequest } from '@core/dtos/requests/codelabs/assign-codelabs.request';
import { UpdateCodelabRequest } from '@core/dtos/requests/codelabs/update-codelab.request';

@Service()
export class CodelabsService {
  private readonly _http = inject(HttpClient);

  public createCodelab(request: CreateCodelabRequest): Observable<CodelabResponse> {
    return this._http.post<CodelabResponse>(`${environment.BACKEND_URL}/codelabs`, request);
  }

  public getCodelabsBySubModule(subModuleId: number): Observable<CodelabSummaryResponse[]> {
    return this._http.get<CodelabSummaryResponse[]>(
      `${environment.BACKEND_URL}/codelabs/submodules/${subModuleId}`,
    );
  }

  public getCurrentCodelab(id: number): Observable<CodelabResponse> {
    return this._http.get<CodelabResponse>(`${environment.BACKEND_URL}/codelabs/${id}`);
  }

  public updateCodelab(id: number, request: UpdateCodelabRequest): Observable<CodelabResponse> {
    return this._http.put<CodelabResponse>(`${environment.BACKEND_URL}/codelabs/${id}`, request);
  }

  /** Codelabs that are not assigned to any sub-module yet. */
  public getAvailableCodelabs(): Observable<CodelabSummaryResponse[]> {
    return this._http.get<CodelabSummaryResponse[]>(
      `${environment.BACKEND_URL}/codelabs/available`,
    );
  }

  /** Assigns unassigned codelabs to a sub-module (all or nothing) and returns its codelabs. */
  public assignCodelabsToSubModule(
    subModuleId: number,
    codelabIds: number[],
  ): Observable<CodelabSummaryResponse[]> {
    const request: AssignCodelabsRequest = { codelabIds };
    return this._http.post<CodelabSummaryResponse[]>(
      `${environment.BACKEND_URL}/codelabs/submodules/${subModuleId}`,
      request,
    );
  }

  /** Detaches a codelab from its sub-module: it becomes unassigned, it is not deleted. */
  public unassignCodelabFromSubModule(subModuleId: number, codelabId: number): Observable<void> {
    return this._http.delete<void>(
      `${environment.BACKEND_URL}/codelabs/submodules/${subModuleId}/${codelabId}`,
    );
  }
}
