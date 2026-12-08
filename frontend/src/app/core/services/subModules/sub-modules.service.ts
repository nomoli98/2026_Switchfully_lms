import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { CreateSubModuleRequest } from '@core/dtos/requests/subModules/create-sub-module.request';
import { SubModuleResponse } from '@core/dtos/responses/subModules/sub-module.response';
import { SubModuleSummaryResponse } from '@core/dtos/responses/subModules/sub-module-summary.response';
import { UpdateLearningModuleNameRequest } from '@core/dtos/requests/learningModules/update-learning-module-name.request';
import { LearningModuleResponse } from '@core/dtos/responses/learningModules/learning-module.response';
import { UpdateSubModuleNameRequest } from '@core/dtos/requests/subModules/update-sub-module-name.request';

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
}
