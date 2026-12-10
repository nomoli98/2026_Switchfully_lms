import { mainRoleOf, Role } from '../../../../../../../../../../Downloads/auth';

describe('mainRoleOf', () => {
  it('is coach for a coach who also has the default student role', () => {
    expect(mainRoleOf(['default-roles-endproject-team1', 'student', 'coach'])).toBe(Role.Coach);
  });

  it('is student for a student', () => {
    expect(mainRoleOf(['default-roles-endproject-team1', 'student'])).toBe(Role.Student);
  });

  it('is null when the user has none of our roles', () => {
    expect(mainRoleOf(['offline_access'])).toBeNull();
  });
});
