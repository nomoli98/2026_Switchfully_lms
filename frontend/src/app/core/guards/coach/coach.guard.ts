import { Role } from '@core/auth/auth';
import { roleGuard } from '../role/role.guard';

export const coachGuard = roleGuard(Role.Coach);
// Should admins also get in? → roleGuard(Role.Coach, Role.Admin)
