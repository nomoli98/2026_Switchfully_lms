import { UserResponse } from '@core/dtos/responses/users/user.response';

export interface ClassOverviewResponse {
  id: number;
  name: string;
  startDate: string;
  endDate: string;
  coaches: UserResponse[];
  students: UserResponse[];
}
