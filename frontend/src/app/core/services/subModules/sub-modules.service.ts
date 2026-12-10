import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { CreateSubModuleRequest } from '@core/dtos/requests/subModules/create-sub-module.request';
import { SubModuleResponse } from '@core/dtos/responses/subModules/sub-module.response';
import { SubModuleSummaryResponse } from '@core/dtos/responses/subModules/sub-module-summary.response';
import { AssignSubModulesRequest } from '@core/dtos/requests/subModules/assign-sub-modules.request';
import { UpdateSubModuleNameRequest } from '@core/dtos/requests/subModules/update-sub-module-name.request';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { SubModuleListingResponse } from '@core/dtos/responses/subModules/sub-module-listing.response';

@Service()
export class SubModulesService {
  private readonly _http = inject(HttpClient);

  public createSubModule(request: CreateSubModuleRequest): Observable<SubModuleResponse> {
    return this._http.post<SubModuleResponse>(`${environment.BACKEND_URL}/submodules`, request);
  }

  public getSubModulesByModule(id: number): Observable<SubModuleSummaryResponse[]> {
    return this._http.get<SubModuleSummaryResponse[]>(
      `${environment.BACKEND_URL}/submodules/modules/${id}`,
    );
  }

  getSubModules(): Observable<SubModuleResponse[]> {
    return this._http.get<SubModuleResponse[]>(`${environment.BACKEND_URL}/submodules`);
  }

  public getAllSubModulesAsListing(): Observable<SubModuleListingResponse[]> {
    return this._http.get<SubModuleListingResponse[]>(`${environment.BACKEND_URL}/submodules/all`);
  }

  public getCurrentSubModule(id: number): Observable<SubModuleResponse> {
    return this._http.get<SubModuleResponse>(`${environment.BACKEND_URL}/submodules/${id}`);
  }

  public updateSubModuleName(
    id: number,
    request: UpdateSubModuleNameRequest,
  ): Observable<SubModuleResponse> {
    return this._http.put<SubModuleResponse>(
      `${environment.BACKEND_URL}/submodules/${id}`,
      request,
    );
  }

  public getAvailableSubModules(): Observable<SubModuleSummaryResponse[]> {
    return this._http.get<SubModuleSummaryResponse[]>(
      `${environment.BACKEND_URL}/submodules/available`,
    );
  }

  public assignSubModulesToModule(
    moduleId: number,
    subModuleIds: number[],
  ): Observable<SubModuleSummaryResponse[]> {
    const request: AssignSubModulesRequest = { subModuleIds };
    return this._http.post<SubModuleSummaryResponse[]>(
      `${environment.BACKEND_URL}/submodules/modules/${moduleId}`,
      request,
    );
  }

  public unassignSubModuleFromModule(moduleId: number, subModuleId: number): Observable<void> {
    return this._http.delete<void>(
      `${environment.BACKEND_URL}/submodules/modules/${moduleId}/${subModuleId}`,
    );
  }
}
