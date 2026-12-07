import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { UserService } from '@core/services/user/user.service';
import { FormComponent } from '@pages/users/form/form.component';

@Component({
  imports: [FormComponent],
  selector: 'app-user-display',
  styleUrl: './profile.component.css',
  templateUrl: './profile.component.html',
})
export class ProfileComponent {
  private readonly userService = inject(UserService);
  readonly user = toSignal(this.userService.getCurrentUser());
}
