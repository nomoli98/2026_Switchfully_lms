import { Role } from '@core/auth/auth';
import { roleGuard } from '../role/role.guard';

export const studentGuard = roleGuard(Role.Student);
