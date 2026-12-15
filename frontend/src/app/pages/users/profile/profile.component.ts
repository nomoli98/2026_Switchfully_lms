import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { UserService } from '@core/services/user/user.service';
import { AuthService } from '@core/services/auth/auth.service';
import { FormComponent } from '@pages/users/form/form.component';
import { ClassComponent } from '@pages/users/class/class.component';
import { MyProgressComponent } from '@pages/users/my-progress/my-progress.component';

@Component({
  imports: [FormComponent, ClassComponent, MyProgressComponent],
  selector: 'app-user-display',
  styleUrl: './profile.component.css',
  templateUrl: './profile.component.html',
})
export class ProfileComponent {
  private readonly userService = inject(UserService);
  protected readonly auth = inject(AuthService);

  readonly user = toSignal(this.userService.getCurrentUser());

  /** Up to two letters for the avatar: "Anna Bauer" → "AB", "anna" → "A". */
  readonly initials = computed(() =>
    (this.user()?.displayName ?? '')
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((word) => word.charAt(0).toUpperCase())
      .join(''),
  );

  readonly role = computed(() => {
    if (this.auth.isAdmin()) return 'Admin';
    if (this.auth.isCoach()) return 'Coach';
    if (this.auth.isStudent()) return 'Student';
    return null;
  });
}
